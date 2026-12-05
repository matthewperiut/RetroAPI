/* Ported from WhatAreYouScoring by Telvarost; the scoring rules are unchanged. */
package com.periut.retrotweaks.mixin.world;

import com.periut.retrotweaks.config.Config;
import com.periut.retrotweaks.feature.scoring.Score;

import net.minecraft.block.Block;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.explosion.Explosion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.Set;

@Mixin(Explosion.class)
public class ExplosionScoringMixin {

    @Shadow
    private World world;
    @Shadow
    public Set damagedBlocks;

    @Inject(method = "playExplosionSound", at = @At("HEAD"), cancellable = true)
    public void retrotweaks$cancelAllExplosionTileDamage(boolean renderParticles, CallbackInfo ci) {
        // Explosion scoring is a client-side detail of the 404 challenge, so it follows the local
        // player rather than trying to attribute a creeper's blast to somebody.
        Score.Fields retrotweaks$s = Score.ofLocalPlayer();
        if (!Config.SCORING.challenge404.enabled) return;
        if (0xF == retrotweaks$s.EXPLOSION_STATUS_BITFIELD || 0 >= retrotweaks$s.DETECT_CREEPER_EXPLOSION) return;

        retrotweaks$s.DETECT_CREEPER_EXPLOSION--;
        ArrayList tilesToCheck = new ArrayList<BlockPos>();
        tilesToCheck.addAll(this.damagedBlocks);

        for (int tileIndex = tilesToCheck.size() - 1; tileIndex >= 0; --tileIndex) {
            BlockPos tilePos = (BlockPos) tilesToCheck.get(tileIndex);
            int blockId = this.world.getBlockId(tilePos.x, tilePos.y, tilePos.z);

            int bit = Block.IRON_BLOCK.id == blockId ? 0x1
                    : Block.GOLD_BLOCK.id == blockId ? 0x2
                    : Block.LAPIS_BLOCK.id == blockId ? 0x4
                    : Block.DIAMOND_BLOCK.id == blockId ? 0x8
                    : 0;
            if (bit != 0) {
                retrotweaks$s.EXPLOSION_STATUS_BITFIELD |= bit;
                retrotweaks$s.Current404Score = Score.calculate404ChallengeScore(retrotweaks$s, world);
            }
        }
    }
}
