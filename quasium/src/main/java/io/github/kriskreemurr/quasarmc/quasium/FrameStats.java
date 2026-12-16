package io.github.kriskreemurr.quasarmc.quasium;

import java.util.Arrays;

/**
 * Frame-time stats for the [Quasium] F3 lines: average FPS, 1% / 0.1% lows and the worst frame over the last
 * 5 seconds. Every frame's time is recorded (render thread), so unlike vanilla's once-a-second FPS counter
 * this also catches single-frame hitches.
 */
public final class FrameStats {
    private static final long WINDOW_NANOS = 5_000_000_000L;
    private static final int CAP = 1 << 15; // 32768 frames ≈ 5 s at 6500 FPS

    private static final long[] times = new long[CAP];     // frame durations, nanos
    private static final long[] stamps = new long[CAP];    // when each frame ended
    private static final long[] works = new long[CAP];     // frame duration minus waiting (FPS cap, present)
    private static long waitAcc;                           // waiting so far in the current frame
    private static int head, count;
    private static long last;
    private static long lastReport;
    private static String line1 = "Frames: measuring...", line2 = "", line3 = "";

    private FrameStats() {}

    /** Render thread: time spent waiting (FPS cap sleep, present) in the current frame. */
    public static void waited(long nanos) {
        waitAcc += nanos;
    }

    /** Called once per rendered frame. */
    public static void frame() {
        long now = System.nanoTime();
        HitchLogger.frame(now, last == 0 ? 0 : now - last);
        if (last != 0) {
            long dt = now - last;
            if (dt < 2_000_000_000L) { // ignore pauses (menus, loading)
                times[head] = dt;
                stamps[head] = now;
                works[head] = Math.max(0, dt - waitAcc);
                head = (head + 1) & (CAP - 1);
                if (count < CAP) count++;
            }
        }
        last = now;
        waitAcc = 0;
    }

    public static String line1() {
        update();
        return line1;
    }

    public static String line2() {
        return line2;
    }

    public static String line3() {
        return line3;
    }

    private static void update() {
        long now = System.nanoTime();
        if (now - lastReport < 1_000_000_000L) return;
        lastReport = now;
        int n = 0;
        long total = 0;
        long[] window = new long[count];
        long workTotal = 0, workMax = 0;
        for (int i = 0; i < count; i++) {
            int idx = (head - 1 - i) & (CAP - 1);
            if (now - stamps[idx] > WINDOW_NANOS) break;
            window[n++] = times[idx];
            total += times[idx];
            workTotal += works[idx];
            workMax = Math.max(workMax, works[idx]);
        }
        if (n < 10) {
            line1 = "Frames: measuring...";
            line2 = "";
            line3 = "";
            return;
        }
        window = Arrays.copyOf(window, n);
        Arrays.sort(window); // ascending: slowest frames at the end
        double avgMs = total / 1e6 / n;
        double workMs = workTotal / 1e6 / n;
        double gpuMs = io.github.kriskreemurr.quasarmc.quasium.debug.GpuTimers.worldAvgMs();
        String verdict = "";
        // capped-verdict-1: at a frame limit the "work" time includes the limiter wait, so don't blame the CPU
        int cap = net.minecraft.client.Minecraft.getInstance().getFramerateLimitTracker().getFramerateLimit();
        boolean capped = cap > 0 && cap < net.minecraft.client.Options.UNLIMITED_FRAMERATE_CUTOFF && 1000.0 / avgMs >= cap * 0.95;
        if (gpuMs > 0 && capped) {
            verdict = String.format(" | capped at %d FPS (GPU %.2f ms); set Max Framerate to Unlimited to measure", cap, gpuMs);
        } else if (gpuMs > 0) {
            double d = workMs - gpuMs;
            verdict = String.format(" | CPU %.2f / GPU %.2f ms -> %s", workMs, gpuMs,
                    Math.abs(d) < 0.10 ? "balanced" : (d > 0 ? String.format("CPU-bound by %.2f ms", d) : String.format("GPU-bound by %.2f ms", -d)));
        }
        line1 = String.format("Frames (last 5 s): %.0f FPS avg (%.3f ms), %d frames%s", 1000.0 / avgMs, avgMs, n, verdict);
        // budget: the screen's refresh (what a cap at refresh gives each frame), else the frame time itself
        int hz = refreshRate();
        if (hz > 0) {
            double budget = 1000.0 / hz;
            line3 = String.format("Work: %.3f ms avg, %.2f ms worst (%.0f%% of the %.2f ms budget at %d Hz; waiting excluded)",
                    workMs, workMax / 1e6, 100 * workMs / budget, budget, hz);
        } else {
            line3 = String.format("Work: %.3f ms avg, %.2f ms worst (waiting excluded)", workMs, workMax / 1e6);
        }
        line2 = String.format("Lows: 1%% %.0f FPS, 0.1%% %.0f FPS, worst frame %.2f ms",
                1000.0 / worstAvgMs(window, 0.01), 1000.0 / worstAvgMs(window, 0.001), window[n - 1] / 1e6);
    }

    private static int refreshRate() {
        try {
            var mode = net.minecraft.client.Minecraft.getInstance().getWindow().getActiveVideoMode();
            return mode == null ? 0 : (int) Math.round(mode.getRefreshRate());
        } catch (Throwable t) {
            return 0;
        }
    }

    /** Average time (ms) of the slowest {@code fraction} of frames (at least one frame). */
    private static double worstAvgMs(long[] sorted, double fraction) {
        int k = Math.max(1, (int) Math.round(sorted.length * fraction));
        long sum = 0;
        for (int i = sorted.length - k; i < sorted.length; i++) sum += sorted[i];
        return sum / 1e6 / k;
    }
}
