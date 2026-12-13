package com.periut.retrotweaks.mixin.world;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.periut.retrotweaks.config.Config;
import com.periut.retrotweaks.feature.light.PendingLight;

import net.minecraft.world.LightType;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.light.LightUpdate;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * {@link PendingLight}: a column {@code updateLight} skips because a neighbouring chunk is missing is
 * remembered on its own chunk and queued again once that chunk's neighbours are all loaded.
 */
@Mixin(LightUpdate.class)
public class LightUpdateSkipMixin {

	@Shadow @Final public LightType lightType;
	@Shadow public int minY;
	@Shadow public int maxY;

	@WrapOperation(method = "updateLight", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;isRegionLoaded(IIII)Z"))
	private boolean retrotweaks$deferSkipped(World world, int x, int y, int z, int range, Operation<Boolean> original) {
		boolean loaded = original.call(world, x, y, z, range);
		if (!loaded && !world.isRemote && Config.BUGFIXES.chunkBorderLightFix
				&& PendingLight.loadedChunk(world, x, z) instanceof PendingLight chunk) {
			chunk.retrotweaks$deferLight(this.lightType, x & 15, Math.max(0, this.minY), Math.min(127, this.maxY), z & 15);
		}
		return loaded;
	}
}
