package com.periut.retronetwork.light.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.periut.retronetwork.light.client.LightPlaceholder;

import net.minecraft.world.World;
import net.minecraft.world.chunk.light.LightUpdate;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** {@link LightPlaceholder}: on the client a column next to a chunk without data counts as not loaded. */
@Mixin(LightUpdate.class)
public class LightUpdatePlaceholderMixin {

	@WrapOperation(method = "updateLight", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;isRegionLoaded(IIII)Z"))
	private boolean retronetwork$skipNextToPlaceholder(World world, int x, int y, int z, int range, Operation<Boolean> original) {
		return original.call(world, x, y, z, range) && !(world.isRemote && LightPlaceholder.nextToPlaceholder(world, x, z, range));
	}
}
