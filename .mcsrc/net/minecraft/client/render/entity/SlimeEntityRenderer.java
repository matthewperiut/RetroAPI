package net.minecraft.client.render.entity;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.entity.mob.SlimeEntity;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public class SlimeEntityRenderer extends LivingEntityRenderer<SlimeEntity> {
	private EntityModel innerModel;

	public SlimeEntityRenderer(EntityModel model, EntityModel innerModel, float tickDelta) {
		super(model, tickDelta);
		this.innerModel = innerModel;
	}

	protected boolean bindTexture(SlimeEntity slimeEntity, int i, float f) {
		if (i == 0) {
			this.setDecorationModel(this.innerModel);
			GL11.glEnable(2977);
			GL11.glEnable(3042);
			GL11.glBlendFunc(770, 771);
			return true;
		}

		if (i == 1) {
			GL11.glDisable(3042);
			GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
		}

		return false;
	}

	protected void applyScale(SlimeEntity slimeEntity, float f) {
		int i = slimeEntity.getSize();
		float f4 = (slimeEntity.lastStretch + (slimeEntity.stretch - slimeEntity.lastStretch) * f) / (i * 0.5F + 1.0F);
		float g = 1.0F / (f4 + 1.0F);
		float h = i;
		GL11.glScalef(g * h, 1.0F / g * h, g * h);
	}
}
