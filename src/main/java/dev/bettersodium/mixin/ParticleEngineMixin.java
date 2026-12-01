package dev.bettersodium.mixin;

import dev.bettersodium.core.ParticleVisibility;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * One small HEAD injection: returning null from createParticle means "no particle", which is what
 * vanilla does when a type has no provider. UNVERIFIED against 1.21.11: the method name and parameter list
 * are from memory. defaultRequire=1 in the mixin config makes a wrong signature fail loudly at launch
 * instead of silently doing nothing.
 */
@Mixin(ParticleEngine.class)
public abstract class ParticleEngineMixin {

    @Inject(method = "createParticle", at = @At("HEAD"), cancellable = true)
    private void bettersodium$hideParticles(ParticleOptions options, double x, double y, double z,
                                            double xSpeed, double ySpeed, double zSpeed,
                                            CallbackInfoReturnable<Particle> cir) {
        Object type = options.getType();
        if ((type == ParticleTypes.EXPLOSION && !ParticleVisibility.showExplosion)
                || (type == ParticleTypes.EXPLOSION_EMITTER && !ParticleVisibility.showExplosionEmitter)) {
            cir.setReturnValue(null);
        }
    }
}
