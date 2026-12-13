package net.minecraft.client.color.world;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class WaterColors {
	private static int[] colorMap = new int[65536];

	public static void setColorMap(int[] colorMap) {
		WaterColors.colorMap = colorMap;
	}
}
