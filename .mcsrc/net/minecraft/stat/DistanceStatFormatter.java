package net.minecraft.stat;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

final class DistanceStatFormatter implements StatFormatter {
	@Environment(EnvType.CLIENT)
	@Override
	public String format(int value) {
		int i = value;
		double d = i / 100.0;
		double e = d / 1000.0;
		if (e > 0.5) {
			return Stat.getDecimalFormat().format(e) + " km";
		} else {
			return d > 0.5 ? Stat.getDecimalFormat().format(d) + " m" : value + " cm";
		}
	}
}
