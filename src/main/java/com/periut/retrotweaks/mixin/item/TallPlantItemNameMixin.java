package com.periut.retrotweaks.mixin.item;

import com.periut.retrotweaks.config.Config;
import com.periut.retrotweaks.feature.flora.TallPlantVariants;

import net.minecraft.block.Block;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Names the three tall-plant variants apart: Dead Shrub, Short Grass and Fern.
 *
 * <p>{@code BlockItem.getTranslationKey(ItemStack)} ignores the stack, so all three metas of block 31
 * share one label; varying the key by damage is how vanilla names wool, dye and saplings.
 *
 * <p>"Dead Shrub" rather than "Dead Bush" for meta 0: block 32 is a separate block already called
 * Dead Bush.
 *
 * <p>The returned key always resolves: {@link
 * com.periut.retrotweaks.mixin.client.TallPlantNameShimMixin} answers it when no lang loader has.
 */
@Mixin(BlockItem.class)
public class TallPlantItemNameMixin {

	@Inject(method = "getTranslationKey(Lnet/minecraft/item/ItemStack;)Ljava/lang/String;",
		at = @At("HEAD"), cancellable = true)
	private void retrotweaks$tallPlantVariantName(ItemStack stack, CallbackInfoReturnable<String> cir) {
		if (!Config.WORLD.flora.tallGrassItems || stack == null) return;
		if (stack.itemId != Block.GRASS.id) return;
		int meta = stack.getDamage();
		if (!TallPlantVariants.isVariant(meta)) return;
		cir.setReturnValue(TallPlantVariants.TRANSLATION_KEYS[meta]);
	}
}
