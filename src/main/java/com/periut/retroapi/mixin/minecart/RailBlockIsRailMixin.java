package com.periut.retroapi.mixin.minecart;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.periut.retroapi.minecart.RetroRails;
import net.minecraft.block.RailBlock;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Makes ids registered with {@link RetroRails} count as rails; every other id keeps vanilla's answer. */
@Mixin(RailBlock.class)
public abstract class RailBlockIsRailMixin {

	@ModifyReturnValue(method = "isRail(Lnet/minecraft/world/World;III)Z", at = @At("RETURN"))
	private static boolean retroapi$isRailAt(boolean original, World world, int x, int y, int z) {
		return original || RetroRails.isRegistered(world.getBlockId(x, y, z));
	}

	@ModifyReturnValue(method = "isRail(I)Z", at = @At("RETURN"))
	private static boolean retroapi$isRailId(boolean original, int id) {
		return original || RetroRails.isRegistered(id);
	}
}
