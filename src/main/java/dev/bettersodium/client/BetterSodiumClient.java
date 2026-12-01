package dev.bettersodium.client;

import dev.bettersodium.core.BetterSodiumConfig;
import dev.bettersodium.core.FrameRecorder;
import dev.bettersodium.core.GpuInfo;
import dev.bettersodium.core.HardwareProfile;
import dev.bettersodium.core.LowEndMode;
import dev.bettersodium.core.ParticleVisibility;
import dev.bettersodium.core.PerformanceTier;
import dev.bettersodium.ui.PageCatalog;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.VideoSettingsScreen;
import net.fabricmc.loader.api.FabricLoader;
import org.lwjgl.opengl.GL11;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Foundation entrypoint. Uses no Mixins and touches no vanilla rendering. It detects hardware,
 * resolves the Low-End tier and logs/writes a report. Rendering optimizations are NOT implemented.
 */
public final class BetterSodiumClient implements ClientModInitializer {

    public static final String MOD_ID = "better-sodium";
    private static final Logger LOGGER = LoggerFactory.getLogger("Better Sodium");

    /** Last screen that was not the vanilla video settings, so Close can return to it. */
    private Screen previous;

    @Override
    public void onInitializeClient() {
        Path configDir = FabricLoader.getInstance().getConfigDir();
        Path cfgFile = configDir.resolve("better-sodium.properties");
        BetterSodiumConfig cfg = BetterSodiumConfig.load(cfgFile);
        ParticleVisibility.load(cfg);
        FrameRecorder recorder = FrameRecorder.init(configDir.resolve("better-sodium-bench"));
        if (!Files.exists(cfgFile)) {
            try { cfg.save(cfgFile); } catch (Exception e) { LOGGER.warn("Could not write default config", e); }
        }

        // Mixin-free replacement of the vanilla Video Settings screen. UNVERIFIED class path for 1.21.11.
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            long now = System.nanoTime();
            recorder.tick(now, client.level != null);
            String done = recorder.takeSummary();
            if (done != null) LOGGER.info("Benchmark finished:\n{}", done);
            if (recorder.takeInactiveWarning(now)) LOGGER.warn("Benchmark armed but no frames were seen: the frame hook did not apply. Results unavailable.");

            Screen current = client.screen;
            // Do not fight Sodium over the Video Settings screen when both are installed (benchmark A/B runs).
            if (current instanceof VideoSettingsScreen && !FabricLoader.getInstance().isModLoaded("sodium")) {
                String version = FabricLoader.getInstance().getModContainer(MOD_ID)
                        .map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("dev");
                client.setScreen(new BetterSodiumScreen(previous, PageCatalog.build(new VanillaAdapter(client.options), cfg), version, () -> {
                    client.options.save();
                    try { cfg.save(cfgFile); } catch (Exception e) { LOGGER.warn("Could not save config", e); }
                }));
            } else if (current != null && !(current instanceof BetterSodiumScreen)) {
                previous = current;
            }
        });

        // The GL context is only guaranteed current once the client has started.
        ClientLifecycleEvents.CLIENT_STARTED.register(client -> {
            try {
                GpuInfo gpu = readGpu();
                HardwareProfile hw = HardwareProfile.detect(gpu);
                PerformanceTier detected = LowEndMode.classify(hw);
                PerformanceTier tier = LowEndMode.effectiveTier(cfg.lowEndMode, detected);
                LowEndMode.Recommendations rec = LowEndMode.recommend(tier, hw, cfg.meshingThreadsOverride);

                recorder.setEnvironment("gpu: " + gpu.renderer() + " | cores: " + hw.logicalCores() + " | max heap MB: " + hw.maxHeapMb());
                String report = "Better Sodium foundation report (nothing below is applied to rendering yet)\n"
                        + "GPU: " + gpu.renderer() + " | vendor: " + gpu.vendor() + " | GL: " + gpu.version() + "\n"
                        + "Cores: " + hw.logicalCores() + " | Max heap MB: " + hw.maxHeapMb()
                        + " | Physical RAM MB: " + hw.physicalRamMb() + "\n"
                        + "Integrated GPU (heuristic): " + gpu.isLikelyIntegrated() + "\n"
                        + "Detected tier: " + detected + " | Setting: " + cfg.lowEndMode + " | Effective tier: " + tier + "\n"
                        + "Recommended meshing threads: " + rec.meshingThreads() + "\n";
                LOGGER.info("\n{}", report);
                if (cfg.writeReport) {
                    Files.writeString(configDir.resolve("better-sodium-report.txt"), report);
                }
            } catch (Throwable t) {
                LOGGER.warn("Hardware detection failed; Better Sodium stays inactive", t);
            }
        });
    }

    private static GpuInfo readGpu() {
        try {
            return new GpuInfo(GL11.glGetString(GL11.GL_VENDOR), GL11.glGetString(GL11.GL_RENDERER),
                    GL11.glGetString(GL11.GL_VERSION));
        } catch (Throwable t) {
            return GpuInfo.UNKNOWN;
        }
    }
}
