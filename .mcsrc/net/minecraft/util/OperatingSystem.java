package net.minecraft.util;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public enum OperatingSystem {
	LINUX,
	SOLARIS,
	WINDOWS,
	MACOS,
	UNKNOWN;
}
