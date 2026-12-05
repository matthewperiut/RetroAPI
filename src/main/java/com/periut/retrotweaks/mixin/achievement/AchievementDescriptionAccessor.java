package com.periut.retrotweaks.mixin.achievement;

import net.minecraft.achievement.Achievement;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Exposes vanilla {@code Achievement}'s private {@code translationKey} field, which
 * {@code getTranslatedDescription()} returns verbatim when no {@code AchievementStatFormatter} is
 * set (true of every achievement {@link
 * com.periut.retrotweaks.feature.scoring.achievement.ScoreAchievements} registers), so writing to
 * it live-updates the shown description with no translation file involved.
 */
@Mixin(Achievement.class)
public interface AchievementDescriptionAccessor {

	@Accessor("translationKey")
	void retrotweaks$setDescription(String description);
}
