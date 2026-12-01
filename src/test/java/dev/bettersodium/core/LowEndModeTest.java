package dev.bettersodium.core;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LowEndModeTest {

    private static final GpuInfo UHD630 = new GpuInfo("Intel", "Intel(R) UHD Graphics 630", "4.6");
    private static final GpuInfo NVIDIA = new GpuInfo("NVIDIA Corporation", "NVIDIA GeForce RTX 3060/PCIe/SSE2", "4.6");
    private static final GpuInfo ARC = new GpuInfo("Intel", "Intel(R) Arc(TM) A750 Graphics", "4.6");

    @Test void uhd630IsIntegratedAndLow() {
        assertTrue(UHD630.isLikelyIntegrated());
        assertEquals(PerformanceTier.LOW, LowEndMode.classify(new HardwareProfile(8, 4096, 16384, UHD630)));
    }

    @Test void arcIsNotIntegrated() { assertFalse(ARC.isLikelyIntegrated()); }

    @Test void eightGbMachineIsLow() {
        assertEquals(PerformanceTier.LOW, LowEndMode.classify(new HardwareProfile(8, 4096, 8192, NVIDIA)));
    }

    @Test void bigMachineIsHigh() {
        assertEquals(PerformanceTier.HIGH, LowEndMode.classify(new HardwareProfile(16, 8192, 32768, NVIDIA)));
    }

    @Test void unknownRamDoesNotForceLow() {
        assertEquals(PerformanceTier.HIGH, LowEndMode.classify(new HardwareProfile(12, 6144, -1, NVIDIA)));
    }

    @Test void settingOverrides() {
        assertEquals(PerformanceTier.LOW, LowEndMode.effectiveTier(BetterSodiumConfig.LowEndSetting.ON, PerformanceTier.HIGH));
        assertEquals(PerformanceTier.MID, LowEndMode.effectiveTier(BetterSodiumConfig.LowEndSetting.OFF, PerformanceTier.LOW));
        assertEquals(PerformanceTier.HIGH, LowEndMode.effectiveTier(BetterSodiumConfig.LowEndSetting.AUTO, PerformanceTier.HIGH));
    }

    @Test void threadsNeverBelowOneAndOverrideWins() {
        HardwareProfile dual = new HardwareProfile(2, 2048, 4096, UHD630);
        assertEquals(1, LowEndMode.recommend(PerformanceTier.LOW, dual, 0).meshingThreads());
        assertEquals(6, LowEndMode.recommend(PerformanceTier.LOW, dual, 6).meshingThreads());
    }

    @Test void configRoundTripAndGarbageTolerance(@TempDir Path dir) throws Exception {
        Path f = dir.resolve("c.properties");
        BetterSodiumConfig c = new BetterSodiumConfig();
        c.lowEndMode = BetterSodiumConfig.LowEndSetting.ON;
        c.meshingThreadsOverride = 3;
        c.showExplosion = false;
        c.save(f);
        BetterSodiumConfig l = BetterSodiumConfig.load(f);
        assertEquals(BetterSodiumConfig.LowEndSetting.ON, l.lowEndMode);
        assertEquals(3, l.meshingThreadsOverride);
        assertFalse(l.showExplosion);
        assertTrue(l.showExplosionEmitter);

        Files.writeString(f, "lowEndMode=banana\nmeshingThreadsOverride=99999\n");
        BetterSodiumConfig g = BetterSodiumConfig.load(f);
        assertEquals(BetterSodiumConfig.LowEndSetting.AUTO, g.lowEndMode);
        assertEquals(64, g.meshingThreadsOverride);
        assertEquals(BetterSodiumConfig.LowEndSetting.AUTO, BetterSodiumConfig.load(dir.resolve("missing")).lowEndMode);
    }
}
