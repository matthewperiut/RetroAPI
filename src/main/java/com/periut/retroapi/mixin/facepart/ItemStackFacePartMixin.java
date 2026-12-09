package com.periut.retroapi.mixin.facepart;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.periut.retroapi.facepart.RetroFaceParts;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;

/** A face part host item used on a block of loose face parts: see {@link RetroFaceParts#useHostItem}. */
@Mixin(ItemStack.class)
public abstract class ItemStackFacePartMixin {
	@WrapMethod(method = "useOnBlock")
	private boolean retroapi$hostIntoLooseParts(PlayerEntity player, World world, int x, int y, int z, int side,
			Operation<Boolean> original) {
		return RetroFaceParts.useHostItem((ItemStack) (Object) this, player, world, x, y, z, side,
			(cx, cy, cz) -> original.call(player, world, cx, cy, cz, side));
	}
}
