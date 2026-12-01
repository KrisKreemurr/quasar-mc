package net.neoforged.neoforge.common;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URL;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpClient.Redirect;
import java.net.http.HttpResponse.BodyHandlers;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;
import java.util.zip.GZIPInputStream;
import net.neoforged.fml.FMLVersion;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLConfig;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.fml.loading.FMLConfig.ConfigValue;
import net.neoforged.neoforgespi.language.IModInfo;
import org.apache.maven.artifact.versioning.ComparableVersion;
import org.jetbrains.annotations.ApiStatus.Internal;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

public class VersionChecker {
   private static final Logger LOGGER = LogUtils.getLogger();
   private static final int HTTP_TIMEOUT_SECS = Integer.getInteger("http.timeoutSecs", 15);
   private static final Map<IModInfo, VersionChecker.CheckResult> RESULTS = new ConcurrentHashMap<>();

   public static boolean isEnabled() {
      return FMLConfig.getBoolConfigValue(ConfigValue.VERSION_CHECK);
   }

   @Nullable
   public static VersionChecker.CheckResult getResult(IModInfo mod) {
      return RESULTS.get(mod);
   }

   @Internal
   public static void startVersionCheck() {
      if (!isEnabled()) {
         LOGGER.info("Global NeoForge version check system disabled, no further processing.");
      } else {
         ArrayList<IModInfo> mods = new ArrayList<>();

         for (IModInfo info : ModList.get().getMods()) {
            if (info.getUpdateURL().isPresent()) {
               mods.add(info);
            }
         }

         if (mods.isEmpty()) {
            LOGGER.info("No mods enabled for version check");
         } else {
            LOGGER.info("Starting version check for {} mods", mods.size());
            HttpClient client = HttpClient.newBuilder().followRedirects(Redirect.NORMAL).connectTimeout(Duration.ofSeconds(HTTP_TIMEOUT_SECS)).build();

            try (ExecutorService executor = Executors.newThreadPerTaskExecutor(Thread.ofVirtual().name("version-checker", 0L).factory())) {
               for (IModInfo mod : mods) {
                  executor.submit(new VersionChecker.VersionCheckRunnable(mod, client));
               }
            }
         }
      }
   }

   public record CheckResult(VersionChecker.Status status, @Nullable ComparableVersion target, Map<ComparableVersion, String> changes, @Nullable String url) {
   }

   public static enum Status {
      FAILED,
      UP_TO_DATE,
      OUTDATED(true),
      AHEAD,
      BETA,
      BETA_OUTDATED(true);

      final boolean draw;

      private Status(boolean draw) {
         this.draw = draw;
      }

      private Status() {
         this(false);
      }

      public boolean shouldDraw() {
         return this.draw;
      }
   }

   private record VersionCheckRunnable(IModInfo mod, HttpClient client) implements Runnable {
      private String createUserAgent() {
         return "Java-http-client/"
            + System.getProperty("java.version")
            + " FancyModLoader/"
            + FMLVersion.getVersion()
            + " NeoForge/"
            + NeoForgeVersion.getVersion()
            + " "
            + this.mod.getModId()
            + "/"
            + this.mod.getVersion();
      }

      @Override
      public void run() {
         ComparableVersion target = null;
         Map<ComparableVersion, String> changes = new LinkedHashMap<>();
         String displayUrl = null;

         VersionChecker.Status status;
         try {
            if (this.mod.getUpdateURL().isEmpty()) {
               return;
            }

            URL url = (URL)this.mod.getUpdateURL().get();
            VersionChecker.LOGGER.debug("[{}] Starting version check at {}", this.mod.getModId(), url);
            HttpRequest request = HttpRequest.newBuilder()
               .uri(url.toURI())
               .timeout(Duration.ofSeconds(VersionChecker.HTTP_TIMEOUT_SECS))
               .setHeader("Accept-Encoding", "gzip")
               .setHeader("User-Agent", this.createUserAgent())
               .GET()
               .build();
            HttpResponse<InputStream> response = this.client.send(request, BodyHandlers.ofInputStream());
            boolean isGzipEncoded = response.headers().firstValue("Content-Encoding").orElse("").equals("gzip");

            String data;
            try (
               InputStream stream = (InputStream)(isGzipEncoded ? new GZIPInputStream(response.body()) : response.body());
               BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(stream));
            ) {
               data = bufferedReader.lines().collect(Collectors.joining());
            }

            VersionChecker.LOGGER.debug("[{}] Received version check data from {}", this.mod.getModId(), response.uri());
            JsonObject json = (JsonObject)new Gson().fromJson(data, JsonObject.class);
            displayUrl = json.has("homepage") ? json.get("homepage").getAsString() : null;
            JsonObject promos = json.getAsJsonObject("promos");
            String mcVersion = FMLLoader.getCurrent().getVersionInfo().mcVersion();
            ComparableVersion recommended = promos.has(mcVersion + "-recommended")
               ? new ComparableVersion(promos.get(mcVersion + "-recommended").getAsString())
               : null;
            ComparableVersion latest = promos.has(mcVersion + "-latest") ? new ComparableVersion(promos.get(mcVersion + "-latest").getAsString()) : null;
            ComparableVersion current = new ComparableVersion(this.mod.getVersion().toString());
            if (recommended != null) {
               target = recommended;
               int compare = recommended.compareTo(current);
               if (compare == 0) {
                  status = VersionChecker.Status.UP_TO_DATE;
               } else if (compare < 0) {
                  status = VersionChecker.Status.AHEAD;
                  if (latest != null && current.compareTo(latest) < 0) {
                     status = VersionChecker.Status.OUTDATED;
                     target = latest;
                  }
               } else {
                  status = VersionChecker.Status.OUTDATED;
               }
            } else if (latest != null) {
               target = latest;
               if (current.compareTo(latest) < 0) {
                  status = VersionChecker.Status.BETA_OUTDATED;
               } else {
                  status = VersionChecker.Status.BETA;
               }
            } else {
               status = VersionChecker.Status.BETA;
            }

            VersionChecker.LOGGER.info("[{}] Found status: {} Current: {} Target: {}", new Object[]{this.mod.getModId(), status, current, target});
            JsonObject changesData = json.getAsJsonObject(mcVersion);
            if (changesData != null) {
               List<ComparableVersion> ordered = new ArrayList<>();

               for (String key : changesData.keySet()) {
                  ComparableVersion ver = new ComparableVersion(key);
                  if (ver.compareTo(current) > 0 && (target == null || ver.compareTo(target) <= 0)) {
                     ordered.add(ver);
                  }
               }

               Collections.sort(ordered);

               for (ComparableVersion ver : ordered) {
                  changes.put(ver, changesData.get(ver.toString()).getAsString());
               }
            }
         } catch (Exception var25) {
            VersionChecker.LOGGER.warn("[{}] Failed to process update information", this.mod.getModId(), var25);
            status = VersionChecker.Status.FAILED;
         }

         VersionChecker.RESULTS.put(this.mod, new VersionChecker.CheckResult(status, target, changes, displayUrl));
      }
   }
}
