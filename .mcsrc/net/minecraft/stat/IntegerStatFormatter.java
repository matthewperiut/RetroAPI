package net.minecraft.stat;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

final class IntegerStatFormatter implements StatFormatter {
	@Environment(EnvType.CLIENT)
	@Override
	public String format(int value) {
		return Stat.getNumberFormat().format(value);
	}
}
