package net.minecraft.stat;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

public interface StatFormatter {
	@Environment(EnvType.CLIENT)
	String format(int value);
}
