package net.minecraft.client.render.entity;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.model.GhastEntityModel;
import net.minecraft.entity.mob.GhastEntity;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public class GhastEntityRenderer extends LivingEntityRenderer<GhastEntity> {
	public GhastEntityRenderer() {
		super(new GhastEntityModel(), 0.5F);
	}

	protected void applyScale(GhastEntity ghastEntity, float f) {
		GhastEntity ghastEntity3 = ghastEntity;
		float f4 = (ghastEntity3.lastChargeTime + (ghastEntity3.chargeTime - ghastEntity3.lastChargeTime) * f) / 20.0F;
		if (f4 < 0.0F) {
			f4 = 0.0F;
		}

		f4 = 1.0F / (f4 * f4 * f4 * f4 * f4 * 2.0F + 1.0F);
		float g = (8.0F + f4) / 2.0F;
		float h = (8.0F + 1.0F / f4) / 2.0F;
		GL11.glScalef(h, g, h);
		GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
	}
}
