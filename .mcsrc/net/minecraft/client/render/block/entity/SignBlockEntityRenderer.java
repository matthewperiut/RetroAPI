package net.minecraft.client.render.block.entity;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.block.entity.SignBlockEntity;
import net.minecraft.client.font.TextRenderer;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public class SignBlockEntityRenderer extends BlockEntityRenderer<SignBlockEntity> {
	private SignModel model = new SignModel();

	public void render(SignBlockEntity signBlockEntity, double d, double e, double f, float g) {
		Block block = signBlockEntity.getBlock();
		GL11.glPushMatrix();
		float f7 = 0.6666667F;
		if (block == Block.SIGN) {
			GL11.glTranslatef((float)d + 0.5F, (float)e + 0.75F * f7, (float)f + 0.5F);
			float g8 = signBlockEntity.getPushedBlockData() * 360 / 16.0F;
			GL11.glRotatef(-g8, 0.0F, 1.0F, 0.0F);
			this.model.stick.visible = true;
		} else {
			int i9 = signBlockEntity.getPushedBlockData();
			float h = 0.0F;
			if (i9 == 2) {
				h = 180.0F;
			}

			if (i9 == 4) {
				h = 90.0F;
			}

			if (i9 == 5) {
				h = -90.0F;
			}

			GL11.glTranslatef((float)d + 0.5F, (float)e + 0.75F * f7, (float)f + 0.5F);
			GL11.glRotatef(-h, 0.0F, 1.0F, 0.0F);
			GL11.glTranslatef(0.0F, -0.3125F, -0.4375F);
			this.model.stick.visible = false;
		}

		this.bindTexture("/item/sign.png");
		GL11.glPushMatrix();
		GL11.glScalef(f7, -f7, -f7);
		this.model.render();
		GL11.glPopMatrix();
		TextRenderer textRenderer = this.getTextRenderer();
		float i12 = 0.016666668F * f7;
		GL11.glTranslatef(0.0F, 0.5F * f7, 0.07F * f7);
		GL11.glScalef(i12, -i12, i12);
		GL11.glNormal3f(0.0F, 0.0F, -1.0F * i12);
		GL11.glDepthMask(false);
		int j = 0;

		for (int k = 0; k < signBlockEntity.texts.length; k++) {
			String string = signBlockEntity.texts[k];
			if (k == signBlockEntity.currentRow) {
				string = "> " + string + " <";
				textRenderer.draw(string, -textRenderer.getWidth(string) / 2, k * 10 - signBlockEntity.texts.length * 5, j);
			} else {
				textRenderer.draw(string, -textRenderer.getWidth(string) / 2, k * 10 - signBlockEntity.texts.length * 5, j);
			}
		}

		GL11.glDepthMask(true);
		GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
		GL11.glPopMatrix();
	}
}
