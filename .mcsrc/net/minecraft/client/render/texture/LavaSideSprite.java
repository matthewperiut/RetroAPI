package net.minecraft.client.render.texture;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.util.math.MathHelper;

@Environment(EnvType.CLIENT)
public class LavaSideSprite extends DynamicTexture {
	protected float[] current = new float[256];
	protected float[] next = new float[256];
	protected float[] heat = new float[256];
	protected float[] heatDelta = new float[256];
	int ticks = 0;

	public LavaSideSprite() {
		super(Block.FLOWING_LAVA.textureId + 1);
		this.replicate = 2;
	}

	@Override
	public void tick() {
		this.ticks++;

		for (int i = 0; i < 16; i++) {
			for (int j = 0; j < 16; j++) {
				float f = 0.0F;
				int l = (int)(MathHelper.sin(j * (float) Math.PI * 2.0F / 16.0F) * 1.2F);
				int m = (int)(MathHelper.sin(i * (float) Math.PI * 2.0F / 16.0F) * 1.2F);

				for (int o = i - 1; o <= i + 1; o++) {
					for (int q = j - 1; q <= j + 1; q++) {
						int s = o + l & 15;
						int u = q + m & 15;
						f += this.current[s + u * 16];
					}
				}

				this.next[i + j * 16] = f / 10.0F
					+ (
							this.heat[(i + 0 & 15) + (j + 0 & 15) * 16]
								+ this.heat[(i + 1 & 15) + (j + 0 & 15) * 16]
								+ this.heat[(i + 1 & 15) + (j + 1 & 15) * 16]
								+ this.heat[(i + 0 & 15) + (j + 1 & 15) * 16]
						)
						/ 4.0F
						* 0.8F;
				this.heat[i + j * 16] = this.heat[i + j * 16] + this.heatDelta[i + j * 16] * 0.01F;
				if (this.heat[i + j * 16] < 0.0F) {
					this.heat[i + j * 16] = 0.0F;
				}

				this.heatDelta[i + j * 16] = this.heatDelta[i + j * 16] - 0.06F;
				if (Math.random() < 0.005) {
					this.heatDelta[i + j * 16] = 1.5F;
				}
			}
		}

		float[] fs = this.next;
		this.next = this.current;
		this.current = fs;

		for (int k = 0; k < 256; k++) {
			float g = this.current[k - this.ticks / 3 * 16 & 0xFF] * 2.0F;
			if (g > 1.0F) {
				g = 1.0F;
			}

			if (g < 0.0F) {
				g = 0.0F;
			}

			float h = g;
			int n = (int)(h * 100.0F + 155.0F);
			int p = (int)(h * h * 255.0F);
			int r = (int)(h * h * h * h * 128.0F);
			if (this.anaglyph) {
				int t = (n * 30 + p * 59 + r * 11) / 100;
				int v = (n * 30 + p * 70) / 100;
				int w = (n * 30 + r * 70) / 100;
				n = t;
				p = v;
				r = w;
			}

			this.pixels[k * 4 + 0] = (byte)n;
			this.pixels[k * 4 + 1] = (byte)p;
			this.pixels[k * 4 + 2] = (byte)r;
			this.pixels[k * 4 + 3] = -1;
		}
	}
}
