package net.minecraft.client.render.entity;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.model.BoatEntityModel;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.entity.vehicle.BoatEntity;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public class BoatEntityRenderer extends EntityRenderer<BoatEntity> {
	protected EntityModel model;

	public BoatEntityRenderer() {
		this.shadowRadius = 0.5F;
		this.model = new BoatEntityModel();
	}

	public void render(BoatEntity boatEntity, double d, double e, double f, float g, float h) {
		GL11.glPushMatrix();
		GL11.glTranslatef((float)d, (float)e, (float)f);
		GL11.glRotatef(180.0F - g, 0.0F, 1.0F, 0.0F);
		float f7 = boatEntity.damageWobbleTicks - h;
		float g8 = boatEntity.damageWobbleStrength - h;
		if (g8 < 0.0F) {
			g8 = 0.0F;
		}

		if (f7 > 0.0F) {
			GL11.glRotatef(MathHelper.sin(f7) * f7 * g8 / 10.0F * boatEntity.damageWobbleSide, 1.0F, 0.0F, 0.0F);
		}

		this.bindTexture("/terrain.png");
		float h9 = 0.75F;
		GL11.glScalef(h9, h9, h9);
		GL11.glScalef(1.0F / h9, 1.0F / h9, 1.0F / h9);
		this.bindTexture("/item/boat.png");
		GL11.glScalef(-1.0F, -1.0F, 1.0F);
		this.model.render(0.0F, 0.0F, -0.1F, 0.0F, 0.0F, 0.0625F);
		GL11.glPopMatrix();
	}
}
