package net.minecraft.client.render.entity;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.Tessellator;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public class ArrowEntityRenderer extends EntityRenderer<ArrowEntity> {
	public void render(ArrowEntity arrowEntity, double d, double e, double f, float g, float h) {
		if (arrowEntity.prevYaw != 0.0F || arrowEntity.prevPitch != 0.0F) {
			this.bindTexture("/item/arrows.png");
			GL11.glPushMatrix();
			GL11.glTranslatef((float)d, (float)e, (float)f);
			GL11.glRotatef(arrowEntity.prevYaw + (arrowEntity.yaw - arrowEntity.prevYaw) * h - 90.0F, 0.0F, 1.0F, 0.0F);
			GL11.glRotatef(arrowEntity.prevPitch + (arrowEntity.pitch - arrowEntity.prevPitch) * h, 0.0F, 0.0F, 1.0F);
			Tessellator tessellator = Tessellator.INSTANCE;
			int i8 = 0;
			float f9 = 0.0F;
			float g10 = 0.5F;
			float h11 = (0 + i8 * 10) / 32.0F;
			float i12 = (5 + i8 * 10) / 32.0F;
			float j13 = 0.0F;
			float k = 0.15625F;
			float l = (5 + i8 * 10) / 32.0F;
			float m = (10 + i8 * 10) / 32.0F;
			float n = 0.05625F;
			GL11.glEnable(32826);
			float o = arrowEntity.shake - h;
			if (o > 0.0F) {
				float p = -MathHelper.sin(o * 3.0F) * o;
				GL11.glRotatef(p, 0.0F, 0.0F, 1.0F);
			}

			GL11.glRotatef(45.0F, 1.0F, 0.0F, 0.0F);
			GL11.glScalef(n, n, n);
			GL11.glTranslatef(-4.0F, 0.0F, 0.0F);
			GL11.glNormal3f(n, 0.0F, 0.0F);
			tessellator.startQuads();
			tessellator.vertex(-7.0, -2.0, -2.0, j13, l);
			tessellator.vertex(-7.0, -2.0, 2.0, k, l);
			tessellator.vertex(-7.0, 2.0, 2.0, k, m);
			tessellator.vertex(-7.0, 2.0, -2.0, j13, m);
			tessellator.draw();
			GL11.glNormal3f(-n, 0.0F, 0.0F);
			tessellator.startQuads();
			tessellator.vertex(-7.0, 2.0, -2.0, j13, l);
			tessellator.vertex(-7.0, 2.0, 2.0, k, l);
			tessellator.vertex(-7.0, -2.0, 2.0, k, m);
			tessellator.vertex(-7.0, -2.0, -2.0, j13, m);
			tessellator.draw();

			for (int j20 = 0; j20 < 4; j20++) {
				GL11.glRotatef(90.0F, 1.0F, 0.0F, 0.0F);
				GL11.glNormal3f(0.0F, 0.0F, n);
				tessellator.startQuads();
				tessellator.vertex(-8.0, -2.0, 0.0, f9, h11);
				tessellator.vertex(8.0, -2.0, 0.0, g10, h11);
				tessellator.vertex(8.0, 2.0, 0.0, g10, i12);
				tessellator.vertex(-8.0, 2.0, 0.0, f9, i12);
				tessellator.draw();
			}

			GL11.glDisable(32826);
			GL11.glPopMatrix();
		}
	}
}
