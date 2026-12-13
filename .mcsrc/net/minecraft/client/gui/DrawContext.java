package net.minecraft.client.gui;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.Tessellator;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public class DrawContext {
	protected float zOffset = 0.0F;

	protected void drawHorizontalLine(int x1, int x2, int y, int color) {
		if (x2 < x1) {
			int i = x1;
			x1 = x2;
			x2 = i;
		}

		this.fill(x1, y, x2 + 1, y + 1, color);
	}

	protected void drawVerticalLine(int x, int y1, int y2, int color) {
		if (y2 < y1) {
			int i = y1;
			y1 = y2;
			y2 = i;
		}

		this.fill(x, y1 + 1, x + 1, y2, color);
	}

	protected void fill(int x1, int y1, int x2, int y2, int color) {
		if (x1 < x2) {
			int i6 = x1;
			x1 = x2;
			x2 = i6;
		}

		if (y1 < y2) {
			int j = y1;
			y1 = y2;
			y2 = j;
		}

		float f = (color >> 24 & 0xFF) / 255.0F;
		float g = (color >> 16 & 0xFF) / 255.0F;
		float h = (color >> 8 & 0xFF) / 255.0F;
		float i11 = (color & 0xFF) / 255.0F;
		Tessellator tessellator = Tessellator.INSTANCE;
		GL11.glEnable(3042);
		GL11.glDisable(3553);
		GL11.glBlendFunc(770, 771);
		GL11.glColor4f(g, h, i11, f);
		tessellator.startQuads();
		tessellator.vertex(x1, y2, 0.0);
		tessellator.vertex(x2, y2, 0.0);
		tessellator.vertex(x2, y1, 0.0);
		tessellator.vertex(x1, y1, 0.0);
		tessellator.draw();
		GL11.glEnable(3553);
		GL11.glDisable(3042);
	}

	protected void fillGradient(int startX, int startY, int endX, int endY, int colorStart, int colorEnd) {
		float f = (colorStart >> 24 & 0xFF) / 255.0F;
		float g = (colorStart >> 16 & 0xFF) / 255.0F;
		float h = (colorStart >> 8 & 0xFF) / 255.0F;
		float i = (colorStart & 0xFF) / 255.0F;
		float j = (colorEnd >> 24 & 0xFF) / 255.0F;
		float k = (colorEnd >> 16 & 0xFF) / 255.0F;
		float l = (colorEnd >> 8 & 0xFF) / 255.0F;
		float m = (colorEnd & 0xFF) / 255.0F;
		GL11.glDisable(3553);
		GL11.glEnable(3042);
		GL11.glDisable(3008);
		GL11.glBlendFunc(770, 771);
		GL11.glShadeModel(7425);
		Tessellator tessellator = Tessellator.INSTANCE;
		tessellator.startQuads();
		tessellator.color(g, h, i, f);
		tessellator.vertex(endX, startY, 0.0);
		tessellator.vertex(startX, startY, 0.0);
		tessellator.color(k, l, m, j);
		tessellator.vertex(startX, endY, 0.0);
		tessellator.vertex(endX, endY, 0.0);
		tessellator.draw();
		GL11.glShadeModel(7424);
		GL11.glDisable(3042);
		GL11.glEnable(3008);
		GL11.glEnable(3553);
	}

	public void drawCenteredTextWithShadow(TextRenderer textRenderer, String text, int centerX, int y, int color) {
		textRenderer.drawWithShadow(text, centerX - textRenderer.getWidth(text) / 2, y, color);
	}

	public void drawTextWithShadow(TextRenderer textRenderer, String text, int x, int y, int color) {
		textRenderer.drawWithShadow(text, x, y, color);
	}

	public void drawTexture(int x, int y, int u, int v, int width, int height) {
		float f = 0.00390625F;
		float g = 0.00390625F;
		Tessellator tessellator = Tessellator.INSTANCE;
		tessellator.startQuads();
		tessellator.vertex(x + 0, y + height, this.zOffset, (u + 0) * f, (v + height) * g);
		tessellator.vertex(x + width, y + height, this.zOffset, (u + width) * f, (v + height) * g);
		tessellator.vertex(x + width, y + 0, this.zOffset, (u + width) * f, (v + 0) * g);
		tessellator.vertex(x + 0, y + 0, this.zOffset, (u + 0) * f, (v + 0) * g);
		tessellator.draw();
	}
}
