package net.minecraft.client.render.entity;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.Tessellator;
import net.minecraft.entity.projectile.FireballEntity;
import net.minecraft.item.Item;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public class FireballEntityRenderer extends EntityRenderer<FireballEntity> {
	public void render(FireballEntity fireballEntity, double d, double e, double f, float g, float h) {
		GL11.glPushMatrix();
		GL11.glTranslatef((float)d, (float)e, (float)f);
		GL11.glEnable(32826);
		float f7 = 2.0F;
		GL11.glScalef(f7 / 1.0F, f7 / 1.0F, f7 / 1.0F);
		int i8 = Item.SNOWBALL.getTextureId(0);
		this.bindTexture("/gui/items.png");
		Tessellator tessellator = Tessellator.INSTANCE;
		float g10 = (i8 % 16 * 16 + 0) / 256.0F;
		float h11 = (i8 % 16 * 16 + 16) / 256.0F;
		float i12 = (i8 / 16 * 16 + 0) / 256.0F;
		float j = (i8 / 16 * 16 + 16) / 256.0F;
		float k = 1.0F;
		float l = 0.5F;
		float m = 0.25F;
		GL11.glRotatef(180.0F - this.dispatcher.yaw, 0.0F, 1.0F, 0.0F);
		GL11.glRotatef(-this.dispatcher.pitch, 1.0F, 0.0F, 0.0F);
		tessellator.startQuads();
		tessellator.normal(0.0F, 1.0F, 0.0F);
		tessellator.vertex(0.0F - l, 0.0F - m, 0.0, g10, j);
		tessellator.vertex(k - l, 0.0F - m, 0.0, h11, j);
		tessellator.vertex(k - l, 1.0F - m, 0.0, h11, i12);
		tessellator.vertex(0.0F - l, 1.0F - m, 0.0, g10, i12);
		tessellator.draw();
		GL11.glDisable(32826);
		GL11.glPopMatrix();
	}
}
