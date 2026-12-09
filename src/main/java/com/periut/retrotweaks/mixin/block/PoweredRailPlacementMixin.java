package com.periut.retrotweaks.mixin.block;

import com.periut.retrotweaks.config.Config;

import net.minecraft.block.Block;
import net.minecraft.block.RailBlock;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A powered rail placed next to a power source (a redstone torch, a powered block, or an already
 * powered rail line) lights up straight away.
 *
 * <p>Vanilla Beta bug: {@code RailBlock.onPlaced} only fixes the rail's shape and never checks power,
 * so the rail stays off until some later neighbour update. Release 1.5 fixed it the same way: a
 * powered rail runs its own {@code neighborUpdate} once it is placed.
 */
@Mixin(RailBlock.class)
public abstract class PoweredRailPlacementMixin {

	@Inject(method = "onPlaced(Lnet/minecraft/world/World;III)V", at = @At("TAIL"))
	private void retrotweaks$checkPowerOnPlace(World world, int x, int y, int z, CallbackInfo ci) {
		Block self = (Block) (Object) this;
		if (Config.BUGFIXES.poweredRailPlacementFix && !world.isRemote && self.id == Block.POWERED_RAIL.id
				&& world.getBlockId(x, y, z) == self.id) {
			self.neighborUpdate(world, x, y, z, self.id);
		}
	}
}
