package dev.bettersodium.client;

import dev.bettersodium.ui.VanillaSettings;
import net.minecraft.client.Options;

/**
 * Maps vanilla Options to the neutral VanillaSettings interface.
 * UNVERIFIED against 1.21.11: accessor names and enum names follow Mojang mappings from memory
 * (OptionInstance get()/set()). Fix compile errors here; nothing else touches Options.
 */
final class VanillaAdapter implements VanillaSettings {
    private final Options o;
    VanillaAdapter(Options o) { this.o = o; }

    @Override public Binding<Integer> renderDistance() { return new Binding<>(() -> o.renderDistance().get(), v -> o.renderDistance().set(v)); }
    @Override public Binding<Integer> simulationDistance() { return new Binding<>(() -> o.simulationDistance().get(), v -> o.simulationDistance().set(v)); }
    @Override public Binding<Integer> guiScale() { return new Binding<>(() -> o.guiScale().get(), v -> o.guiScale().set(v)); }
    @Override public Binding<Boolean> fullscreen() { return new Binding<>(() -> o.fullscreen().get(), v -> o.fullscreen().set(v)); }
    @Override public Binding<Boolean> vsync() { return new Binding<>(() -> o.enableVsync().get(), v -> o.enableVsync().set(v)); }
    @Override public Binding<Integer> maxFramerate() { return new Binding<>(() -> o.framerateLimit().get(), v -> o.framerateLimit().set(v)); }
    @Override public Binding<Boolean> autosaveIndicator() { return new Binding<>(() -> o.showAutosaveIndicator().get(), v -> o.showAutosaveIndicator().set(v)); }
    @Override public Binding<Boolean> smoothLighting() { return new Binding<>(() -> o.ambientOcclusion().get(), v -> o.ambientOcclusion().set(v)); }
    @Override public Binding<Integer> biomeBlend() { return new Binding<>(() -> o.biomeBlendRadius().get(), v -> o.biomeBlendRadius().set(v)); }
    @Override public Binding<Boolean> entityShadows() { return new Binding<>(() -> o.entityShadows().get(), v -> o.entityShadows().set(v)); }
    @Override public Binding<Integer> mipmapLevels() { return new Binding<>(() -> o.mipmapLevels().get(), v -> o.mipmapLevels().set(v)); }

    @Override public Binding<Integer> entityDistancePercent() {
        return new Binding<>(() -> (int) Math.round(o.entityDistanceScaling().get() * 100.0),
                v -> o.entityDistanceScaling().set(v / 100.0));
    }

    @Override public Binding<Brightness> brightness() {
        return new Binding<>(() -> {
            double g = o.gamma().get();
            return g < 0.125 ? Brightness.MOODY : g < 0.375 ? Brightness.DIM : g < 0.75 ? Brightness.NORMAL : Brightness.BRIGHT;
        }, v -> o.gamma().set(switch (v) { case MOODY -> 0.0; case DIM -> 0.25; case NORMAL -> 0.5; case BRIGHT -> 1.0; }));
    }

    @Override public Binding<AttackIndicator> attackIndicator() {
        return new Binding<>(() -> AttackIndicator.valueOf(o.attackIndicator().get().name()),
                v -> o.attackIndicator().set(Enum.valueOf(o.attackIndicator().get().getDeclaringClass(), v.name())));
    }

    @Override public Binding<ParticleLevel> particles() {
        return new Binding<>(() -> ParticleLevel.valueOf(o.particles().get().name()),
                v -> o.particles().set(Enum.valueOf(o.particles().get().getDeclaringClass(), v.name())));
    }
}
