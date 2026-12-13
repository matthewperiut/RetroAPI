package net.minecraft.stat;

import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.util.Locale;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.stat.achievement.AchievementMap;

public class Stat {
	public final int id;
	public final String stringId;
	public boolean localOnly = false;
	public String uuid;
	private final StatFormatter formatter;
	private static NumberFormat DEFAULT_NUMBER_FORMAT = NumberFormat.getIntegerInstance(Locale.US);
	public static StatFormatter INTEGER_FORMAT = new IntegerStatFormatter();
	private static DecimalFormat DEFAULT_DECIMAL_FORMAT = new DecimalFormat("########0.00");
	public static StatFormatter TIME_PROVIDER = new TimeStatFormatter();
	public static StatFormatter DISTANCE_PROVIDER = new DistanceStatFormatter();

	public Stat(int id, String stringId, StatFormatter statTypeProvider) {
		this.id = id;
		this.stringId = stringId;
		this.formatter = statTypeProvider;
	}

	public Stat(int id, String stringId) {
		this(id, stringId, INTEGER_FORMAT);
	}

	public Stat localOnly() {
		this.localOnly = true;
		return this;
	}

	public Stat addStat() {
		if (Stats.ID_TO_STAT.containsKey(this.id)) {
			throw new RuntimeException("Duplicate stat id: \"" + Stats.ID_TO_STAT.get(this.id).stringId + "\" and \"" + this.stringId + "\" at id " + this.id);
		}

		Stats.ALL_STATS.add(this);
		Stats.ID_TO_STAT.put(this.id, this);
		this.uuid = AchievementMap.getUuid(this.id);
		return this;
	}

	@Environment(EnvType.CLIENT)
	public boolean isAchievement() {
		return false;
	}

	@Environment(EnvType.CLIENT)
	public String format(int value) {
		return this.formatter.format(value);
	}

	@Override
	public String toString() {
		return this.stringId;
	}
}
