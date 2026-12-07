package com.periut.retroapi.mixin.register;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.periut.retroapi.register.block.RetroPositionalLuminance;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** {@link RetroPositionalLuminance} in {@code World.updateLight}, the single-position light check. */
@Mixin(World.class)
public abstract class PositionalLuminanceWorldMixin {
	@ModifyExpressionValue(method = "updateLight(Lnet/minecraft/world/LightType;IIII)V", at = @At(value = "FIELD",
		target = "Lnet/minecraft/block/Block;BLOCKS_LIGHT_LUMINANCE:[I"))
	private int[] retroapi$positionalLuminance(int[] luminance, @Local(argsOnly = true, ordinal = 0) int x,
			@Local(argsOnly = true, ordinal = 1) int y, @Local(argsOnly = true, ordinal = 2) int z) {
		World world = (World) (Object) this;
		return RetroPositionalLuminance.table(luminance, world, world.getBlockId(x, y, z), x, y, z);
	}
}
