package net.minecraft.client.render.entity;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.entity.passive.SquidEntity;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public class SquidEntityRenderer extends LivingEntityRenderer<SquidEntity> {
	public SquidEntityRenderer(EntityModel entityModel, float f) {
		super(entityModel, f);
	}

	public void render(SquidEntity squidEntity, double d, double e, double f, float g, float h) {
		super.render(squidEntity, d, e, f, g, h);
	}

	protected void applyHandSwingRotation(SquidEntity squidEntity, float f, float g, float h) {
		float f5 = squidEntity.lastTiltAngle + (squidEntity.tiltAngle - squidEntity.lastTiltAngle) * h;
		float g6 = squidEntity.lastRollAngle + (squidEntity.rollAngle - squidEntity.lastRollAngle) * h;
		GL11.glTranslatef(0.0F, 0.5F, 0.0F);
		GL11.glRotatef(180.0F - g, 0.0F, 1.0F, 0.0F);
		GL11.glRotatef(f5, 1.0F, 0.0F, 0.0F);
		GL11.glRotatef(g6, 0.0F, 1.0F, 0.0F);
		GL11.glTranslatef(0.0F, -1.2F, 0.0F);
	}

	protected void applyScale(SquidEntity squidEntity, float f) {
	}

	protected float getHeadBob(SquidEntity squidEntity, float f) {
		return squidEntity.lastTentacleAngle + (squidEntity.tentacleAngle - squidEntity.lastTentacleAngle) * f;
	}
}
