package net.minecraft.util.math;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

public class MathHelper {
	private static float[] SINE_TABLE = new float[65536];

	public static final float sin(float value) {
		return SINE_TABLE[(int)(value * 10430.378F) & 65535];
	}

	public static final float cos(float value) {
		return SINE_TABLE[(int)(value * 10430.378F + 16384.0F) & 65535];
	}

	public static final float sqrt(float value) {
		return (float)Math.sqrt(value);
	}

	public static final float sqrt(double value) {
		return (float)Math.sqrt(value);
	}

	public static int floor(float value) {
		int i = (int)value;
		return value < i ? i - 1 : i;
	}

	public static int floor(double value) {
		int i = (int)value;
		return value < i ? i - 1 : i;
	}

	public static float abs(float value) {
		return value >= 0.0F ? value : -value;
	}

	public static double absMax(double a, double b) {
		if (a < 0.0) {
			a = -a;
		}

		if (b < 0.0) {
			b = -b;
		}

		return a > b ? a : b;
	}

	@Environment(EnvType.CLIENT)
	public static int floorDiv(int dividend, int divisor) {
		return dividend < 0 ? -((-dividend - 1) / divisor) - 1 : dividend / divisor;
	}

	@Environment(EnvType.CLIENT)
	public static boolean isNullOrEmpty(String text) {
		return text == null || text.length() == 0;
	}

	static {
		for (int i = 0; i < 65536; i++) {
			SINE_TABLE[i] = (float)Math.sin(i * Math.PI * 2.0 / 65536.0);
		}
	}
}
