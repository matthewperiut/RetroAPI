package net.minecraft.client.render.entity;

import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.Tessellator;
import net.minecraft.entity.decoration.painting.PaintingEntity;
import net.minecraft.entity.decoration.painting.PaintingVariants;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public class PaintingEntityRenderer extends EntityRenderer<PaintingEntity> {
	private Random random = new Random();

	public void render(PaintingEntity paintingEntity, double d, double e, double f, float g, float h) {
		this.random.setSeed(187L);
		GL11.glPushMatrix();
		GL11.glTranslatef((float)d, (float)e, (float)f);
		GL11.glRotatef(g, 0.0F, 1.0F, 0.0F);
		GL11.glEnable(32826);
		this.bindTexture("/art/kz.png");
		PaintingVariants paintingVariants = paintingEntity.variant;
		float f8 = 0.0625F;
		GL11.glScalef(f8, f8, f8);
		this.renderPainting(paintingEntity, paintingVariants.width, paintingVariants.height, paintingVariants.textureOffsetX, paintingVariants.textureOffsetY);
		GL11.glDisable(32826);
		GL11.glPopMatrix();
	}

	private void renderPainting(PaintingEntity painting, int width, int height, int u, int v) {
		float f = -width / 2.0F;
		float g = -height / 2.0F;
		float h = -0.5F;
		float i9 = 0.5F;

		for (int i10 = 0; i10 < width / 16; i10++) {
			for (int j11 = 0; j11 < height / 16; j11++) {
				float j12 = f + (i10 + 1) * 16;
				float k = f + i10 * 16;
				float l = g + (j11 + 1) * 16;
				float m = g + j11 * 16;
				this.applyBrightness(painting, (j12 + k) / 2.0F, (l + m) / 2.0F);
				float n = (u + width - i10 * 16) / 256.0F;
				float o = (u + width - (i10 + 1) * 16) / 256.0F;
				float p = (v + height - j11 * 16) / 256.0F;
				float q = (v + height - (j11 + 1) * 16) / 256.0F;
				float r = 0.75F;
				float s = 0.8125F;
				float t = 0.0F;
				float u23 = 0.0625F;
				float v24 = 0.75F;
				float w = 0.8125F;
				float x = 0.001953125F;
				float y = 0.001953125F;
				float z = 0.7519531F;
				float a = 0.7519531F;
				float b = 0.0F;
				float c = 0.0625F;
				Tessellator tessellator = Tessellator.INSTANCE;
				tessellator.startQuads();
				tessellator.normal(0.0F, 0.0F, -1.0F);
				tessellator.vertex(j12, m, h, o, p);
				tessellator.vertex(k, m, h, n, p);
				tessellator.vertex(k, l, h, n, q);
				tessellator.vertex(j12, l, h, o, q);
				tessellator.normal(0.0F, 0.0F, 1.0F);
				tessellator.vertex(j12, l, i9, r, t);
				tessellator.vertex(k, l, i9, s, t);
				tessellator.vertex(k, m, i9, s, u23);
				tessellator.vertex(j12, m, i9, r, u23);
				tessellator.normal(0.0F, -1.0F, 0.0F);
				tessellator.vertex(j12, l, h, v24, x);
				tessellator.vertex(k, l, h, w, x);
				tessellator.vertex(k, l, i9, w, y);
				tessellator.vertex(j12, l, i9, v24, y);
				tessellator.normal(0.0F, 1.0F, 0.0F);
				tessellator.vertex(j12, m, i9, v24, x);
				tessellator.vertex(k, m, i9, w, x);
				tessellator.vertex(k, m, h, w, y);
				tessellator.vertex(j12, m, h, v24, y);
				tessellator.normal(-1.0F, 0.0F, 0.0F);
				tessellator.vertex(j12, l, i9, a, b);
				tessellator.vertex(j12, m, i9, a, c);
				tessellator.vertex(j12, m, h, z, c);
				tessellator.vertex(j12, l, h, z, b);
				tessellator.normal(1.0F, 0.0F, 0.0F);
				tessellator.vertex(k, l, h, a, b);
				tessellator.vertex(k, m, h, a, c);
				tessellator.vertex(k, m, i9, z, c);
				tessellator.vertex(k, l, i9, z, b);
				tessellator.draw();
			}
		}
	}

	private void applyBrightness(PaintingEntity painting, float u, float v) {
		int i = MathHelper.floor(painting.x);
		int j = MathHelper.floor(painting.y + v / 16.0F);
		int k = MathHelper.floor(painting.z);
		if (painting.facing == 0) {
			i = MathHelper.floor(painting.x + u / 16.0F);
		}

		if (painting.facing == 1) {
			k = MathHelper.floor(painting.z - u / 16.0F);
		}

		if (painting.facing == 2) {
			i = MathHelper.floor(painting.x - u / 16.0F);
		}

		if (painting.facing == 3) {
			k = MathHelper.floor(painting.z + u / 16.0F);
		}

		float f = this.dispatcher.world.getLuminance(i, j, k);
		GL11.glColor3f(f, f, f);
	}
}
