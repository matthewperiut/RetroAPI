package net.minecraft.client.render;

import java.awt.image.BufferedImage;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.MapColor;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.texture.TextureManager;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.map.MapState;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public class MapRenderer {
	private int[] colors = new int[16384];
	private int texture;
	private GameOptions options;
	private TextRenderer textRenderer;

	public MapRenderer(TextRenderer textRenderer, GameOptions options, TextureManager textureManager) {
		this.options = options;
		this.textRenderer = textRenderer;
		this.texture = textureManager.load(new BufferedImage(128, 128, 2));

		for (int i = 0; i < 16384; i++) {
			this.colors[i] = 0;
		}
	}

	public void render(PlayerEntity player, TextureManager textureManager, MapState mapState) {
		for (int i4 = 0; i4 < 16384; i4++) {
			int j5 = mapState.colors[i4];
			if (j5 / 4 == 0) {
				this.colors[i4] = (i4 + i4 / 128 & 1) * 8 + 16 << 24;
			} else {
				int l = MapColor.COLORS[j5 / 4].color;
				int m = j5 & 3;
				int n = 220;
				if (m == 2) {
					n = 255;
				}

				if (m == 0) {
					n = 180;
				}

				int o = (l >> 16 & 0xFF) * n / 255;
				int p = (l >> 8 & 0xFF) * n / 255;
				int q = (l & 0xFF) * n / 255;
				if (this.options.anaglyph3d) {
					int r = (o * 30 + p * 59 + q * 11) / 100;
					int s = (o * 30 + p * 70) / 100;
					int t = (o * 30 + q * 70) / 100;
					o = r;
					p = s;
					q = t;
				}

				this.colors[i4] = 0xFF000000 | o << 16 | p << 8 | q;
			}
		}

		textureManager.bind(this.colors, 128, 128, this.texture);
		int var15 = 0;
		int k = 0;
		Tessellator tessellator = Tessellator.INSTANCE;
		float f = 0.0F;
		GL11.glBindTexture(3553, this.texture);
		GL11.glEnable(3042);
		GL11.glDisable(3008);
		tessellator.startQuads();
		tessellator.vertex(var15 + 0 + f, k + 128 - f, -0.01F, 0.0, 1.0);
		tessellator.vertex(var15 + 128 - f, k + 128 - f, -0.01F, 1.0, 1.0);
		tessellator.vertex(var15 + 128 - f, k + 0 + f, -0.01F, 1.0, 0.0);
		tessellator.vertex(var15 + 0 + f, k + 0 + f, -0.01F, 0.0, 0.0);
		tessellator.draw();
		GL11.glEnable(3008);
		GL11.glDisable(3042);
		textureManager.bindTexture(textureManager.getTextureId("/misc/mapicons.png"));

		for (MapState.MapIcon mapIcon : mapState.icons) {
			GL11.glPushMatrix();
			GL11.glTranslatef(var15 + mapIcon.x / 2.0F + 64.0F, k + mapIcon.z / 2.0F + 64.0F, -0.02F);
			GL11.glRotatef(mapIcon.rotation * 360 / 16.0F, 0.0F, 0.0F, 1.0F);
			GL11.glScalef(4.0F, 4.0F, 3.0F);
			GL11.glTranslatef(-0.125F, 0.125F, 0.0F);
			float g = (mapIcon.type % 4 + 0) / 4.0F;
			float h = (mapIcon.type / 4 + 0) / 4.0F;
			float i20 = (mapIcon.type % 4 + 1) / 4.0F;
			float j22 = (mapIcon.type / 4 + 1) / 4.0F;
			tessellator.startQuads();
			tessellator.vertex(-1.0, 1.0, 0.0, g, h);
			tessellator.vertex(1.0, 1.0, 0.0, i20, h);
			tessellator.vertex(1.0, -1.0, 0.0, i20, j22);
			tessellator.vertex(-1.0, -1.0, 0.0, g, j22);
			tessellator.draw();
			GL11.glPopMatrix();
		}

		GL11.glPushMatrix();
		GL11.glTranslatef(0.0F, 0.0F, -0.04F);
		GL11.glScalef(1.0F, 1.0F, 1.0F);
		this.textRenderer.draw(mapState.id, var15, k, -16777216);
		GL11.glPopMatrix();
	}
}
