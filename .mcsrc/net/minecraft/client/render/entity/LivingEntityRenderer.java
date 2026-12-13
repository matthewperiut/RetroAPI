package net.minecraft.client.render.entity;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public class LivingEntityRenderer<T extends LivingEntity> extends EntityRenderer<T> {
	protected EntityModel model;
	protected EntityModel decorationModel;

	public LivingEntityRenderer(EntityModel entityModel, float shadowRadius) {
		this.model = entityModel;
		this.shadowRadius = shadowRadius;
	}

	public void setDecorationModel(EntityModel model) {
		this.decorationModel = model;
	}

	public void render(T livingEntity, double d, double e, double f, float g, float h) {
		GL11.glPushMatrix();
		GL11.glDisable(2884);
		this.model.handSwingProgress = this.getHandSwingProgress((T)livingEntity, h);
		if (this.decorationModel != null) {
			this.decorationModel.handSwingProgress = this.model.handSwingProgress;
		}

		this.model.riding = livingEntity.hasVehicle();
		if (this.decorationModel != null) {
			this.decorationModel.riding = this.model.riding;
		}

		try {
			float f7 = livingEntity.lastBodyYaw + (livingEntity.bodyYaw - livingEntity.lastBodyYaw) * h;
			float g9 = livingEntity.prevYaw + (livingEntity.yaw - livingEntity.prevYaw) * h;
			float h10 = livingEntity.prevPitch + (livingEntity.pitch - livingEntity.prevPitch) * h;
			this.applyTranslation((T)livingEntity, d, e, f);
			float i11 = this.getHeadBob((T)livingEntity, h);
			this.applyHandSwingRotation((T)livingEntity, i11, f7, h);
			float j12 = 0.0625F;
			GL11.glEnable(32826);
			GL11.glScalef(-1.0F, -1.0F, 1.0F);
			this.applyScale((T)livingEntity, h);
			GL11.glTranslatef(0.0F, -24.0F * j12 - 0.0078125F, 0.0F);
			float k13 = livingEntity.lastWalkAnimationSpeed + (livingEntity.walkAnimationSpeed - livingEntity.lastWalkAnimationSpeed) * h;
			float l14 = livingEntity.walkAnimationProgress - livingEntity.walkAnimationSpeed * (1.0F - h);
			if (k13 > 1.0F) {
				k13 = 1.0F;
			}

			this.bindDownloadedTexture(livingEntity.skinUrl, livingEntity.getTexture());
			GL11.glEnable(3008);
			this.model.animateModel(livingEntity, l14, k13, h);
			this.model.render(l14, k13, i11, g9 - f7, h10, j12);

			for (int i15 = 0; i15 < 4; i15++) {
				if (this.bindTexture((T)livingEntity, i15, h)) {
					this.decorationModel.render(l14, k13, i11, g9 - f7, h10, j12);
					GL11.glDisable(3042);
					GL11.glEnable(3008);
				}
			}

			this.renderMore((T)livingEntity, h);
			float m = livingEntity.getBrightnessAtEyes(h);
			int j17 = this.getOverlayColor((T)livingEntity, m, h);
			if ((j17 >> 24 & 0xFF) > 0 || livingEntity.hurtTime > 0 || livingEntity.deathTime > 0) {
				GL11.glDisable(3553);
				GL11.glDisable(3008);
				GL11.glEnable(3042);
				GL11.glBlendFunc(770, 771);
				GL11.glDepthFunc(514);
				if (livingEntity.hurtTime > 0 || livingEntity.deathTime > 0) {
					GL11.glColor4f(m, 0.0F, 0.0F, 0.4F);
					this.model.render(l14, k13, i11, g9 - f7, h10, j12);

					for (int k18 = 0; k18 < 4; k18++) {
						if (this.bindDecorationTexture((T)livingEntity, k18, h)) {
							GL11.glColor4f(m, 0.0F, 0.0F, 0.4F);
							this.decorationModel.render(l14, k13, i11, g9 - f7, h10, j12);
						}
					}
				}

				if ((j17 >> 24 & 0xFF) > 0) {
					float n = (j17 >> 16 & 0xFF) / 255.0F;
					float o = (j17 >> 8 & 0xFF) / 255.0F;
					float p = (j17 & 0xFF) / 255.0F;
					float q = (j17 >> 24 & 0xFF) / 255.0F;
					GL11.glColor4f(n, o, p, q);
					this.model.render(l14, k13, i11, g9 - f7, h10, j12);

					for (int l23 = 0; l23 < 4; l23++) {
						if (this.bindDecorationTexture((T)livingEntity, l23, h)) {
							GL11.glColor4f(n, o, p, q);
							this.decorationModel.render(l14, k13, i11, g9 - f7, h10, j12);
						}
					}
				}

				GL11.glDepthFunc(515);
				GL11.glDisable(3042);
				GL11.glEnable(3008);
				GL11.glEnable(3553);
			}

			GL11.glDisable(32826);
		} catch (Exception exception) {
			exception.printStackTrace();
		}

		GL11.glEnable(2884);
		GL11.glPopMatrix();
		this.renderNameTag((T)livingEntity, d, e, f);
	}

	protected void applyTranslation(T entity, double headBob, double bodyYaw, double tickDelta) {
		GL11.glTranslatef((float)headBob, (float)bodyYaw, (float)tickDelta);
	}

	protected void applyHandSwingRotation(T entity, float dx, float dy, float dz) {
		GL11.glRotatef(180.0F - dy, 0.0F, 1.0F, 0.0F);
		if (entity.deathTime > 0) {
			float f = (entity.deathTime + dz - 1.0F) / 20.0F * 1.6F;
			f = MathHelper.sqrt(f);
			if (f > 1.0F) {
				f = 1.0F;
			}

			GL11.glRotatef(f * this.getDeathYaw((T)entity), 0.0F, 0.0F, 1.0F);
		}
	}

	protected float getHandSwingProgress(T entity, float tickDelta) {
		return entity.getHandSwingProgress(tickDelta);
	}

	protected float getHeadBob(T entity, float tickDelta) {
		return entity.age + tickDelta;
	}

	protected void renderMore(T entity, float tickDelta) {
	}

	protected boolean bindDecorationTexture(T entity, int i, float f) {
		return this.bindTexture((T)entity, i, f);
	}

	protected boolean bindTexture(T mob, int layer, float tickDelta) {
		return false;
	}

	protected float getDeathYaw(T entity) {
		return 90.0F;
	}

	protected int getOverlayColor(T entity, float brightness, float timeDelta) {
		return 0;
	}

	protected void applyScale(T entity, float scale) {
	}

	protected void renderNameTag(T entity, double dx, double dy, double dz) {
		if (Minecraft.isDebugProfilerEnabled()) {
			this.renderNameTag((T)entity, Integer.toString(entity.id), dx, dy, dz, 64);
		}
	}

	protected void renderNameTag(T entity, String name, double dx, double dy, double dz, int range) {
		float f = entity.getDistance(this.dispatcher.cameraEntity);
		if (!(f > range)) {
			TextRenderer textRenderer = this.getTextRenderer();
			float g = 1.6F;
			float h = 0.016666668F * g;
			GL11.glPushMatrix();
			GL11.glTranslatef((float)dx + 0.0F, (float)dy + 2.3F, (float)dz);
			GL11.glNormal3f(0.0F, 1.0F, 0.0F);
			GL11.glRotatef(-this.dispatcher.yaw, 0.0F, 1.0F, 0.0F);
			GL11.glRotatef(this.dispatcher.pitch, 1.0F, 0.0F, 0.0F);
			GL11.glScalef(-h, -h, h);
			GL11.glDisable(2896);
			GL11.glDepthMask(false);
			GL11.glDisable(2929);
			GL11.glEnable(3042);
			GL11.glBlendFunc(770, 771);
			Tessellator tessellator = Tessellator.INSTANCE;
			int i = 0;
			if (name.equals("deadmau5")) {
				i = -10;
			}

			GL11.glDisable(3553);
			tessellator.startQuads();
			int j = textRenderer.getWidth(name) / 2;
			tessellator.color(0.0F, 0.0F, 0.0F, 0.25F);
			tessellator.vertex(-j - 1, -1 + i, 0.0);
			tessellator.vertex(-j - 1, 8 + i, 0.0);
			tessellator.vertex(j + 1, 8 + i, 0.0);
			tessellator.vertex(j + 1, -1 + i, 0.0);
			tessellator.draw();
			GL11.glEnable(3553);
			textRenderer.draw(name, -textRenderer.getWidth(name) / 2, i, 553648127);
			GL11.glEnable(2929);
			GL11.glDepthMask(true);
			textRenderer.draw(name, -textRenderer.getWidth(name) / 2, i, -1);
			GL11.glEnable(2896);
			GL11.glDisable(3042);
			GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
			GL11.glPopMatrix();
		}
	}
}
