package net.minecraft.client.util;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.option.GameOptions;

@Environment(EnvType.CLIENT)
public class ScreenScaler {
	private int scaledWidth;
	private int scaledHeight;
	public double rawScaledWidth;
	public double rawScaledHeight;
	public int scaleFactor;

	public ScreenScaler(GameOptions options, int framebufferWidth, int framebufferHeight) {
		this.scaledWidth = framebufferWidth;
		this.scaledHeight = framebufferHeight;
		this.scaleFactor = 1;
		int i = options.guiScale;
		if (i == 0) {
			i = 1000;
		}

		while (this.scaleFactor < i && this.scaledWidth / (this.scaleFactor + 1) >= 320 && this.scaledHeight / (this.scaleFactor + 1) >= 240) {
			this.scaleFactor++;
		}

		this.rawScaledWidth = (double)this.scaledWidth / this.scaleFactor;
		this.rawScaledHeight = (double)this.scaledHeight / this.scaleFactor;
		this.scaledWidth = (int)Math.ceil(this.rawScaledWidth);
		this.scaledHeight = (int)Math.ceil(this.rawScaledHeight);
	}

	public int getScaledWidth() {
		return this.scaledWidth;
	}

	public int getScaledHeight() {
		return this.scaledHeight;
	}
}
