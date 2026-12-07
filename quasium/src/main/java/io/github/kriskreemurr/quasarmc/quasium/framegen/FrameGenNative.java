package io.github.kriskreemurr.quasarmc.quasium.framegen;

import io.github.kriskreemurr.quasarmc.quasium.Quasium;
import net.neoforged.fml.loading.FMLPaths;

import java.io.InputStream;
import java.io.Reader;
import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SymbolLookup;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Properties;

import static java.lang.foreign.ValueLayout.ADDRESS;
import static java.lang.foreign.ValueLayout.JAVA_FLOAT;
import static java.lang.foreign.ValueLayout.JAVA_INT;

/**
 * Java side of quasar_sl.dll (quasium/native/quasar_sl.cpp), Quasium's front for NVIDIA Streamline: Reflex and DLSS
 * Frame Generation. Called through the Foreign Function API; everything is a no-op unless {@link #boot()} succeeded.
 *
 * <p>Boot happens before Minecraft loads its Vulkan loader ({@code NativeLibrariesBootstrapMixin}): the DLLs are
 * unpacked from the Quasium jar to {@code <game>/quasarmc/streamline}, quasar_sl.dll loads NVIDIA's sl.interposer.dll
 * (signature checked) and starts Streamline, and LWJGL is then pointed at that same interposer so all of Minecraft's
 * Vulkan calls go through it. Only when frame generation is on in the Quasium settings, so nobody else is affected.
 */
public final class FrameGenNative {
    private static final String[] DLLS = {"quasar_sl.dll", "sl.interposer.dll", "sl.common.dll", "sl.pcl.dll",
            "sl.reflex.dll", "sl.dlss_g.dll", "nvngx_dlssg.dll", "STREAMLINE-LICENSE.txt"};

    private static volatile boolean running;
    private static volatile String note = "off";
    private static boolean bootTried;

    private static MethodHandle hBoot, hNote, hTakeLog, hFrameBegin, hMarker, hTakeRebuild, hSwapchainChanged, hArmed,
            hTag, hFrameGenOn, hFrameGenMax, hTakeGenerated, hStatus, hFramesShown;
    private static MemorySegment logBuf, resBuf, camBuf;

    private FrameGenNative() {}

    /** Streamline is running (frame generation can be switched on without a restart). */
    public static boolean running() {
        return running;
    }

    /** Why Streamline is not running, or "running". */
    public static String note() {
        return note;
    }

    /** Frame generation setting straight from the config file (this runs before Quasium's config is loaded). */
    static int configuredFrames() {
        try {
            Path f = FMLPaths.CONFIGDIR.get().resolve("quasarmc_quasium.properties");
            if (!Files.exists(f)) return 0;
            Properties p = new Properties();
            try (Reader r = Files.newBufferedReader(f)) {
                p.load(r);
            }
            return Math.max(0, Math.min(3, Integer.parseInt(p.getProperty("frameGen", "0").trim())));
        } catch (Throwable t) {
            return 0;
        }
    }

    /**
     * Starts Streamline when frame generation is on in the settings. Returns the interposer's path (for LWJGL's Vulkan
     * library name), or null to leave Vulkan as it is. Never throws.
     */
    public static String boot() {
        if (bootTried) return null;
        bootTried = true;
        try {
            if (!System.getProperty("os.name", "").toLowerCase(Locale.ROOT).startsWith("windows")) {
                note = "Windows only";
                return null;
            }
            if (configuredFrames() <= 0) {
                note = "off";
                return null;
            }
            if (FrameGenNative.class.getResource("/natives/windows-x64/quasar_sl.dll") == null) {
                note = "not in this build (no Streamline DLLs in the jar)";
                return null;
            }
            Path dir = FMLPaths.GAMEDIR.get().resolve("quasarmc").resolve("streamline");
            Files.createDirectories(dir);
            for (String name : DLLS) unpack(dir, name);

            Linker linker = Linker.nativeLinker();
            SymbolLookup lib = SymbolLookup.libraryLookup(dir.resolve("quasar_sl.dll"), Arena.global());
            hBoot = handle(linker, lib, "qlsl_boot", FunctionDescriptor.of(JAVA_INT, ADDRESS));
            hNote = handle(linker, lib, "qlsl_note", FunctionDescriptor.of(ADDRESS));
            hTakeLog = handle(linker, lib, "qlsl_take_log", FunctionDescriptor.of(JAVA_INT, ADDRESS, JAVA_INT));
            hFrameBegin = handle(linker, lib, "qlsl_frame_begin", FunctionDescriptor.ofVoid(JAVA_INT, JAVA_INT, JAVA_INT));
            hMarker = handle(linker, lib, "qlsl_marker", FunctionDescriptor.ofVoid(JAVA_INT));
            hTakeRebuild = handle(linker, lib, "qlsl_take_swapchain_rebuild", FunctionDescriptor.of(JAVA_INT));
            hSwapchainChanged = handle(linker, lib, "qlsl_swapchain_changed",
                    FunctionDescriptor.ofVoid(JAVA_INT, JAVA_INT, JAVA_INT, JAVA_INT));
            hArmed = handle(linker, lib, "qlsl_armed", FunctionDescriptor.of(JAVA_INT));
            hTag = handle(linker, lib, "qlsl_tag",
                    FunctionDescriptor.of(JAVA_INT, ADDRESS, ADDRESS, ADDRESS, JAVA_INT, JAVA_FLOAT, JAVA_FLOAT));
            hFrameGenOn = handle(linker, lib, "qlsl_frame_gen_on", FunctionDescriptor.of(JAVA_INT));
            hFrameGenMax = handle(linker, lib, "qlsl_frame_gen_max", FunctionDescriptor.of(JAVA_INT));
            hTakeGenerated = handle(linker, lib, "qlsl_take_generated", FunctionDescriptor.of(JAVA_INT));
            hStatus = handle(linker, lib, "qlsl_status", FunctionDescriptor.of(JAVA_INT));
            hFramesShown = handle(linker, lib, "qlsl_frames_shown", FunctionDescriptor.of(JAVA_INT));
            logBuf = Arena.global().allocate(1024);
            resBuf = Arena.global().allocate(ValueLayout.JAVA_LONG, 24);
            camBuf = Arena.global().allocate(JAVA_FLOAT, 48);

            int ok;
            try (Arena a = Arena.ofConfined()) {
                ok = (int) hBoot.invokeExact(a.allocateFrom(dir.toAbsolutePath().toString()));
            }
            note = readNote();
            drainLog();
            if (ok == 0) {
                Quasium.LOGGER.warn("Quasium frame generation: Streamline not started: {}", note);
                return null;
            }
            running = true;
            String interposer = dir.resolve("sl.interposer.dll").toAbsolutePath().toString();
            Quasium.LOGGER.info("Quasium frame generation: Streamline started, Vulkan goes through {}", interposer);
            return interposer;
        } catch (Throwable t) {
            note = "failed to start (see log)";
            Quasium.LOGGER.warn("Quasium frame generation: could not start Streamline", t);
            running = false;
            return null;
        }
    }

    private static MethodHandle handle(Linker linker, SymbolLookup lib, String name, FunctionDescriptor fd) {
        return linker.downcallHandle(lib.find(name).orElseThrow(() -> new IllegalStateException("no " + name)), fd);
    }

    /** Copies a DLL out of the jar unless the same file is already there (a loaded DLL can't be replaced). */
    private static void unpack(Path dir, String name) throws Exception {
        try (InputStream in = FrameGenNative.class.getResourceAsStream("/natives/windows-x64/" + name)) {
            if (in == null) {
                if (name.endsWith(".dll")) throw new IllegalStateException(name + " missing from the jar");
                return;
            }
            byte[] bytes = in.readAllBytes();
            Path out = dir.resolve(name);
            if (Files.exists(out) && Files.size(out) == bytes.length && java.util.Arrays.equals(Files.readAllBytes(out), bytes)) {
                return;
            }
            Path tmp = dir.resolve(name + ".tmp");
            Files.write(tmp, bytes);
            Files.move(tmp, out, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static String readNote() throws Throwable {
        MemorySegment s = (MemorySegment) hNote.invokeExact();
        return s.equals(MemorySegment.NULL) ? "" : s.reinterpret(4096).getString(0);
    }

    /** Streamline's own messages into the game log. */
    public static void drainLog() {
        if (hTakeLog == null) return;
        try {
            for (int i = 0; i < 32; i++) {
                int got = (int) hTakeLog.invokeExact(logBuf, 1024);
                if (got == 0) break;
                Quasium.LOGGER.info("[Quasium frame gen] {}", logBuf.getString(0));
            }
        } catch (Throwable t) {
            hTakeLog = null;
        }
    }

    // ---- per frame (render thread) ----

    static void frameBegin(int reflexMode, int framesToGenerate, boolean vsync) {
        if (!running) return;
        try {
            hFrameBegin.invokeExact(reflexMode, framesToGenerate, vsync ? 1 : 0);
            note = readNote();
        } catch (Throwable t) {
            fail("frame begin", t);
        }
    }

    /** 0 sim end, 1 render submit start, 2 render submit end, 3 present start, 4 present end */
    public static void marker(int m) {
        if (!running) return;
        try {
            hMarker.invokeExact(m);
        } catch (Throwable t) {
            fail("marker", t);
        }
    }

    static boolean takeSwapchainRebuild() {
        if (!running) return false;
        try {
            return (int) hTakeRebuild.invokeExact() != 0;
        } catch (Throwable t) {
            fail("swapchain rebuild", t);
            return false;
        }
    }

    public static void swapchainChanged(int images, int w, int h, int vkFormat) {
        if (!running) return;
        try {
            hSwapchainChanged.invokeExact(images, w, h, vkFormat);
        } catch (Throwable t) {
            fail("swapchain changed", t);
        }
    }

    static boolean armed() {
        if (!running) return false;
        try {
            return (int) hArmed.invokeExact() != 0;
        } catch (Throwable t) {
            fail("armed", t);
            return false;
        }
    }

    /**
     * Hands the frame's inputs to Streamline. res: 3 x 8 longs (motion, depth, HUD-less colour: image, memory, view,
     * width, height, VkFormat, VkImageUsageFlags, VkImageLayout). cam: view, proj, reproj (column-major).
     */
    static boolean tag(long commandBuffer, long[] res, float[] cam, boolean reset, float near, float far) {
        if (!running) return false;
        try {
            MemorySegment.copy(res, 0, resBuf, ValueLayout.JAVA_LONG, 0, 24);
            MemorySegment.copy(cam, 0, camBuf, JAVA_FLOAT, 0, 48);
            return (int) hTag.invokeExact(MemorySegment.ofAddress(commandBuffer), resBuf, camBuf, reset ? 1 : 0, near, far) != 0;
        } catch (Throwable t) {
            fail("tag", t);
            return false;
        }
    }

    static int frameGenOn() {
        return call(hFrameGenOn);
    }

    static int frameGenMax() {
        return call(hFrameGenMax);
    }

    static int takeGenerated() {
        return call(hTakeGenerated);
    }

    static int status() {
        return call(hStatus);
    }

    static int framesShown() {
        return call(hFramesShown);
    }

    private static int call(MethodHandle h) {
        if (!running || h == null) return 0;
        try {
            return (int) h.invokeExact();
        } catch (Throwable t) {
            fail("query", t);
            return 0;
        }
    }

    private static void fail(String what, Throwable t) {
        // Streamline still owns the Vulkan calls; only our side stops talking to it
        running = false;
        note = "stopped after an error (" + what + ", see log)";
        Quasium.LOGGER.error("Quasium frame generation: {} failed, frame generation stops", what, t);
    }
}
