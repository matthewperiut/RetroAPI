package net.minecraft.client.render.entity;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.Entity;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public class BoxEntityRenderer extends EntityRenderer<Entity> {
	@Override
	public void render(Entity entity, double x, double y, double z, float yaw, float pitch) {
		GL11.glPushMatrix();
		renderShape(entity.boundingBox, x - entity.lastTickX, y - entity.lastTickY, z - entity.lastTickZ);
		GL11.glPopMatrix();
	}
}
