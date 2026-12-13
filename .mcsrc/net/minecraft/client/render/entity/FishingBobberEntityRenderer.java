package net.minecraft.client.render.entity;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.Tessellator;
import net.minecraft.entity.projectile.FishingBobberEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public class FishingBobberEntityRenderer extends EntityRenderer<FishingBobberEntity> {
	public void render(FishingBobberEntity fishingBobberEntity, double d, double e, double f, float g, float h) {
		GL11.glPushMatrix();
		GL11.glTranslatef((float)d, (float)e, (float)f);
		GL11.glEnable(32826);
		GL11.glScalef(0.5F, 0.5F, 0.5F);
		int i7 = 1;
		int j8 = 2;
		this.bindTexture("/particles.png");
		Tessellator tessellator = Tessellator.INSTANCE;
		float f10 = (i7 * 8 + 0) / 128.0F;
		float g11 = (i7 * 8 + 8) / 128.0F;
		float h12 = (j8 * 8 + 0) / 128.0F;
		float i13 = (j8 * 8 + 8) / 128.0F;
		float j14 = 1.0F;
		float k15 = 0.5F;
		float l16 = 0.5F;
		GL11.glRotatef(180.0F - this.dispatcher.yaw, 0.0F, 1.0F, 0.0F);
		GL11.glRotatef(-this.dispatcher.pitch, 1.0F, 0.0F, 0.0F);
		tessellator.startQuads();
		tessellator.normal(0.0F, 1.0F, 0.0F);
		tessellator.vertex(0.0F - k15, 0.0F - l16, 0.0, f10, i13);
		tessellator.vertex(j14 - k15, 0.0F - l16, 0.0, g11, i13);
		tessellator.vertex(j14 - k15, 1.0F - l16, 0.0, g11, h12);
		tessellator.vertex(0.0F - k15, 1.0F - l16, 0.0, f10, h12);
		tessellator.draw();
		GL11.glDisable(32826);
		GL11.glPopMatrix();
		if (fishingBobberEntity.owner != null) {
			float m17 = (fishingBobberEntity.owner.prevYaw + (fishingBobberEntity.owner.yaw - fishingBobberEntity.owner.prevYaw) * h) * (float) Math.PI / 180.0F;
			double d18 = MathHelper.sin(m17);
			double e19 = MathHelper.cos(m17);
			float n20 = fishingBobberEntity.owner.getHandSwingProgress(h);
			float o = MathHelper.sin(MathHelper.sqrt(n20) * (float) Math.PI);
			Vec3d vec3d = Vec3d.createCached(-0.5, 0.03, 0.8);
			vec3d.rotateX(
				-(fishingBobberEntity.owner.prevPitch + (fishingBobberEntity.owner.pitch - fishingBobberEntity.owner.prevPitch) * h) * (float) Math.PI / 180.0F
			);
			vec3d.rotateY(-(fishingBobberEntity.owner.prevYaw + (fishingBobberEntity.owner.yaw - fishingBobberEntity.owner.prevYaw) * h) * (float) Math.PI / 180.0F);
			vec3d.rotateY(o * 0.5F);
			vec3d.rotateX(-o * 0.7F);
			double f23 = fishingBobberEntity.owner.prevX + (fishingBobberEntity.owner.x - fishingBobberEntity.owner.prevX) * h + vec3d.x;
			double g24 = fishingBobberEntity.owner.prevY + (fishingBobberEntity.owner.y - fishingBobberEntity.owner.prevY) * h + vec3d.y;
			double h25 = fishingBobberEntity.owner.prevZ + (fishingBobberEntity.owner.z - fishingBobberEntity.owner.prevZ) * h + vec3d.z;
			if (this.dispatcher.options.thirdPerson) {
				m17 = (fishingBobberEntity.owner.lastBodyYaw + (fishingBobberEntity.owner.bodyYaw - fishingBobberEntity.owner.lastBodyYaw) * h) * (float) Math.PI / 180.0F;
				d18 = MathHelper.sin(m17);
				e19 = MathHelper.cos(m17);
				f23 = fishingBobberEntity.owner.prevX + (fishingBobberEntity.owner.x - fishingBobberEntity.owner.prevX) * h - e19 * 0.35 - d18 * 0.85;
				g24 = fishingBobberEntity.owner.prevY + (fishingBobberEntity.owner.y - fishingBobberEntity.owner.prevY) * h - 0.45;
				h25 = fishingBobberEntity.owner.prevZ + (fishingBobberEntity.owner.z - fishingBobberEntity.owner.prevZ) * h - d18 * 0.35 + e19 * 0.85;
			}

			double i26 = fishingBobberEntity.prevX + (fishingBobberEntity.x - fishingBobberEntity.prevX) * h;
			double j27 = fishingBobberEntity.prevY + (fishingBobberEntity.y - fishingBobberEntity.prevY) * h + 0.25;
			double k28 = fishingBobberEntity.prevZ + (fishingBobberEntity.z - fishingBobberEntity.prevZ) * h;
			double l29 = (float)(f23 - i26);
			double m30 = (float)(g24 - j27);
			double n31 = (float)(h25 - k28);
			GL11.glDisable(3553);
			GL11.glDisable(2896);
			tessellator.start(3);
			tessellator.color(0);
			int k32 = 16;

			for (int l33 = 0; l33 <= k32; l33++) {
				float p = (float)l33 / k32;
				tessellator.vertex(d + l29 * p, e + m30 * (p * p + p) * 0.5 + 0.25, f + n31 * p);
			}

			tessellator.draw();
			GL11.glEnable(2896);
			GL11.glEnable(3553);
		}
	}
}
