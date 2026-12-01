package dev.bettersodium.core;

/**
 * Which particle groups are visible. Read on the render thread by the particle hook, written when the
 * options screen applies or the config loads. Pure Java; the hook itself lives in dev.bettersodium.mixin.
 */
public final class ParticleVisibility {
    private ParticleVisibility() {}

    public static volatile boolean showExplosion = true;
    public static volatile boolean showExplosionEmitter = true;

    public static void load(BetterSodiumConfig cfg) {
        showExplosion = cfg.showExplosion;
        showExplosionEmitter = cfg.showExplosionEmitter;
    }
}
