package net.minecraft.client.render.entity;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.client.render.block.BlockRenderManager;
import net.minecraft.entity.TntEntity;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public class TntEntityRenderer extends EntityRenderer<TntEntity> {
	private BlockRenderManager blockRenderManager = new BlockRenderManager();

	public TntEntityRenderer() {
		this.shadowRadius = 0.5F;
	}

	public void render(TntEntity tntEntity, double d, double e, double f, float g, float h) {
		GL11.glPushMatrix();
		GL11.glTranslatef((float)d, (float)e, (float)f);
		if (tntEntity.fuse - h + 1.0F < 10.0F) {
			float f7 = 1.0F - (tntEntity.fuse - h + 1.0F) / 10.0F;
			if (f7 < 0.0F) {
				f7 = 0.0F;
			}

			if (f7 > 1.0F) {
				f7 = 1.0F;
			}

			f7 *= f7;
			f7 *= f7;
			float h9 = 1.0F + f7 * 0.3F;
			GL11.glScalef(h9, h9, h9);
		}

		float g8 = (1.0F - (tntEntity.fuse - h + 1.0F) / 100.0F) * 0.8F;
		this.bindTexture("/terrain.png");
		this.blockRenderManager.render(Block.TNT, 0, tntEntity.getBrightnessAtEyes(h));
		if (tntEntity.fuse / 5 % 2 == 0) {
			GL11.glDisable(3553);
			GL11.glDisable(2896);
			GL11.glEnable(3042);
			GL11.glBlendFunc(770, 772);
			GL11.glColor4f(1.0F, 1.0F, 1.0F, g8);
			this.blockRenderManager.render(Block.TNT, 0, 1.0F);
			GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
			GL11.glDisable(3042);
			GL11.glEnable(2896);
			GL11.glEnable(3553);
		}

		GL11.glPopMatrix();
	}
}
