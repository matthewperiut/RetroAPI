package net.minecraft.stat;

public class SimpleStat extends Stat {
	public SimpleStat(int i, String string, StatFormatter statFormatter) {
		super(i, string, statFormatter);
	}

	public SimpleStat(int i, String string) {
		super(i, string);
	}

	@Override
	public Stat addStat() {
		super.addStat();
		Stats.GENERAL_STATS.add(this);
		return this;
	}
}
