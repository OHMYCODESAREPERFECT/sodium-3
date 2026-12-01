package dev.bettersodium.mixin;

import dev.bettersodium.core.FrameRecorder;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Benchmark-only frame boundary hook. Lives in its own, NON-required mixin config so that a wrong
 * signature disables benchmarking instead of crashing the game (the recorder then logs that the hook is
 * inactive). UNVERIFIED against 1.21.11: runTick(boolean) is from memory. Cost when benchmarking is off:
 * one volatile read per frame.
 */
@Mixin(Minecraft.class)
public abstract class MinecraftBenchMixin {
    @Inject(method = "runTick", at = @At("HEAD"), require = 0)
    private void bettersodium$frameStart(boolean tick, CallbackInfo ci) {
        FrameRecorder.get().onFrame(System.nanoTime());
    }
}
