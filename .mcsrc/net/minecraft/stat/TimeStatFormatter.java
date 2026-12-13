package net.minecraft.stat;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

final class TimeStatFormatter implements StatFormatter {
	@Environment(EnvType.CLIENT)
	@Override
	public String format(int value) {
		double d = value / 20.0;
		double e = d / 60.0;
		double f = e / 60.0;
		double g = f / 24.0;
		double h = g / 365.0;
		if (h > 0.5) {
			return Stat.getDecimalFormat().format(h) + " y";
		} else if (g > 0.5) {
			return Stat.getDecimalFormat().format(g) + " d";
		} else if (f > 0.5) {
			return Stat.getDecimalFormat().format(f) + " h";
		} else {
			return e > 0.5 ? Stat.getDecimalFormat().format(e) + " m" : d + " s";
		}
	}
}
