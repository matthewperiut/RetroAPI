package com.periut.retronetwork.chunk.mixin.client;

import com.periut.retronetwork.chunk.debug.ChunkBench;

import net.minecraft.client.Minecraft;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MinecraftChunkBenchMixin {

	@Inject(method = "tick", at = @At("HEAD"))
	private void retronetwork$chunkBench(CallbackInfo ci) {
		if (ChunkBench.ACTIVE) ChunkBench.tick((Minecraft) (Object) this);
	}

	/** Start of each pass of the game loop: one frame. */
	@Inject(method = "run", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/math/Box;resetCacheCount()V"))
	private void retronetwork$chunkBenchFrame(CallbackInfo ci) {
		if (ChunkBench.ACTIVE) ChunkBench.frame();
	}
}
