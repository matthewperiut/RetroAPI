package com.periut.retrotweaks.mixin.entity;

import com.periut.retrotweaks.feature.scoring.Score;
import com.periut.retrotweaks.feature.scoring.ScoreHolder;

import net.minecraft.entity.player.PlayerEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * Gives every player their own score counters.
 *
 * <p>Per-player on purpose: statics would make every player on a server share one set of counters.
 */
@Mixin(PlayerEntity.class)
public class PlayerScoreHolderMixin implements ScoreHolder {

	@Unique
	private final Score.Fields retrotweaks$score = new Score.Fields();

	@Override
	public Score.Fields retrotweaks$score() {
		return retrotweaks$score;
	}
}
