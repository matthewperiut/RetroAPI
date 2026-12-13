package net.minecraft.client.render.entity;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.Tessellator;
import net.minecraft.entity.Entity;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public class ProjectileEntityRenderer extends EntityRenderer<Entity> {
	private int itemTextureId;

	public ProjectileEntityRenderer(int itemTextureId) {
		this.itemTextureId = itemTextureId;
	}

	@Override
	public void render(Entity entity, double x, double y, double z, float yaw, float pitch) {
		GL11.glPushMatrix();
		GL11.glTranslatef((float)x, (float)y, (float)z);
		GL11.glEnable(32826);
		GL11.glScalef(0.5F, 0.5F, 0.5F);
		this.bindTexture("/gui/items.png");
		Tessellator tessellator = Tessellator.INSTANCE;
		float f = (this.itemTextureId % 16 * 16 + 0) / 256.0F;
		float g = (this.itemTextureId % 16 * 16 + 16) / 256.0F;
		float h = (this.itemTextureId / 16 * 16 + 0) / 256.0F;
		float i = (this.itemTextureId / 16 * 16 + 16) / 256.0F;
		float j = 1.0F;
		float k = 0.5F;
		float l = 0.25F;
		GL11.glRotatef(180.0F - this.dispatcher.yaw, 0.0F, 1.0F, 0.0F);
		GL11.glRotatef(-this.dispatcher.pitch, 1.0F, 0.0F, 0.0F);
		tessellator.startQuads();
		tessellator.normal(0.0F, 1.0F, 0.0F);
		tessellator.vertex(0.0F - k, 0.0F - l, 0.0, f, i);
		tessellator.vertex(j - k, 0.0F - l, 0.0, g, i);
		tessellator.vertex(j - k, 1.0F - l, 0.0, g, h);
		tessellator.vertex(0.0F - k, 1.0F - l, 0.0, f, h);
		tessellator.draw();
		GL11.glDisable(32826);
		GL11.glPopMatrix();
	}
}
