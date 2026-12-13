package net.minecraft.client.render.texture;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;

@Environment(EnvType.CLIENT)
public class FireSprite extends DynamicTexture {
	protected float[] current = new float[320];
	protected float[] next = new float[320];

	public FireSprite(int i) {
		super(Block.FIRE.textureId + i * 16);
	}

	@Override
	public void tick() {
		for (int i = 0; i < 16; i++) {
			for (int j = 0; j < 20; j++) {
				int l = 18;
				float g = this.current[i + (j + 1) % 20 * 16] * l;

				for (int m = i - 1; m <= i + 1; m++) {
					for (int o = j; o <= j + 1; o++) {
						int q = m;
						int s = o;
						if (q >= 0 && s >= 0 && q < 16 && s < 20) {
							g += this.current[q + s * 16];
						}

						l++;
					}
				}

				this.next[i + j * 16] = g / (l * 1.06F);
				if (j >= 19) {
					this.next[i + j * 16] = (float)(Math.random() * Math.random() * Math.random() * 4.0 + Math.random() * 0.1F + 0.2F);
				}
			}
		}

		float[] fs = this.next;
		this.next = this.current;
		this.current = fs;

		for (int k = 0; k < 256; k++) {
			float f = this.current[k] * 1.8F;
			if (f > 1.0F) {
				f = 1.0F;
			}

			if (f < 0.0F) {
				f = 0.0F;
			}

			float h = f;
			int n = (int)(h * 155.0F + 100.0F);
			int p = (int)(h * h * 255.0F);
			int r = (int)(h * h * h * h * h * h * h * h * h * h * 255.0F);
			int t = 255;
			if (h < 0.5F) {
				t = 0;
			}

			h = (h - 0.5F) * 2.0F;
			if (this.anaglyph) {
				int u = (n * 30 + p * 59 + r * 11) / 100;
				int v = (n * 30 + p * 70) / 100;
				int w = (n * 30 + r * 70) / 100;
				n = u;
				p = v;
				r = w;
			}

			this.pixels[k * 4 + 0] = (byte)n;
			this.pixels[k * 4 + 1] = (byte)p;
			this.pixels[k * 4 + 2] = (byte)r;
			this.pixels[k * 4 + 3] = (byte)t;
		}
	}
}
