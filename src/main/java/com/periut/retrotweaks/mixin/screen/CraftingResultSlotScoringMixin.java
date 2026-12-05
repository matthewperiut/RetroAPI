/*
 * Ported from WhatAreYouScoring by Telvarost; the scoring rules are unchanged.
 * CraftingResultSlot#onTakeItem stands in for StationAPI's ItemUsedInCraftingEvent: every recipe
 * result grab lands here, on both the crafting table and the 2x2 player grid.
 */
package com.periut.retrotweaks.mixin.screen;

import com.periut.retrotweaks.config.Config;
import com.periut.retrotweaks.feature.scoring.Score;

import net.minecraft.block.Block;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.CraftingResultSlot;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fills in the bow/arrow, misc and armour crafting bitfields for the 404 challenge score (up to
 * 138 points). From WhatAreYouScoring's {@code ItemUsedInCraftingListener}.
 */
@Mixin(CraftingResultSlot.class)
public abstract class CraftingResultSlotScoringMixin {

	@Shadow private PlayerEntity player;

	@Inject(method = "onTakeItem", at = @At("HEAD"))
	private void retrotweaks$onTakeItem(ItemStack stack, CallbackInfo ci) {
		if (!Config.SCORING.challenge404.enabled) return;
		if (null == stack) return;

		Score.Fields retrotweaks$s = Score.of(this.player);

		if (0x00C0 != retrotweaks$s.BOW_AND_ARROW_CRAFTING_BITFIELD) {
			if (stack.itemId == Item.ARROW.id) {
				int arrowIncrement = 0x007F & retrotweaks$s.BOW_AND_ARROW_CRAFTING_BITFIELD;
				if (64 > arrowIncrement) {
					arrowIncrement = arrowIncrement + 4;
					retrotweaks$s.BOW_AND_ARROW_CRAFTING_BITFIELD &= 0x0080;
					retrotweaks$s.BOW_AND_ARROW_CRAFTING_BITFIELD |= arrowIncrement;
					retrotweaks$s.Current404Score = Score.calculate404ChallengeScore(retrotweaks$s, this.player.world);
				}
				return;
			} else if (stack.itemId == Item.BOW.id) {
				retrotweaks$s.BOW_AND_ARROW_CRAFTING_BITFIELD |= 0x0080;
				retrotweaks$s.Current404Score = Score.calculate404ChallengeScore(retrotweaks$s, this.player.world);
				return;
			}
		}

		int id = stack.itemId;

		if (0x003F != retrotweaks$s.MISC_CRAFTING_BITFIELD) {
			int bit = retrotweaks$miscBit(id);
			if (bit != 0) {
				retrotweaks$s.MISC_CRAFTING_BITFIELD |= bit;
				retrotweaks$s.Current404Score = Score.calculate404ChallengeScore(retrotweaks$s, this.player.world);
				return;
			}
		}

		if (0xFFFF != retrotweaks$s.ARMOR_CRAFTING_BITFIELD) {
			int bit = retrotweaks$armorBit(id);
			if (bit != 0) {
				retrotweaks$s.ARMOR_CRAFTING_BITFIELD |= bit;
				retrotweaks$s.Current404Score = Score.calculate404ChallengeScore(retrotweaks$s, this.player.world);
			}
		}
	}

	@Unique
	private static int retrotweaks$miscBit(int id) {
		if (id == Block.LAPIS_BLOCK.id) return 0x0001;
		if (id == Block.IRON_BLOCK.id) return 0x0002;
		if (id == Block.GOLD_BLOCK.id) return 0x0004;
		if (id == Block.DIAMOND_BLOCK.id) return 0x0008;
		if (id == Block.JACK_O_LANTERN.id) return 0x0010;
		if (id == Item.BREAD.id) return 0x0020;
		return 0;
	}

	/** One nibble per material (leather, iron, gold, diamond); within it helmet is the high bit. */
	@Unique
	private static int retrotweaks$armorBit(int id) {
		if (id == Item.LEATHER_HELMET.id) return 0x0008;
		if (id == Item.LEATHER_CHESTPLATE.id) return 0x0004;
		if (id == Item.LEATHER_LEGGINGS.id) return 0x0002;
		if (id == Item.LEATHER_BOOTS.id) return 0x0001;
		if (id == Item.IRON_HELMET.id) return 0x0080;
		if (id == Item.IRON_CHESTPLATE.id) return 0x0040;
		if (id == Item.IRON_LEGGINGS.id) return 0x0020;
		if (id == Item.IRON_BOOTS.id) return 0x0010;
		if (id == Item.GOLDEN_HELMET.id) return 0x0800;
		if (id == Item.GOLDEN_CHESTPLATE.id) return 0x0400;
		if (id == Item.GOLDEN_LEGGINGS.id) return 0x0200;
		if (id == Item.GOLDEN_BOOTS.id) return 0x0100;
		if (id == Item.DIAMOND_HELMET.id) return 0x8000;
		if (id == Item.DIAMOND_CHESTPLATE.id) return 0x4000;
		if (id == Item.DIAMOND_LEGGINGS.id) return 0x2000;
		if (id == Item.DIAMOND_BOOTS.id) return 0x1000;
		return 0;
	}
}
