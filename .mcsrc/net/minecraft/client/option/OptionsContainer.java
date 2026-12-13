package net.minecraft.client.option;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

// $VF: synthetic class
@Environment(EnvType.CLIENT)
class OptionsContainer {
	static {
		try {
			options[Option.INVERT_MOUSE.ordinal()] = 1;
		} catch (NoSuchFieldError var5) {
		}

		try {
			options[Option.VIEW_BOBBING.ordinal()] = 2;
		} catch (NoSuchFieldError var4) {
		}

		try {
			options[Option.ANAGLYPH.ordinal()] = 3;
		} catch (NoSuchFieldError var3) {
		}

		try {
			options[Option.ADVANCED_OPENGL.ordinal()] = 4;
		} catch (NoSuchFieldError var2) {
		}

		try {
			options[Option.AMBIENT_OCCLUSION.ordinal()] = 5;
		} catch (NoSuchFieldError var1) {
		}
	}
}
