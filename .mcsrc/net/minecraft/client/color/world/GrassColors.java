package net.minecraft.client.color.world;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class GrassColors {
	private static int[] colorMap = new int[65536];

	public static void setColorMap(int[] colorMap) {
		GrassColors.colorMap = colorMap;
	}

	public static int getColor(double temperature, double humidity) {
		humidity *= temperature;
		int i = (int)((1.0 - temperature) * 255.0);
		int j = (int)((1.0 - humidity) * 255.0);
		return colorMap[j << 8 | i];
	}
}
