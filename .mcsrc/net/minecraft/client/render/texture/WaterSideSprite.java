package net.minecraft.client.render.texture;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;

@Environment(EnvType.CLIENT)
public class WaterSideSprite extends DynamicTexture {
	protected float[] current = new float[256];
	protected float[] next = new float[256];
	protected float[] heat = new float[256];
	protected float[] heatDelta = new float[256];
	private int ticks = 0;

	public WaterSideSprite() {
		super(Block.FLOWING_WATER.textureId + 1);
		this.replicate = 2;
	}

	@Override
	public void tick() {
		this.ticks++;

		for (int i = 0; i < 16; i++) {
			for (int j = 0; j < 16; j++) {
				float f = 0.0F;

				for (int m = j - 2; m <= j; m++) {
					int n = i & 15;
					int p = m & 15;
					f += this.current[n + p * 16];
				}

				this.next[i + j * 16] = f / 3.2F + this.heat[i + j * 16] * 0.8F;
			}
		}

		for (int var12 = 0; var12 < 16; var12++) {
			for (int k = 0; k < 16; k++) {
				this.heat[var12 + k * 16] = this.heat[var12 + k * 16] + this.heatDelta[var12 + k * 16] * 0.05F;
				if (this.heat[var12 + k * 16] < 0.0F) {
					this.heat[var12 + k * 16] = 0.0F;
				}

				this.heatDelta[var12 + k * 16] = this.heatDelta[var12 + k * 16] - 0.3F;
				if (Math.random() < 0.2) {
					this.heatDelta[var12 + k * 16] = 0.5F;
				}
			}
		}

		float[] fs = this.next;
		this.next = this.current;
		this.current = fs;

		for (int l = 0; l < 256; l++) {
			float g = this.current[l - this.ticks * 16 & 0xFF];
			if (g > 1.0F) {
				g = 1.0F;
			}

			if (g < 0.0F) {
				g = 0.0F;
			}

			float h = g * g;
			int o = (int)(32.0F + h * 32.0F);
			int q = (int)(50.0F + h * 64.0F);
			int r = 255;
			int s = (int)(146.0F + h * 50.0F);
			if (this.anaglyph) {
				int t = (o * 30 + q * 59 + r * 11) / 100;
				int u = (o * 30 + q * 70) / 100;
				int v = (o * 30 + r * 70) / 100;
				o = t;
				q = u;
				r = v;
			}

			this.pixels[l * 4 + 0] = (byte)o;
			this.pixels[l * 4 + 1] = (byte)q;
			this.pixels[l * 4 + 2] = (byte)r;
			this.pixels[l * 4 + 3] = (byte)s;
		}
	}
}
