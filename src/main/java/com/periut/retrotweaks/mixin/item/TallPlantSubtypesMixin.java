package com.periut.retrotweaks.mixin.item;

import com.periut.retrotweaks.config.Config;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

import net.minecraft.block.Block;
import net.minecraft.item.Item;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Makes the three metas of the tall-plant block (dead shrub, short grass, fern) real subtypes of one
 * item, like wool, dye and saplings. Fills three vanilla gaps:
 *
 * <ul>
 *   <li>{@code hasSubtypes} is false, so the variants merge into one stack and lose their meta.
 *   <li>{@code Item.getTextureId(int)} ignores meta, so every variant draws the same sprite.
 *   <li>{@code Item.getPlacementMetadata(int)} returns 0, so placing any variant builds a dead shrub.
 * </ul>
 *
 * <p>Deliberately NOT new registered items: subtypes need no registry entry, so this behaves the same
 * on a bare install, under RetroAPI and under StationAPI. The {@code minecraft:short_grass}/{@code
 * fern}/{@code dead_shrub} identifiers registered when an API is present are aliases onto these
 * subtypes - see {@link com.periut.retrotweaks.feature.flora.TallPlantVariants}.
 *
 * <p>Targets {@code Item} because all three methods are declared there; gated on the block's own id.
 */
@Mixin(Item.class)
public class TallPlantSubtypesMixin {

	@Unique
	private boolean retrotweaks$isTallPlantItem() {
		return Config.WORLD.flora.tallGrassItems && ((Item) (Object) this).id == Block.GRASS.id;
	}

	@Inject(method = "hasSubtypes", at = @At("HEAD"), cancellable = true)
	private void retrotweaks$tallPlantHasSubtypes(CallbackInfoReturnable<Boolean> cir) {
		if (retrotweaks$isTallPlantItem()) cir.setReturnValue(true);
	}

	// Item.getTextureId is client-only: without @Environment here the injector would survive on a
	// dedicated server with no target, which is a hard crash during mixin apply.
	@Environment(EnvType.CLIENT)
	@Inject(method = "getTextureId(I)I", at = @At("HEAD"), cancellable = true)
	private void retrotweaks$tallPlantTexture(int meta, CallbackInfoReturnable<Integer> cir) {
		if (!retrotweaks$isTallPlantItem()) return;
		// The block already maps meta to the right sprite; TallPlantBlock.getTexture ignores the side.
		cir.setReturnValue(Block.GRASS.getTexture(0, meta));
	}

	@Inject(method = "getPlacementMetadata", at = @At("HEAD"), cancellable = true)
	private void retrotweaks$tallPlantPlacementMeta(int meta, CallbackInfoReturnable<Integer> cir) {
		if (!retrotweaks$isTallPlantItem()) return;
		// Clamped: a hand-made stack with a stray meta must not write a state the block has no texture for.
		cir.setReturnValue(meta >= 0 && meta <= 2 ? meta : 0);
	}
}
