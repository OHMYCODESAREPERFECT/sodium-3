package dev.bettersodium.ui;

import dev.bettersodium.core.BetterSodiumConfig;
import dev.bettersodium.core.ParticleVisibility;
import java.util.List;

import static dev.bettersodium.ui.DisabledOption.box;
import static dev.bettersodium.ui.DisabledOption.text;
import static dev.bettersodium.ui.OptionPage.OptionGroup;

/**
 * The pages and rows, laid out like Sodium's (General, Quality, Performance, Advanced) plus Particles.
 * Rows backed by a real vanilla setting or Better Sodium's own config are live. Everything else is a
 * DisabledOption (struck through): it is NOT implemented yet and says so in its tooltip.
 */
public final class PageCatalog {
    private PageCatalog() {}

    private static OptionGroup g(UiOption... o) { return new OptionGroup("", List.of(o)); }

    public static OptionBook build(VanillaSettings v, BetterSodiumConfig cfg) {
        IntOption renderDistance = new IntOption("Render Distance", "How many chunks are drawn around you. Lower values give higher FPS on weak hardware.",
                2, 32, 1, v.renderDistance().getter(), v.renderDistance().setter(), n -> n + " Chunks").defaultTo(12);
        IntOption simulation = new IntOption("Simulation Distance", "How far away entities and blocks are ticked. Lower values reduce CPU load.",
                5, 32, 1, v.simulationDistance().getter(), v.simulationDistance().setter(), n -> n + " Chunks").defaultTo(12);
        EnumOption<VanillaSettings.Brightness> brightness = new EnumOption<>("Brightness", "Game brightness.",
                VanillaSettings.Brightness.class, v.brightness().getter(), v.brightness().setter()).defaultTo(VanillaSettings.Brightness.NORMAL);
        IntOption gui = new IntOption("GUI Scale", "Size of the interface. Auto picks the largest size that fits.",
                0, 6, 1, v.guiScale().getter(), v.guiScale().setter(), n -> n == 0 ? "Auto" : n + "x").defaultTo(0);
        BoolOption fullscreen = new BoolOption("Fullscreen", "Runs the game in a fullscreen window.",
                v.fullscreen().getter(), v.fullscreen().setter()).defaultTo(false);
        BoolOption vsync = new BoolOption("VSync", "Syncs frames to your monitor's refresh rate. Prevents tearing but can add input delay.",
                v.vsync().getter(), v.vsync().setter()).defaultTo(true);
        IntOption fps = new IntOption("Max Framerate", "Caps the frame rate. The top value means unlimited.",
                10, 260, 10, v.maxFramerate().getter(), v.maxFramerate().setter(), n -> n >= 260 ? "Unlimited" : n + " fps").defaultTo(120);
        EnumOption<VanillaSettings.AttackIndicator> attack = new EnumOption<>("Attack Indicator", "Where the attack cooldown indicator is shown.",
                VanillaSettings.AttackIndicator.class, v.attackIndicator().getter(), v.attackIndicator().setter()).defaultTo(VanillaSettings.AttackIndicator.CROSSHAIR);
        BoolOption autosave = new BoolOption("Autosave Indicator", "Shows an icon while the world is being saved.",
                v.autosaveIndicator().getter(), v.autosaveIndicator().setter()).defaultTo(true);

        EnumOption<VanillaSettings.ParticleLevel> particles = new EnumOption<>("Particles", "How many particles are spawned.",
                VanillaSettings.ParticleLevel.class, v.particles().getter(), v.particles().setter()).defaultTo(VanillaSettings.ParticleLevel.ALL);
        BoolOption smooth = new BoolOption("Smooth Lighting", "Smooths the lighting of blocks.",
                v.smoothLighting().getter(), v.smoothLighting().setter()).defaultTo(true);
        IntOption biome = new IntOption("Biome Blend", "How far biome colors blend between neighboring biomes.",
                0, 7, 1, v.biomeBlend().getter(), v.biomeBlend().setter(), n -> n == 0 ? "None" : Integer.toString(n)).defaultTo(2);
        IntOption entityDist = new IntOption("Entity Distance", "How far away entities are drawn, as a percentage of the default.",
                50, 500, 25, v.entityDistancePercent().getter(), v.entityDistancePercent().setter(), n -> n + "%").defaultTo(100);
        BoolOption shadows = new BoolOption("Entity Shadows", "Draws simple shadows under entities.",
                v.entityShadows().getter(), v.entityShadows().setter()).defaultTo(true);
        IntOption mipmaps = new IntOption("Mipmap Levels", "Smooths distant textures. Higher values look better but use more memory.",
                0, 4, 1, v.mipmapLevels().getter(), v.mipmapLevels().setter(), n -> n + "x").defaultTo(4);

        IntOption threads = new IntOption("Chunk Update Threads", "Override for the recommended chunk-builder thread count (Default = automatic). Stored in the config, but chunk building is not implemented yet, so it has no effect.",
                0, 16, 1, () -> cfg.meshingThreadsOverride, n -> cfg.meshingThreadsOverride = n, n -> n == 0 ? "Default" : Integer.toString(n)).defaultTo(0);
        EnumOption<BetterSodiumConfig.LowEndSetting> lowEnd = new EnumOption<>("Low-End Mode",
                "AUTO detects your hardware, ON forces low-end settings, OFF never uses them. Currently only affects the startup report; rendering tuning is not implemented yet.",
                BetterSodiumConfig.LowEndSetting.class, () -> cfg.lowEndMode, n -> cfg.lowEndMode = n).defaultTo(BetterSodiumConfig.LowEndSetting.AUTO);
        BoolOption report = new BoolOption("Write Startup Report", "Writes config/better-sodium-report.txt with detected hardware at startup.",
                () -> cfg.writeReport, n -> cfg.writeReport = n).defaultTo(true);

        BoolOption explosion = new BoolOption("Explosion", "Shows the small explosion particles. Uncheck to hide them, including the smaller bursts a big explosion spawns.",
                () -> cfg.showExplosion, n -> { cfg.showExplosion = n; ParticleVisibility.showExplosion = n; }).defaultTo(true);
        BoolOption explosionEmitter = new BoolOption("Explosion Emitter", "Shows the large explosion cloud from TNT, creepers and similar. Uncheck to hide it.",
                () -> cfg.showExplosionEmitter, n -> { cfg.showExplosionEmitter = n; ParticleVisibility.showExplosionEmitter = n; }).defaultTo(true);

        OptionPage general = new OptionPage("General", List.of(
                g(renderDistance, simulation, brightness),
                g(gui, fullscreen, text("Fullscreen Resolution", "Default"), vsync, fps),
                g(attack, autosave)));

        OptionPage quality = new OptionPage("Quality", List.of(
                g(box("Improved Transparency", false)),
                g(text("Clouds", "OFF"), text("Cloud Distance", "2 Chunks"), text("Weather Effect Radius", "3"), box("See-Through Leaves", true),
                        particles, smooth, biome, entityDist, shadows, box("Show Vignette", true)),
                g(text("Chunk Fade Time", "0.75 Seconds")),
                g(mipmaps, text("Texture Filtering", "RGSS"), text("Anisotropic Filtering", "Off"), text("Texel Interpolation", "Nearest")),
                g(text("Fluid Culling", "Optimized"), text("Fluid Shaping", "Vanilla"), text("Entity Sorting", "Default"))));

        OptionPage performance = new OptionPage("Performance", List.of(
                g(threads, text("Chunk Updates", "Deferred")),
                g(box("Use Block Face Culling", true), box("Use Fog Occlusion", true), box("Use Entity Culling", true),
                        box("Animate Only Visible Textures", true), box("Use No Error Context", true), text("Reduce FPS when AFK", "AFK")),
                g(text("Block Transparency Limits", "Safe")),
                g(lowEnd, report)));

        OptionPage advanced = new OptionPage("Advanced", List.of(
                g(box("Use Persistent Mapping", true), text("CPU Render-Ahead Limit", "3 frame(s)"))));

        OptionPage particlesPage = new OptionPage("Particles", List.of(
                new OptionGroup("Minecraft", List.of(explosion, explosionEmitter, box("Firework", true),
                        box("Flash", true), box("Poof", true), box("Tinted Leaves", true)))));

        return new OptionBook(List.of(general, quality, performance, advanced, particlesPage));
    }
}
