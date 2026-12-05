/* Ported from WhatAreYouScoring by Telvarost; the scoring rules are unchanged. */
package com.periut.retrotweaks.mixin.block;

import com.periut.retrotweaks.config.Config;
import com.periut.retrotweaks.feature.scoring.Score;

import net.minecraft.block.Block;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Block.class)
public class BlockScoringMixin {

    @Shadow @Final public int id;

    @Inject(method = "afterBreak", at = @At("HEAD"), cancellable = true)
    public void retrotweaks$afterBreakBlock(World world, PlayerEntity playerEntity, int x, int y, int z, int meta, CallbackInfo ci) {
        if (null == playerEntity) return;
        Score.Fields retrotweaks$s = Score.of(playerEntity);
        if (Config.SCORING.basic.enabled && Config.SCORING.basic.onBlockRemoved) {
            retrotweaks$s.BLOCKS_REMOVED++;
            retrotweaks$s.CurrentBasicScore = Score.calculateBasicScore(retrotweaks$s);
        }

        if (!Config.SCORING.challenge404.enabled) return;
        if (3 > retrotweaks$s.PUMPKINS_BROKEN && this.id == Block.PUMPKIN.id) {
            retrotweaks$s.PUMPKINS_BROKEN++;
        } else if (20 > retrotweaks$s.SUGAR_CANES_BROKEN && this.id == Block.SUGAR_CANE.id) {
            retrotweaks$s.SUGAR_CANES_BROKEN++;
        } else if (32 > retrotweaks$s.CACTI_BROKEN && this.id == Block.CACTUS.id) {
            retrotweaks$s.CACTI_BROKEN++;
        } else if (Score.Fields.HAS_OBSIDIAN_BEEN_BROKEN != (Score.Fields.HAS_OBSIDIAN_BEEN_BROKEN & retrotweaks$s.OTHER_BITFIELD)
                && this.id == Block.OBSIDIAN.id) {
            retrotweaks$s.OTHER_BITFIELD |= Score.Fields.HAS_OBSIDIAN_BEEN_BROKEN;
        } else {
            return;
        }
        retrotweaks$s.Current404Score = Score.calculate404ChallengeScore(retrotweaks$s, world);
    }

    @Inject(method = "onPlaced(Lnet/minecraft/world/World;IIILnet/minecraft/entity/LivingEntity;)V", at = @At("HEAD"), cancellable = true)
    public void retrotweaks$afterPlaced(World world, int x, int y, int z, LivingEntity placer, CallbackInfo ci) {
        if (!(placer instanceof PlayerEntity player)) return;
        Score.Fields retrotweaks$s = Score.of(player);
        if (Config.SCORING.basic.enabled && Config.SCORING.basic.onBlockPlaced) {
            retrotweaks$s.BLOCKS_PLACED++;
            retrotweaks$s.CurrentBasicScore = Score.calculateBasicScore(retrotweaks$s);
        }

        if (!Config.SCORING.challenge404.enabled) return;
        if (32 > retrotweaks$s.GLASS_PLACED && this.id == Block.GLASS.id) {
            retrotweaks$s.GLASS_PLACED++;
        } else if (20 > retrotweaks$s.BRICKS_PLACED && this.id == Block.BRICKS.id) {
            retrotweaks$s.BRICKS_PLACED++;
        } else if (Score.Fields.HAS_CRASH_SLAB_BEEN_PLACED != (Score.Fields.HAS_CRASH_SLAB_BEEN_PLACED & retrotweaks$s.OTHER_BITFIELD)
                && world.getBlockId(x, y - 1, z) == Block.DOUBLE_SLAB.id) {
            // Any block on a double slab ends the checks here; only a "crash slab" (meta above 3) scores.
            if (3 >= world.getBlockMeta(x, y - 1, z)) return;
            retrotweaks$s.OTHER_BITFIELD |= Score.Fields.HAS_CRASH_SLAB_BEEN_PLACED;
        } else if (Score.Fields.HAS_OVERWORLD_GLOWSTONE_BEEN_PLACED != (Score.Fields.HAS_OVERWORLD_GLOWSTONE_BEEN_PLACED & retrotweaks$s.OTHER_BITFIELD)
                && this.id == Block.GLOWSTONE.id) {
            retrotweaks$s.OTHER_BITFIELD |= Score.Fields.HAS_OVERWORLD_GLOWSTONE_BEEN_PLACED;
        } else {
            return;
        }
        retrotweaks$s.Current404Score = Score.calculate404ChallengeScore(retrotweaks$s, world);
    }
}
