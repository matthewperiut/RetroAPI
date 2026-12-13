package net.minecraft.achievement;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.client.resource.language.I18n;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.stat.Stat;
import net.minecraft.stat.achievement.AchievementStatFormatter;

public class Achievement extends Stat {
	public final int column;
	public final int row;
	public final Achievement parent;
	private String translationKey;
	@Environment(EnvType.CLIENT)
	private AchievementStatFormatter translationHelper;
	public final ItemStack icon;
	private boolean isChallenge;

	public Achievement(int id, String key, int column, int row, Item displayItem, Achievement parent) {
		this(id, key, column, row, new ItemStack(displayItem), parent);
	}

	public Achievement(int id, String key, int column, int row, Block displayBlock, Achievement parent) {
		this(id, key, column, row, new ItemStack(displayBlock), parent);
	}

	public Achievement(int id, String key, int column, int row, ItemStack icon, Achievement parent) {
		super(5242880 + id, I18n.getTranslation("achievement." + key));
		this.icon = icon;
		this.translationKey = I18n.getTranslation("achievement." + key + ".desc");
		this.column = column;
		this.row = row;
		if (column < Achievements.minColumn) {
			Achievements.minColumn = column;
		}

		if (row < Achievements.minRow) {
			Achievements.minRow = row;
		}

		if (column > Achievements.maxColumn) {
			Achievements.maxColumn = column;
		}

		if (row > Achievements.maxRow) {
			Achievements.maxRow = row;
		}

		this.parent = parent;
	}

	public Achievement localOnly() {
		this.localOnly = true;
		return this;
	}

	public Achievement challenge() {
		this.isChallenge = true;
		return this;
	}

	public Achievement addStat() {
		super.addStat();
		Achievements.ACHIEVEMENTS.add(this);
		return this;
	}

	@Environment(EnvType.CLIENT)
	@Override
	public boolean isAchievement() {
		return true;
	}

	@Environment(EnvType.CLIENT)
	public String getTranslatedDescription() {
		return this.translationHelper != null ? this.translationHelper.format(this.translationKey) : this.translationKey;
	}

	@Environment(EnvType.CLIENT)
	public Achievement setTranslationHelper(AchievementStatFormatter translationHelper) {
		this.translationHelper = translationHelper;
		return this;
	}

	@Environment(EnvType.CLIENT)
	public boolean isChallenge() {
		return this.isChallenge;
	}
}
