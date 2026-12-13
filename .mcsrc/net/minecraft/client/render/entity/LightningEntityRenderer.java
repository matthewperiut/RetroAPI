package net.minecraft.client.render.entity;

import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.Tessellator;
import net.minecraft.entity.LightningEntity;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public class LightningEntityRenderer extends EntityRenderer<LightningEntity> {
	public void render(LightningEntity lightningEntity, double d, double e, double f, float g, float h) {
		Tessellator tessellator = Tessellator.INSTANCE;
		GL11.glDisable(3553);
		GL11.glDisable(2896);
		GL11.glEnable(3042);
		GL11.glBlendFunc(770, 1);
		double[] ds = new double[8];
		double[] es = new double[8];
		double d10 = 0.0;
		double e11 = 0.0;
		Random random12 = new Random(lightningEntity.seed);

		for (int j14 = 7; j14 >= 0; j14--) {
			ds[j14] = d10;
			es[j14] = e11;
			d10 += random12.nextInt(11) - 5;
			e11 += random12.nextInt(11) - 5;
		}

		for (int i13 = 0; i13 < 4; i13++) {
			Random random15 = new Random(lightningEntity.seed);

			for (int k16 = 0; k16 < 3; k16++) {
				int l17 = 7;
				int m18 = 0;
				if (k16 > 0) {
					l17 = 7 - k16;
				}

				if (k16 > 0) {
					m18 = l17 - 2;
				}

				double f19 = ds[l17] - d10;
				double g20 = es[l17] - e11;

				for (int n21 = l17; n21 >= m18; n21--) {
					double h22 = f19;
					double i23 = g20;
					if (k16 == 0) {
						f19 += random15.nextInt(11) - 5;
						g20 += random15.nextInt(11) - 5;
					} else {
						f19 += random15.nextInt(31) - 15;
						g20 += random15.nextInt(31) - 15;
					}

					tessellator.start(5);
					float f24 = 0.5F;
					tessellator.color(0.9F * f24, 0.9F * f24, 1.0F * f24, 0.3F);
					double j25 = 0.1 + i13 * 0.2;
					if (k16 == 0) {
						j25 *= n21 * 0.1 + 1.0;
					}

					double k26 = 0.1 + i13 * 0.2;
					if (k16 == 0) {
						k26 *= (n21 - 1) * 0.1 + 1.0;
					}

					for (int o27 = 0; o27 < 5; o27++) {
						double l28 = d + 0.5 - j25;
						double m29 = f + 0.5 - j25;
						if (o27 == 1 || o27 == 2) {
							l28 += j25 * 2.0;
						}

						if (o27 == 2 || o27 == 3) {
							m29 += j25 * 2.0;
						}

						double n30 = d + 0.5 - k26;
						double o31 = f + 0.5 - k26;
						if (o27 == 1 || o27 == 2) {
							n30 += k26 * 2.0;
						}

						if (o27 == 2 || o27 == 3) {
							o31 += k26 * 2.0;
						}

						tessellator.vertex(n30 + f19, e + n21 * 16, o31 + g20);
						tessellator.vertex(l28 + h22, e + (n21 + 1) * 16, m29 + i23);
					}

					tessellator.draw();
				}
			}
		}

		GL11.glDisable(3042);
		GL11.glEnable(2896);
		GL11.glEnable(3553);
	}
}
