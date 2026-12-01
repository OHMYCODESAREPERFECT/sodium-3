package dev.bettersodium.core;

import java.util.Arrays;

/** Frame-time statistics. Pure Java. "Low" FPS = average FPS over the slowest N% of frames. */
public record FrameStats(int frames, double seconds, double avgFps, double p50Ms, double p95Ms, double p99Ms,
                         double maxMs, double low1Fps, double low01Fps, int stutters) {

    public static FrameStats compute(double[] frameMs) {
        int n = frameMs.length;
        if (n == 0) return new FrameStats(0, 0, 0, 0, 0, 0, 0, 0, 0, 0);
        double[] asc = frameMs.clone();
        Arrays.sort(asc);
        double sum = 0;
        for (double v : asc) sum += v;
        double median = percentile(asc, 0.50);
        int stutters = 0;
        for (double v : asc) if (v > 2 * median) stutters++;
        return new FrameStats(n, sum / 1000.0, n / (sum / 1000.0), median, percentile(asc, 0.95),
                percentile(asc, 0.99), asc[n - 1], lowFps(asc, 0.01), lowFps(asc, 0.001), stutters);
    }

    /** Nearest-rank percentile on an ascending array. */
    static double percentile(double[] asc, double p) {
        int idx = (int) Math.ceil(p * asc.length) - 1;
        return asc[Math.max(0, Math.min(asc.length - 1, idx))];
    }

    /** Average FPS over the slowest ceil(n*fraction) frames. */
    static double lowFps(double[] asc, double fraction) {
        int k = Math.max(1, (int) Math.ceil(asc.length * fraction));
        double sum = 0;
        for (int i = asc.length - k; i < asc.length; i++) sum += asc[i];
        return 1000.0 / (sum / k);
    }

    public String summaryLine() {
        return String.format("frames=%d avg=%.1f fps  1%%low=%.1f  0.1%%low=%.1f  p50=%.2fms p95=%.2fms p99=%.2fms max=%.2fms  stutters(>2x median)=%d",
                frames, avgFps, low1Fps, low01Fps, p50Ms, p95Ms, p99Ms, maxMs, stutters);
    }
}
