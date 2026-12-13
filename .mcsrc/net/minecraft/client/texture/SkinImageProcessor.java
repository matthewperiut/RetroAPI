package net.minecraft.client.texture;

import java.awt.Graphics;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class SkinImageProcessor implements ImageProcessor {
	private int[] data;
	private int width;
	private int height;

	@Override
	public BufferedImage process(BufferedImage image) {
		if (image == null) {
			return null;
		}

		this.width = 64;
		this.height = 32;
		BufferedImage bufferedImage = new BufferedImage(this.width, this.height, 2);
		Graphics graphics = bufferedImage.getGraphics();
		graphics.drawImage(image, 0, 0, null);
		graphics.dispose();
		this.data = ((DataBufferInt)bufferedImage.getRaster().getDataBuffer()).getData();
		this.setOpaque(0, 0, 32, 16);
		this.setTransparent(32, 0, 64, 32);
		this.setOpaque(0, 16, 64, 32);
		int i = 0;

		for (int j = 32; j < 64; j++) {
			for (int k = 0; k < 16; k++) {
				int m = this.data[j + k * 64];
				if ((m >> 24 & 0xFF) < 128) {
					i = 1;
				}
			}
		}

		if (i == 0) {
			for (int var9 = 32; var9 < 64; var9++) {
				for (int l = 0; l < 16; l++) {
					int n = this.data[var9 + l * 64];
					if ((n >> 24 & 0xFF) < 128) {
						int var8 = true;
					}
				}
			}
		}

		return bufferedImage;
	}

	private void setTransparent(int x1, int y1, int x2, int y2) {
		if (!this.hasTransparency(x1, y1, x2, y2)) {
			for (int i = x1; i < x2; i++) {
				for (int j = y1; j < y2; j++) {
					this.data[i + j * this.width] = this.data[i + j * this.width] & 16777215;
				}
			}
		}
	}

	private void setOpaque(int x1, int y1, int x2, int y2) {
		for (int i = x1; i < x2; i++) {
			for (int j = y1; j < y2; j++) {
				this.data[i + j * this.width] = this.data[i + j * this.width] | 0xFF000000;
			}
		}
	}

	private boolean hasTransparency(int x1, int y1, int x2, int y2) {
		for (int i = x1; i < x2; i++) {
			for (int j = y1; j < y2; j++) {
				int k = this.data[i + j * this.width];
				if ((k >> 24 & 0xFF) < 128) {
					return true;
				}
			}
		}

		return false;
	}
}
