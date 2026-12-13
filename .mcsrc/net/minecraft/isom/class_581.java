package net.minecraft.isom;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

// $VF: synthetic class
@Environment(EnvType.CLIENT)
class class_581 {
	static {
		try {
			f_36743486[OS.LINUX.ordinal()] = 1;
		} catch (NoSuchFieldError var4) {
		}

		try {
			f_36743486[OS.SOLARIS.ordinal()] = 2;
		} catch (NoSuchFieldError var3) {
		}

		try {
			f_36743486[OS.WINDOWS.ordinal()] = 3;
		} catch (NoSuchFieldError var2) {
		}

		try {
			f_36743486[OS.MACOS.ordinal()] = 4;
		} catch (NoSuchFieldError var1) {
		}
	}
}
