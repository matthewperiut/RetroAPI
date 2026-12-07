package com.periut.retroapi.mixin.fluid;

import net.minecraft.block.Block;
import net.minecraft.block.LiquidBlock;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * {@code World.canPlace} (used by block items, reeds/cake-style items and falling sand) treats only the
 * four vanilla liquid block objects (plus fire and snow) as replaceable, by identity. A modded liquid -
 * BuildCraft oil, any {@code LiquidBlock} subclass - therefore blocked placement: clicking a block face
 * next to oil did nothing. Treat every {@code LiquidBlock} like water/lava: the block found at the target
 * position is replaced as if it were air.
 */
@Mixin(World.class)
public class LiquidReplaceableMixin {

	@ModifyVariable(method = "canPlace", at = @At(value = "STORE", ordinal = 0), ordinal = 0)
	private Block retroapi$modLiquidsReplaceable(Block existing) {
		return existing instanceof LiquidBlock ? null : existing;
	}
}
