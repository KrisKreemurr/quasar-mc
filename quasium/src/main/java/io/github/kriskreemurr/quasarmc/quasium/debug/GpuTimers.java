package io.github.kriskreemurr.quasarmc.quasium.debug;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.commands.GpuQueryPool;
import com.mojang.renderpearl.api.device.GpuDevice;
import io.github.kriskreemurr.quasarmc.quasium.Quasium;

import java.util.Arrays;
import java.util.OptionalLong;

/**
 * gpu-timers-1: GPU time of Quasium's passes (and of the whole world pass), from timestamps written between passes
 * through vanilla's own query plumbing (as Quasar Meshelium's MesheliumGpuTimers does). A ring of frames, read back a few
 * frames late without ever waiting; each scope's time is summed per frame and averaged over a second, with its max.
 * Render thread only. Never write inside an open render pass.
 */
public final class GpuTimers {
    public static final int WORLD = 0, SHADOWS = 1, TERRAIN_MAPS = 2, CHARACTER_MAPS = 3, BODY_SHADE = 4, AO = 5;
    private static final String[] NAMES = {"world", "shadows", "terrain maps", "character maps", "body shade", "AO"};
    private static final int SCOPES = NAMES.length;

    private static final int RING = 8, POINTS = 32, LAG = 3;
    private static GpuQueryPool pool;
    private static double periodNs;
    private static boolean tried, failed;
    private static long frame = -1;
    private static final int[] used = new int[RING];
    private static final long[] ringFrame = new long[RING];
    // per slot: pairs (scope, startPoint, endPoint)
    private static final int[][] pairScope = new int[RING][POINTS / 2], pairA = new int[RING][POINTS / 2], pairB = new int[RING][POINTS / 2];
    private static final int[] pairs = new int[RING];
    private static final int[] open = new int[SCOPES];

    // stats window
    private static final double[] sum = new double[SCOPES];
    private static final double[] max = new double[SCOPES];
    private static long readFrames, windowStart, lastHitchLog;
    private static String line = "GPU: waiting for frames";
    /** last read frame's per-scope ms (for hitch reports) */
    private static final double[] last = new double[SCOPES];

    static { Arrays.fill(ringFrame, -1); Arrays.fill(open, -1); }

    private GpuTimers() {}

    /** Start of the main world pass (LevelRenderer.render head): read old frames, open a new slot, start WORLD. */
    public static void beginFrame() {
        if (failed) return;
        try {
            if (pool == null && !create()) return;
            frame++;
            readBack(frame - LAG);
            int slot = (int) (frame % RING);
            used[slot] = 0;
            pairs[slot] = 0;
            ringFrame[slot] = frame;
            Arrays.fill(open, -1);
            begin(WORLD);
        } catch (Throwable t) {
            fail(t);
        }
    }

    public static void begin(int scope) {
        if (pool == null || failed || frame < 0 || open[scope] >= 0) return;
        int slot = (int) (frame % RING);
        if (used[slot] >= POINTS || pairs[slot] >= POINTS / 2) return;
        try {
            int p = used[slot]++;
            RenderSystem.getDevice().createCommandEncoder().writeTimestamp(pool, slot * POINTS + p);
            open[scope] = p;
        } catch (Throwable t) {
            fail(t);
        }
    }

    public static void end(int scope) {
        if (pool == null || failed || frame < 0 || open[scope] < 0) return;
        int slot = (int) (frame % RING);
        if (used[slot] >= POINTS) { open[scope] = -1; return; }
        try {
            int p = used[slot]++;
            RenderSystem.getDevice().createCommandEncoder().writeTimestamp(pool, slot * POINTS + p);
            int k = pairs[slot]++;
            pairScope[slot][k] = scope;
            pairA[slot][k] = open[scope];
            pairB[slot][k] = p;
        } catch (Throwable t) {
            fail(t);
        } finally {
            open[scope] = -1;
        }
    }

    private static volatile double worldAvgMs = -1;

    /** GPU time of the world pass, averaged over the last second; -1 before the first reading. */
    public static double worldAvgMs() { return failed ? -1 : worldAvgMs; }

    public static String f3Line() {
        if (failed) return "GPU timers: off (see log)";
        return line;
    }

    /** Last read frame's GPU times, for hitch reports (a few frames old). */
    public static String lastFrame() {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < SCOPES; i++) b.append(i == 0 ? "" : ", ").append(NAMES[i]).append(String.format(" %.2f", last[i]));
        return b.toString();
    }

    private static boolean create() {
        if (tried) return false;
        tried = true;
        GpuDevice device = RenderSystem.tryGetDevice();
        if (device == null) { tried = false; return false; }
        float period = device.getDeviceInfo().timestampPeriod();
        if (!(period > 0f)) { failed = true; Quasium.LOGGER.info("[Quasium] GPU timers unavailable (timestampPeriod {})", period); return false; }
        pool = device.createTimestampQueryPool(RING * POINTS);
        periodNs = period;
        windowStart = System.nanoTime();
        return true;
    }

    private static void readBack(long f) {
        if (f < 0) return;
        int slot = (int) (f % RING);
        if (ringFrame[slot] != f || pairs[slot] == 0) return;
        ringFrame[slot] = -1;
        int n = used[slot];
        OptionalLong[] v = pool.getValues(slot * POINTS, n);
        double[] frameMs = new double[SCOPES];
        boolean any = false;
        for (int k = 0; k < pairs[slot]; k++) {
            int a = pairA[slot][k], b = pairB[slot][k];
            if (a >= n || b >= n || v[a].isEmpty() || v[b].isEmpty()) continue;
            double ms = (v[b].getAsLong() - v[a].getAsLong()) * periodNs / 1e6;
            if (ms < 0 || ms > 4000) continue;
            frameMs[pairScope[slot][k]] += ms;
            any = true;
        }
        if (!any) return;
        readFrames++;
        for (int i = 0; i < SCOPES; i++) {
            sum[i] += frameMs[i];
            max[i] = Math.max(max[i], frameMs[i]);
            last[i] = frameMs[i];
        }
        long now = System.nanoTime();
        // a GPU-side hitch (the CPU waiting on the GPU): log which of our passes it was in, at most once a second
        if (frameMs[WORLD] > 20.0 && now - lastHitchLog > 1_000_000_000L) {
            lastHitchLog = now;
            Quasium.LOGGER.warn("[Quasium] GPU hitch: world pass took {} ms on the GPU ({})",
                    String.format("%.1f", frameMs[WORLD]), lastFrame());
        }
        if (now - windowStart >= 1_000_000_000L && readFrames > 0) {
            StringBuilder b = new StringBuilder("Quasium GPU (avg / max ms): ");
            for (int i = 0; i < SCOPES; i++) {
                b.append(i == 0 ? "" : ", ").append(NAMES[i])
                        .append(String.format(" %.3f / %.2f", sum[i] / readFrames, max[i]));
            }
            line = b.toString();
            worldAvgMs = sum[WORLD] / readFrames;
            Arrays.fill(sum, 0);
            Arrays.fill(max, 0);
            readFrames = 0;
            windowStart = now;
        }
    }

    private static void fail(Throwable t) {
        if (failed) return;
        failed = true;
        Quasium.LOGGER.error("[Quasium] GPU timers failed; turned off (drawing is unaffected)", t);
    }
}
