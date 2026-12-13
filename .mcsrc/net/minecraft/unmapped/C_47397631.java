package net.minecraft.unmapped;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.OperatingSystem;

// $VF: synthetic class
@Environment(EnvType.CLIENT)
public class C_47397631 {
	static {
		try {
			f_42587729[OperatingSystem.LINUX.ordinal()] = 1;
		} catch (NoSuchFieldError var4) {
		}

		try {
			f_42587729[OperatingSystem.SOLARIS.ordinal()] = 2;
		} catch (NoSuchFieldError var3) {
		}

		try {
			f_42587729[OperatingSystem.WINDOWS.ordinal()] = 3;
		} catch (NoSuchFieldError var2) {
		}

		try {
			f_42587729[OperatingSystem.MACOS.ordinal()] = 4;
		} catch (NoSuchFieldError var1) {
		}
	}
}
