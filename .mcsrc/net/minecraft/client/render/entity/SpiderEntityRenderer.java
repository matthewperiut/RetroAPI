package net.minecraft.client.render.entity;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.model.SpiderEntityModel;
import net.minecraft.entity.mob.SpiderEntity;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public class SpiderEntityRenderer extends LivingEntityRenderer<SpiderEntity> {
	public SpiderEntityRenderer() {
		super(new SpiderEntityModel(), 1.0F);
		this.setDecorationModel(new SpiderEntityModel());
	}

	protected float getDeathYaw(SpiderEntity spiderEntity) {
		return 180.0F;
	}

	protected boolean bindTexture(SpiderEntity spiderEntity, int i, float f) {
		if (i != 0) {
			return false;
		}

		if (i != 0) {
			return false;
		}

		this.bindTexture("/mob/spider_eyes.png");
		float f4 = (1.0F - spiderEntity.getBrightnessAtEyes(1.0F)) * 0.5F;
		GL11.glEnable(3042);
		GL11.glDisable(3008);
		GL11.glBlendFunc(770, 771);
		GL11.glColor4f(1.0F, 1.0F, 1.0F, f4);
		return true;
	}
}
