package dev.bettersodium.core;

import java.io.IOException;
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

/**
 * Records per-frame times for controlled benchmarks. Disabled unless started with
 * -Dbettersodium.bench=<seconds>. Optional: -Dbettersodium.bench.warmup=<seconds> (default 10),
 * -Dbettersodium.bench.label=<name> (default "run").
 *
 * Flow: WAITING_WORLD -> (arm when a world is loaded) WARMUP -> RECORDING -> DONE. Frame time is the gap
 * between consecutive frame starts, so it includes buffer swap / VSync waits, which is what the player feels.
 * No allocation happens while recording (a preallocated array is filled). Pure Java; time is injected.
 */
public final class FrameRecorder {
    public enum State { DISABLED, WAITING_WORLD, WARMUP, RECORDING, DONE }

    private static volatile FrameRecorder instance = new FrameRecorder(0, 0, "run", null);

    public static FrameRecorder get() { return instance; }

    public static FrameRecorder init(Path outDir) {
        int duration = Integer.getInteger("bettersodium.bench", 0);
        int warmup = Integer.getInteger("bettersodium.bench.warmup", 10);
        String label = System.getProperty("bettersodium.bench.label", "run").replaceAll("[^A-Za-z0-9_.-]", "_");
        instance = new FrameRecorder(duration, warmup, label, outDir);
        return instance;
    }

    private final long warmupNs, durationNs;
    private final String label;
    private final Path outDir;
    private final long[] deltas;
    private volatile State state;
    private int count;
    private long warmupEnd, recordStart, prev, armedAt;
    private boolean hookSeen, warnedInactive;
    private long gcCountStart, gcMillisStart;
    private String summary;
    private String environment = "";

    public FrameRecorder(int durationSec, int warmupSec, String label, Path outDir) {
        this.durationNs = durationSec * 1_000_000_000L;
        this.warmupNs = warmupSec * 1_000_000_000L;
        this.label = label;
        this.outDir = outDir;
        this.deltas = new long[Math.max(0, durationSec) * 2000 + 16];
        this.state = durationSec > 0 ? State.WAITING_WORLD : State.DISABLED;
    }

    public State state() { return state; }
    public void setEnvironment(String env) { this.environment = env == null ? "" : env; }

    /** Call every client tick with the current time and whether a world is loaded. Cheap when disabled. */
    public void tick(long nowNs, boolean worldLoaded) {
        if (state == State.WAITING_WORLD && worldLoaded) {
            armedAt = nowNs;
            warmupEnd = nowNs + warmupNs;
            state = State.WARMUP;
        }
    }

    /** Call once at the start of every frame. */
    public void onFrame(long nowNs) {
        State s = state;
        if (s == State.DISABLED || s == State.WAITING_WORLD || s == State.DONE) return;
        hookSeen = true;
        if (s == State.WARMUP) {
            if (nowNs >= warmupEnd) {
                recordStart = nowNs; prev = nowNs; count = 0;
                long[] gc = gcTotals(); gcCountStart = gc[0]; gcMillisStart = gc[1];
                state = State.RECORDING;
            }
            return;
        }
        deltas[count++] = nowNs - prev;
        prev = nowNs;
        if (nowNs - recordStart >= durationNs || count >= deltas.length) finish();
    }

    /** Returns true once when armed for over 5 s but the per-frame hook never fired (bench mixin not applied). */
    public boolean takeInactiveWarning(long nowNs) {
        if (warnedInactive) return false;
        boolean bad = (state == State.WARMUP || state == State.RECORDING) && !hookSeen && nowNs - armedAt > 5_000_000_000L;
        if (bad) warnedInactive = true;
        return bad;
    }

    /** Returns the summary exactly once after the run finishes, else null. */
    public String takeSummary() { String s = summary; summary = null; return s; }

    private void finish() {
        double[] ms = new double[count];
        for (int i = 0; i < count; i++) ms[i] = deltas[i] / 1_000_000.0;
        FrameStats st = FrameStats.compute(ms);
        long[] gc = gcTotals();
        Runtime rt = Runtime.getRuntime();
        StringBuilder sb = new StringBuilder();
        sb.append("label: ").append(label).append('\n');
        if (!environment.isEmpty()) sb.append(environment).append('\n');
        sb.append(st.summaryLine()).append('\n');
        sb.append(String.format(Locale.ROOT, "gc: %d collections, %d ms total during run | heap used at end: %d MB of max %d MB%n",
                gc[0] - gcCountStart, gc[1] - gcMillisStart, (rt.totalMemory() - rt.freeMemory()) >> 20, rt.maxMemory() >> 20));
        summary = sb.toString();
        state = State.DONE;
        if (outDir != null) {
            try {
                Files.createDirectories(outDir);
                StringBuilder csv = new StringBuilder("frame_ms\n");
                for (double v : ms) csv.append(String.format(Locale.ROOT, "%.4f%n", v));
                Files.writeString(outDir.resolve("bench-" + label + ".csv"), csv);
                Files.writeString(outDir.resolve("bench-" + label + ".txt"), summary);
            } catch (IOException e) {
                summary += "could not write results: " + e + "\n";
            }
        }
    }

    private static long[] gcTotals() {
        long c = 0, t = 0;
        for (GarbageCollectorMXBean b : ManagementFactory.getGarbageCollectorMXBeans()) {
            if (b.getCollectionCount() > 0) c += b.getCollectionCount();
            if (b.getCollectionTime() > 0) t += b.getCollectionTime();
        }
        return new long[] { c, t };
    }
}
