/* Ported from WhatAreYouScoring by Telvarost; the scoring rules are unchanged. */
package com.periut.retrotweaks.mixin.block;

import com.periut.retrotweaks.config.Config;
import com.periut.retrotweaks.feature.scoring.Score;

import net.minecraft.block.Block;
import net.minecraft.block.WoolBlock;
import net.minecraft.block.material.Material;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;

/**
 * Tracks which wool colours have been placed, for the 404 challenge's 'place 8 types of wool'
 * (+10) and 'place all 16 types' (+15) bonuses. From WhatAreYouScoring.
 *
 * <p>An override, not an inject: {@code WoolBlock} inherits {@code onPlaced} from {@code Block}.
 */
@Mixin(WoolBlock.class)
public abstract class WoolBlockMixin extends Block {

	protected WoolBlockMixin(int id, Material material) {
		super(id, material);
	}

	@Override
	public void onPlaced(World world, int x, int y, int z, LivingEntity arg2) {
		if (!Config.SCORING.challenge404.enabled || !(arg2 instanceof PlayerEntity player)) return;
		Score.Fields retrotweaks$s = Score.of(player);
		if (0xFFFF == retrotweaks$s.WOOL_PLACED_BITFIELD || this.id != Block.WOOL.id) return;
		int valueToCheck = 0x0001 << world.getBlockMeta(x, y, z);
		if (valueToCheck != (valueToCheck & retrotweaks$s.WOOL_PLACED_BITFIELD)) {
			retrotweaks$s.WOOL_TYPES_PLACED++;
			retrotweaks$s.WOOL_PLACED_BITFIELD |= valueToCheck;
			retrotweaks$s.Current404Score = Score.calculate404ChallengeScore(retrotweaks$s, world);
		}
	}
}
