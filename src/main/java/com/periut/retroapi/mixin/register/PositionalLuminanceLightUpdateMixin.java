package com.periut.retroapi.mixin.register;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.periut.retroapi.register.block.RetroPositionalLuminance;
import net.minecraft.world.World;
import net.minecraft.world.chunk.light.LightUpdate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * {@link RetroPositionalLuminance} in the light engine's propagation loop: the block id lookup records the
 * position, and the following {@code BLOCKS_LIGHT_LUMINANCE[id]} read gets that position's table.
 */
@Mixin(LightUpdate.class)
public abstract class PositionalLuminanceLightUpdateMixin {
	@Unique private World retroapi$world;
	@Unique private int retroapi$id;
	@Unique private int retroapi$x;
	@Unique private int retroapi$y;
	@Unique private int retroapi$z;

	@WrapOperation(method = "updateLight", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;getBlockId(III)I"))
	private int retroapi$rememberPosition(World world, int x, int y, int z, Operation<Integer> original) {
		int id = original.call(world, x, y, z);
		this.retroapi$world = world;
		this.retroapi$id = id;
		this.retroapi$x = x;
		this.retroapi$y = y;
		this.retroapi$z = z;
		return id;
	}

	@ModifyExpressionValue(method = "updateLight", at = @At(value = "FIELD",
		target = "Lnet/minecraft/block/Block;BLOCKS_LIGHT_LUMINANCE:[I"))
	private int[] retroapi$positionalLuminance(int[] luminance) {
		return RetroPositionalLuminance.table(luminance, this.retroapi$world, this.retroapi$id,
			this.retroapi$x, this.retroapi$y, this.retroapi$z);
	}
}
