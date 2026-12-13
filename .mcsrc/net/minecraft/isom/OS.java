package net.minecraft.isom;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
enum OS {
	LINUX,
	SOLARIS,
	WINDOWS,
	MACOS,
	UNKNOWN;
}
