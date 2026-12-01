package dev.bettersodium.core;

/**
 * Classifies hardware and derives scheduling recommendations.
 *
 * <p>IMPORTANT: thresholds and thread counts are initial heuristics. They have NOT been
 * validated by benchmarks yet and are not applied to any renderer in this build.
 */
public final class LowEndMode {

    private LowEndMode() {}

    public record Recommendations(int meshingThreads) {}

    public static PerformanceTier classify(HardwareProfile hw) {
        boolean integrated = hw.gpu().isLikelyIntegrated();
        boolean ramKnown = hw.physicalRamMb() > 0;

        if (integrated && hw.gpu().isIntel()) return PerformanceTier.LOW;
        if (hw.logicalCores() <= 2) return PerformanceTier.LOW;
        if (ramKnown && hw.physicalRamMb() <= 8192 + 512) return PerformanceTier.LOW;
        if (hw.maxHeapMb() < 1536) return PerformanceTier.LOW;

        if (integrated || hw.logicalCores() <= 4 || (ramKnown && hw.physicalRamMb() <= 16384 + 512)) {
            return PerformanceTier.MID;
        }
        return PerformanceTier.HIGH;
    }

    /** Applies the user's mode setting on top of the detected tier. */
    public static PerformanceTier effectiveTier(BetterSodiumConfig.LowEndSetting setting, PerformanceTier detected) {
        return switch (setting) {
            case ON -> PerformanceTier.LOW;
            case OFF -> detected == PerformanceTier.LOW ? PerformanceTier.MID : detected;
            case AUTO -> detected;
        };
    }

    public static Recommendations recommend(PerformanceTier tier, HardwareProfile hw, int overrideThreads) {
        int cores = hw.logicalCores();
        int threads = switch (tier) {
            case LOW -> Math.max(1, Math.min(2, cores - 2));
            case MID -> Math.max(1, Math.min(4, cores - 1));
            case HIGH -> Math.max(2, Math.min(8, cores - 1));
        };
        if (overrideThreads > 0) {
            threads = overrideThreads;
        }
        return new Recommendations(threads);
    }
}
