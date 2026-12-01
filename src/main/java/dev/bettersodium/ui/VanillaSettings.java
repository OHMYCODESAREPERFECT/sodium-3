package dev.bettersodium.ui;

import java.util.function.Consumer;
import java.util.function.Supplier;

/** Access to the vanilla settings shown on the General/Quality pages. Implemented over Minecraft's Options in the client package. */
public interface VanillaSettings {
    record Binding<T>(Supplier<T> getter, Consumer<T> setter) {}

    enum Brightness { MOODY, DIM, NORMAL, BRIGHT }
    enum AttackIndicator { OFF, CROSSHAIR, HOTBAR }
    enum ParticleLevel { ALL, DECREASED, MINIMAL }

    Binding<Integer> renderDistance();
    Binding<Integer> simulationDistance();
    Binding<Brightness> brightness();
    /** 0 = Auto. */
    Binding<Integer> guiScale();
    Binding<Boolean> fullscreen();
    Binding<Boolean> vsync();
    Binding<Integer> maxFramerate();
    Binding<AttackIndicator> attackIndicator();
    Binding<Boolean> autosaveIndicator();
    Binding<ParticleLevel> particles();
    Binding<Boolean> smoothLighting();
    Binding<Integer> biomeBlend();
    /** Percent, 50..500. */
    Binding<Integer> entityDistancePercent();
    Binding<Boolean> entityShadows();
    Binding<Integer> mipmapLevels();
}
