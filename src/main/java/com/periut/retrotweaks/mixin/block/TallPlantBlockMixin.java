package com.periut.retrotweaks.mixin.block;

import com.periut.retrotweaks.config.Config;
import com.periut.retrotweaks.feature.flora.TallPlantVariants;

import net.minecraft.block.PlantBlock;
import net.minecraft.block.TallPlantBlock;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import java.util.Random;

/**
 * Tall grass and ferns: shears collect the plant itself, and the whole thing can be hidden.
 * From MiscTweaks and BetaTweaks.
 *
 * <p>"Hide long grass" removes the render and the hitbox but leaves the block in the world, so
 * turning it back on restores everything.
 */
@Mixin(TallPlantBlock.class)
public abstract class TallPlantBlockMixin extends PlantBlock {

	protected TallPlantBlockMixin(int id, int textureId) {
		super(id, textureId);
	}

	@Unique
	private boolean retrotweaks$brokenByShears;

	@Override
	public void afterBreak(World world, PlayerEntity player, int x, int y, int z, int meta) {
		retrotweaks$brokenByShears = retrotweaks$shearsCollect(meta) && retrotweaks$usedShears(player);
		if (retrotweaks$brokenByShears) player.inventory.getSelectedItem().damage(1, player);
		super.afterBreak(world, player, x, y, z, meta);
		// Cleared here, not in getDroppedItemId: dropStacks calls that and getDroppedItemMeta once per
		// dropped item, so clearing on the first would make the rest look like a normal break.
		retrotweaks$brokenByShears = false;
	}

	@Inject(method = "getDroppedItemId", at = @At("HEAD"), cancellable = true)
	private void retrotweaks$dropGrassBlock(int blockMeta, Random random, CallbackInfoReturnable<Integer> cir) {
		if (retrotweaks$brokenByShears) {
			cir.setReturnValue(this.id);
			return;
		}
		if (Config.WORLD.flora.hideLongGrass) cir.setReturnValue(-1);
	}

	/**
	 * Keeps the variant on the item when the plant is sheared into itself; vanilla's 0 would turn
	 * every sheared plant into meta 0, the dead shrub.
	 *
	 * <p>Only for the shears drop: a normal break yields seeds, which must keep a damage of 0.
	 */
	@Override
	protected int getDroppedItemMeta(int meta) {
		return retrotweaks$brokenByShears && Config.WORLD.flora.tallGrassItems
			? meta
			: super.getDroppedItemMeta(meta);
	}

	@Environment(EnvType.CLIENT)
	@Override
	public int getRenderType() {
		return Config.WORLD.flora.hideLongGrass ? 0 : super.getRenderType();
	}

	@Override
	public void updateBoundingBox(BlockView blockView, int x, int y, int z) {
		if (!Config.WORLD.flora.hideLongGrass) {
			super.updateBoundingBox(blockView, x, y, z);
			return;
		}
		this.setBoundingBox(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
	}

	/**
	 * Whether shears collect this variant; the fern has its own switch. Both drop block 31 at its own
	 * meta (see {@link TallPlantVariants}) whatever other mods are installed.
	 */
	@Unique
	private static boolean retrotweaks$shearsCollect(int meta) {
		return meta == TallPlantVariants.FERN
			? Config.WORLD.flora.shearsCollectFern
			: Config.WORLD.flora.shearsCollectTallGrass;
	}

	@Unique
	private static boolean retrotweaks$usedShears(PlayerEntity player) {
		if (player == null || player.inventory == null) return false;
		ItemStack held = player.inventory.getSelectedItem();
		return held != null && held.itemId == Item.SHEARS.id;
	}
}
