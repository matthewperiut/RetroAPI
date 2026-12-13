package net.minecraft.client.render.texture;

import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.util.math.MathHelper;

@Environment(EnvType.CLIENT)
public class NetherPortalSprite extends DynamicTexture {
	private int ticks = 0;
	private byte[][] frames = new byte[32][1024];

	public NetherPortalSprite() {
		super(Block.NETHER_PORTAL.textureId);
		Random random = new Random(100L);

		for (int i2 = 0; i2 < 32; i2++) {
			for (int j3 = 0; j3 < 16; j3++) {
				for (int k4 = 0; k4 < 16; k4++) {
					float f = 0.0F;

					for (int l6 = 0; l6 < 2; l6++) {
						float g = l6 * 8;
						float h = l6 * 8;
						float i11 = (j3 - g) / 16.0F * 2.0F;
						float j13 = (k4 - h) / 16.0F * 2.0F;
						if (i11 < -1.0F) {
							i11 += 2.0F;
						}

						if (i11 >= 1.0F) {
							i11 -= 2.0F;
						}

						if (j13 < -1.0F) {
							j13 += 2.0F;
						}

						if (j13 >= 1.0F) {
							j13 -= 2.0F;
						}

						float k15 = i11 * i11 + j13 * j13;
						float l16 = (float)Math.atan2(j13, i11) + (i2 / 32.0F * (float) Math.PI * 2.0F - k15 * 10.0F + l6 * 2) * (l6 * 2 - 1);
						l16 = (MathHelper.sin(l16) + 1.0F) / 2.0F;
						l16 /= k15 + 1.0F;
						f += l16 * 0.5F;
					}

					f += random.nextFloat() * 0.1F;
					int var14 = (int)(f * 100.0F + 155.0F);
					int m = (int)(f * f * 200.0F + 55.0F);
					int n = (int)(f * f * f * f * 255.0F);
					int o = (int)(f * 100.0F + 155.0F);
					int p = k4 * 16 + j3;
					this.frames[i2][p * 4 + 0] = (byte)m;
					this.frames[i2][p * 4 + 1] = (byte)n;
					this.frames[i2][p * 4 + 2] = (byte)var14;
					this.frames[i2][p * 4 + 3] = (byte)o;
				}
			}
		}
	}

	@Override
	public void tick() {
		this.ticks++;
		byte[] bs = this.frames[this.ticks & 31];

		for (int i = 0; i < 256; i++) {
			int j = bs[i * 4 + 0] & 255;
			int k = bs[i * 4 + 1] & 255;
			int l = bs[i * 4 + 2] & 255;
			int m = bs[i * 4 + 3] & 255;
			if (this.anaglyph) {
				int n = (j * 30 + k * 59 + l * 11) / 100;
				int o = (j * 30 + k * 70) / 100;
				int p = (j * 30 + l * 70) / 100;
				j = n;
				k = o;
				l = p;
			}

			this.pixels[i * 4 + 0] = (byte)j;
			this.pixels[i * 4 + 1] = (byte)k;
			this.pixels[i * 4 + 2] = (byte)l;
			this.pixels[i * 4 + 3] = (byte)m;
		}
	}
}
