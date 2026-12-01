package dev.bettersodium.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class FrameStatsTest {

    private static boolean near(double a, double b, double eps) { return Math.abs(a - b) <= eps; }

    @Test void constantFramesGiveExactFps() {
        double[] ms = new double[1000];
        java.util.Arrays.fill(ms, 10.0); // 100 FPS
        FrameStats s = FrameStats.compute(ms);
        assertTrue(near(s.avgFps(), 100, 1e-9));
        assertTrue(near(s.low1Fps(), 100, 1e-9));
        assertEquals(0, s.stutters());
    }

    @Test void spikesLowerOnePercentLowButBarelyMoveTheAverage() {
        double[] ms = new double[1000];
        java.util.Arrays.fill(ms, 10.0);
        for (int i = 0; i < 10; i++) ms[i * 100] = 100.0; // 1% of frames at 100 ms
        FrameStats s = FrameStats.compute(ms);
        assertTrue(near(s.low1Fps(), 10.0, 1e-9), "1% low is the 10 spike frames: " + s.low1Fps());
        assertEquals(10, s.stutters());
        assertTrue(s.avgFps() > 80, "average hides the spikes: " + s.avgFps());
    }

    @Test void emptyInputIsSafe() {
        assertEquals(0, FrameStats.compute(new double[0]).frames());
    }

    @Test void recorderWarmsUpRecordsAndFinishes() {
        FrameRecorder r = new FrameRecorder(2, 1, "t", null); // 2 s run after 1 s warmup, no file output
        assertEquals(FrameRecorder.State.WAITING_WORLD, r.state());
        long t = 0;
        r.onFrame(t); // ignored: no world yet
        r.tick(t, true);
        assertEquals(FrameRecorder.State.WARMUP, r.state());
        for (int i = 0; i < 400 && r.state() != FrameRecorder.State.DONE; i++) { t += 10_000_000L; r.onFrame(t); } // 10 ms frames
        assertEquals(FrameRecorder.State.DONE, r.state());
        String s = r.takeSummary();
        assertNotNull(s);
        assertTrue(s.contains("avg=100.0"), s);
        assertNull(r.takeSummary(), "summary is delivered once");
    }

    @Test void disabledRecorderDoesNothing() {
        FrameRecorder r = new FrameRecorder(0, 0, "t", null);
        r.tick(0, true);
        r.onFrame(1);
        assertEquals(FrameRecorder.State.DISABLED, r.state());
    }

    @Test void inactiveHookIsReportedOnce() {
        FrameRecorder r = new FrameRecorder(10, 1, "t", null);
        r.tick(0, true);
        assertFalse(r.takeInactiveWarning(1_000_000_000L));
        assertTrue(r.takeInactiveWarning(6_000_000_000L));
        assertFalse(r.takeInactiveWarning(7_000_000_000L));
    }
}
