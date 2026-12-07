package com.periut.retroapi.mixin.osl;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * osl-items rewrites {@code new ItemStack(block, ...)} to look the block's item up in OSL's own registry.
 * Blocks registered through RetroAPI are not in that map, so the lookup returns 0 and the stack becomes
 * air. When OSL has no answer, fall back to vanilla behaviour: the item shares the block's id.
 */
@Pseudo
@Mixin(targets = "net.ornithemc.osl.items.impl.item.ItemUtil", remap = false)
public class OslItemUtilMixin {
	@ModifyReturnValue(method = "itemId(Lnet/minecraft/block/Block;)I", at = @At("RETURN"))
	private static int retroapi$vanillaFallback(int itemId, Block block) {
		return itemId == 0 && block != null ? block.id : itemId;
	}
}
