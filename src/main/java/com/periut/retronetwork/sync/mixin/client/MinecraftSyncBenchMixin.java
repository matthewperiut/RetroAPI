package com.periut.retronetwork.sync.mixin.client;

import com.periut.retronetwork.sync.debug.SyncBench;

import net.minecraft.client.Minecraft;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Drives {@link SyncBench}; does nothing unless -Dretronetwork.syncbench is set. */
@Mixin(Minecraft.class)
public class MinecraftSyncBenchMixin {

	@Inject(method = "tick", at = @At("TAIL"))
	private void retronetwork$syncBench(CallbackInfo ci) {
		if (SyncBench.ACTIVE) SyncBench.tick((Minecraft) (Object) this);
	}
}
