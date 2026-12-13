package com.periut.retroapi.mixin.network;

import com.periut.retroapi.network.LightMarks;
import net.minecraft.world.LightType;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Brackets {@code setLight}, so a chunk mark it makes is known to be light only ({@link LightMarks}). Server. */
@Mixin(World.class)
public class WorldLightMarkMixin {
	@Inject(method = "setLight", at = @At("HEAD"))
	private void retroapi$lightEnter(LightType type, int x, int y, int z, int value, CallbackInfo ci) {
		LightMarks.enter();
	}

	@Inject(method = "setLight", at = @At("RETURN"))
	private void retroapi$lightExit(LightType type, int x, int y, int z, int value, CallbackInfo ci) {
		LightMarks.exit();
	}
}
