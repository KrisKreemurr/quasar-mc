package io.github.kriskreemurr.quasarmc.quasium;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Hitch logger: names what the render thread was stuck in during a long frame, without a profiler running.
 *
 * <p>A daemon thread watches the frame clock. Once the current frame has run past {@link #SAMPLE_AFTER_NANOS}, it
 * samples the render thread's stack every ~2 ms until the frame ends. If the frame took longer than
 * {@code hitchLogMs} (config, default 50), the log gets one entry: the frame time and the code it spent that time
 * in, grouped by stack. Normal frames cost one volatile write. Config {@code hitchLogMs=0} turns it off.</p>
 */
public final class HitchLogger {
    private static final long SAMPLE_AFTER_NANOS = 25_000_000L;
    /**
     * spike-summary-1: frames of SPIKE_MS or more (the 10-20 ms stutters while moving, far below the hitch log) are
     * sampled from SPIKE_SAMPLE_MS on; their samples are pooled and the top stacks logged every 10 s. One such frame
     * only gives a few samples, so only the pooled picture says where they go.
     */
    private static final long SPIKE_NANOS = 8_000_000L, SPIKE_SAMPLE_NANOS = 5_000_000L;
    private static final Map<String, Integer> spikeCounts = new HashMap<>();
    private static final Map<String, String> spikeExample = new HashMap<>();
    private static int spikeFrames, spikeSamples;
    private static long spikeWindowStart, spikeMsSum;
    private static final int MAX_SAMPLES = 400;
    private static final int SIG_FRAMES = 7;

    private static volatile Thread renderThread;
    private static volatile long frameStart;
    private static volatile long frameId;
    private static final Object LOCK = new Object();
    private static long samplesFrame = -1;
    private static final List<StackTraceElement[]> samples = new ArrayList<>();
    private static long lastLog;
    private static int suppressed;
    private static Thread watcher;

    private HitchLogger() {}

    /** Render thread, once per frame, at the frame boundary. {@code dt} = the frame that just ended, in nanos. */
    public static void frame(long now, long dt) {
        int limitMs = QuasiumConfig.hitchLogMs;
        if (limitMs <= 0) return;
        if (renderThread == null) start();
        long ended = frameId;
        frameStart = now;
        frameId = ended + 1;
        if (spikeWindowStart == 0) spikeWindowStart = now;
        // limiter-skip-1: a frame that waited in the frame limiter (menus, FPS cap) isn't slow work
        boolean limited = limitedFrame == ended;
        if (limited) {
            synchronized (LOCK) { samples.clear(); }
        }
        if (!limited && dt >= SPIKE_NANOS && dt < 2_000_000_000L) {
            List<StackTraceElement[]> spike = null;
            synchronized (LOCK) {
                if (samplesFrame == ended && !samples.isEmpty()) spike = new ArrayList<>(samples);
            }
            spikeFrames++;
            spikeMsSum += dt / 1_000_000L;
            if (spike != null) for (StackTraceElement[] st : spike) {
                String key = signature(st, 6);
                spikeCounts.merge(key, 1, Integer::sum);
                spikeExample.putIfAbsent(key, signature(st, 24));
                spikeSamples++;
            }
        }
        if (now - spikeWindowStart >= 10_000_000_000L) {
            if (spikeSamples > 0) reportSpikes();
            spikeCounts.clear();
            spikeExample.clear();
            spikeFrames = spikeSamples = 0;
            spikeMsSum = 0;
            spikeWindowStart = now;
        }
        if (limited || dt < limitMs * 1_000_000L || dt > 2_000_000_000L) {
            synchronized (LOCK) { samples.clear(); }
            return;
        }
        List<StackTraceElement[]> got;
        synchronized (LOCK) {
            if (samplesFrame != ended || samples.isEmpty()) return;
            got = new ArrayList<>(samples);
            samples.clear();
        }
        if (now - lastLog < 1_000_000_000L) { // at most one entry a second; count the rest
            suppressed++;
            return;
        }
        lastLog = now;
        report(dt, got);
    }

    private static volatile long limitedFrame = -1;

    private static boolean inLimiter(StackTraceElement[] st) {
        for (int i = 0; i < st.length && i < 6; i++) {
            if (st[i].getClassName().endsWith("FramerateLimiter")) return true;
        }
        return false;
    }

    private static synchronized void start() {
        if (watcher != null) return;
        renderThread = Thread.currentThread();
        frameStart = System.nanoTime();
        watcher = new Thread(HitchLogger::watch, "Quasium hitch logger");
        watcher.setDaemon(true);
        watcher.setPriority(Thread.MAX_PRIORITY);
        watcher.start();
    }

    private static void watch() {
        while (true) {
            try {
                Thread.sleep(2);
            } catch (InterruptedException e) {
                return;
            }
            Thread rt = renderThread;
            if (rt == null || QuasiumConfig.hitchLogMs <= 0) continue;
            long id = frameId;
            if (System.nanoTime() - frameStart < SPIKE_SAMPLE_NANOS) continue;
            StackTraceElement[] st = rt.getStackTrace();
            if (inLimiter(st)) {
                limitedFrame = id;
                continue;
            }
            synchronized (LOCK) {
                if (frameId != id) continue; // the frame ended while sampling
                if (samplesFrame != id) {
                    samples.clear();
                    samplesFrame = id;
                }
                if (samples.size() < MAX_SAMPLES) samples.add(st);
            }
        }
    }

    private static void report(long dt, List<StackTraceElement[]> got) {
        Map<String, Integer> counts = new HashMap<>();
        Map<String, StackTraceElement[]> example = new HashMap<>();
        for (StackTraceElement[] st : got) {
            String sig = signature(st, SIG_FRAMES);
            counts.merge(sig, 1, Integer::sum);
            example.putIfAbsent(sig, st);
        }
        List<Map.Entry<String, Integer>> top = new ArrayList<>(counts.entrySet());
        top.sort((a, b) -> b.getValue() - a.getValue());
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("Hitch: frame took %.1f ms; render thread sampled %d times after %d ms",
                dt / 1e6, got.size(), SPIKE_SAMPLE_NANOS / 1_000_000));
        if (suppressed > 0) sb.append(String.format(" (%d more hitches in the last second not logged)", suppressed));
        suppressed = 0;
        for (int i = 0; i < Math.min(3, top.size()); i++) {
            Map.Entry<String, Integer> e = top.get(i);
            sb.append(String.format("%n  %3.0f%%  %s", 100.0 * e.getValue() / got.size(), e.getKey()));
        }
        if (!top.isEmpty()) {
            sb.append("\n  most common stack:");
            sb.append(signature(example.get(top.get(0).getKey()), 30).replace(" < ", "\n      < "));
        }
        Quasium.LOGGER.warn(sb.toString());
    }

    private static void reportSpikes() {
        List<Map.Entry<String, Integer>> top = new ArrayList<>(spikeCounts.entrySet());
        top.sort((a, b) -> b.getValue() - a.getValue());
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("Spike summary (last 10 s): %d frames of 8 ms or more (avg %.1f ms), %d render-thread samples taken after 5 ms; top:",
                spikeFrames, spikeMsSum / (double) Math.max(1, spikeFrames), spikeSamples));
        for (int i = 0; i < Math.min(8, top.size()); i++) {
            Map.Entry<String, Integer> e = top.get(i);
            sb.append(String.format("%n  %3.0f%%  %s", 100.0 * e.getValue() / spikeSamples, e.getKey()));
        }
        for (int i = 0; i < Math.min(3, top.size()); i++) {
            sb.append(String.format("%n  stack #%d:%n      ", i + 1))
                    .append(spikeExample.get(top.get(i).getKey()).replace(" < ", "\n      < "));
        }
        Quasium.LOGGER.warn(sb.toString());
    }

    /** The first {@code n} frames worth reading: JDK internals at the top are skipped. */
    private static String signature(StackTraceElement[] st, int n) {
        StringBuilder sb = new StringBuilder();
        int taken = 0;
        boolean skipping = true;
        for (StackTraceElement f : st) {
            String c = f.getClassName();
            if (skipping && (c.startsWith("java.") || c.startsWith("jdk.") || c.startsWith("sun."))) continue;
            skipping = false;
            if (taken > 0) sb.append(" < ");
            String simple = c.substring(c.lastIndexOf('.') + 1);
            sb.append(simple).append('.').append(f.getMethodName());
            if (f.getLineNumber() > 0) sb.append(':').append(f.getLineNumber());
            if (++taken >= n) break;
        }
        return sb.toString();
    }
}
