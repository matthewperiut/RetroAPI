package net.minecraft.client.render.texture;

import java.awt.image.BufferedImage;
import java.io.IOException;
import javax.imageio.ImageIO;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.item.Item;

@Environment(EnvType.CLIENT)
public class ClockSprite extends DynamicTexture {
	private Minecraft minecraft;
	private int[] clock = new int[256];
	private int[] dial = new int[256];
	private double angle;
	private double angleDelta;

	public ClockSprite(Minecraft minecraft) {
		super(Item.CLOCK.getTextureId(0));
		this.minecraft = minecraft;
		this.atlas = 1;

		try {
			BufferedImage bufferedImage = ImageIO.read(Minecraft.class.getResource("/gui/items.png"));
			int i = this.sprite % 16 * 16;
			int j = this.sprite / 16 * 16;
			bufferedImage.getRGB(i, j, 16, 16, this.clock, 0, 16);
			bufferedImage = ImageIO.read(Minecraft.class.getResource("/misc/dial.png"));
			bufferedImage.getRGB(0, 0, 16, 16, this.dial, 0, 16);
		} catch (IOException iOException) {
			iOException.printStackTrace();
		}
	}

	@Override
	public void tick() {
		double d = 0.0;
		if (this.minecraft.world != null && this.minecraft.player != null) {
			float f2 = this.minecraft.world.getTime(1.0F);
			d = -f2 * (float) Math.PI * 2.0F;
			if (this.minecraft.world.dimension.isNether) {
				d = Math.random() * (float) Math.PI * 2.0;
			}
		}

		double e = d - this.angle;

		while (e < -Math.PI) {
			e += Math.PI * 2;
		}

		while (e >= Math.PI) {
			e -= Math.PI * 2;
		}

		if (e < -1.0) {
			e = -1.0;
		}

		if (e > 1.0) {
			e = 1.0;
		}

		this.angleDelta += e * 0.1;
		this.angleDelta *= 0.8;
		this.angle = this.angle + this.angleDelta;
		double f4 = Math.sin(this.angle);
		double g = Math.cos(this.angle);

		for (int i6 = 0; i6 < 256; i6++) {
			int j = this.clock[i6] >> 24 & 0xFF;
			int k = this.clock[i6] >> 16 & 0xFF;
			int l = this.clock[i6] >> 8 & 0xFF;
			int m = this.clock[i6] >> 0 & 0xFF;
			if (k == m && l == 0 && m > 0) {
				double h = -(i6 % 16 / 15.0 - 0.5);
				double i14 = i6 / 16 / 15.0 - 0.5;
				int q = k;
				int r = (int)((h * g + i14 * f4 + 0.5) * 16.0);
				int s = (int)((i14 * g - h * f4 + 0.5) * 16.0);
				int t = (r & 15) + (s & 15) * 16;
				j = this.dial[t] >> 24 & 0xFF;
				k = (this.dial[t] >> 16 & 0xFF) * q / 255;
				l = (this.dial[t] >> 8 & 0xFF) * q / 255;
				m = (this.dial[t] >> 0 & 0xFF) * q / 255;
			}

			if (this.anaglyph) {
				int n = (k * 30 + l * 59 + m * 11) / 100;
				int o = (k * 30 + l * 70) / 100;
				int p = (k * 30 + m * 70) / 100;
				k = n;
				l = o;
				m = p;
			}

			this.pixels[i6 * 4 + 0] = (byte)k;
			this.pixels[i6 * 4 + 1] = (byte)l;
			this.pixels[i6 * 4 + 2] = (byte)m;
			this.pixels[i6 * 4 + 3] = (byte)j;
		}
	}
}
