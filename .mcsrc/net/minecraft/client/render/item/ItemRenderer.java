package net.minecraft.client.render.item;

import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.block.BlockRenderManager;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.texture.TextureManager;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public class ItemRenderer extends EntityRenderer<ItemEntity> {
	private BlockRenderManager blockRenderer = new BlockRenderManager();
	private Random random = new Random();
	public boolean useCustomDisplayColor = true;

	public ItemRenderer() {
		this.shadowRadius = 0.15F;
		this.shadowDarkness = 0.75F;
	}

	public void render(ItemEntity itemEntity, double d, double e, double f, float g, float h) {
		this.random.setSeed(187L);
		ItemStack itemStack = itemEntity.stack;
		GL11.glPushMatrix();
		float f8 = MathHelper.sin((itemEntity.itemAge + h) / 10.0F + itemEntity.initialRotationAngle) * 0.1F + 0.1F;
		float g9 = ((itemEntity.itemAge + h) / 20.0F + itemEntity.initialRotationAngle) * (180.0F / (float)Math.PI);
		int i10 = 1;
		if (itemEntity.stack.count > 1) {
			i10 = 2;
		}

		if (itemEntity.stack.count > 5) {
			i10 = 3;
		}

		if (itemEntity.stack.count > 20) {
			i10 = 4;
		}

		GL11.glTranslatef((float)d, (float)e + f8, (float)f);
		GL11.glEnable(32826);
		if (itemStack.itemId < 256 && BlockRenderManager.isSideLit(Block.BLOCKS[itemStack.itemId].getRenderType())) {
			GL11.glRotatef(g9, 0.0F, 1.0F, 0.0F);
			this.bindTexture("/terrain.png");
			float h11 = 0.25F;
			if (!Block.BLOCKS[itemStack.itemId].isFullCube() && itemStack.itemId != Block.SLAB.id && Block.BLOCKS[itemStack.itemId].getRenderType() != 16) {
				h11 = 0.5F;
			}

			GL11.glScalef(h11, h11, h11);

			for (int k13 = 0; k13 < i10; k13++) {
				GL11.glPushMatrix();
				if (k13 > 0) {
					float i15 = (this.random.nextFloat() * 2.0F - 1.0F) * 0.2F / h11;
					float k17 = (this.random.nextFloat() * 2.0F - 1.0F) * 0.2F / h11;
					float m19 = (this.random.nextFloat() * 2.0F - 1.0F) * 0.2F / h11;
					GL11.glTranslatef(i15, k17, m19);
				}

				this.blockRenderer.render(Block.BLOCKS[itemStack.itemId], itemStack.getDamage(), itemEntity.getBrightnessAtEyes(h));
				GL11.glPopMatrix();
			}
		} else {
			GL11.glScalef(0.5F, 0.5F, 0.5F);
			int j12 = itemStack.getTextureId();
			if (itemStack.itemId < 256) {
				this.bindTexture("/terrain.png");
			} else {
				this.bindTexture("/gui/items.png");
			}

			Tessellator tessellator = Tessellator.INSTANCE;
			float j16 = (j12 % 16 * 16 + 0) / 256.0F;
			float l18 = (j12 % 16 * 16 + 16) / 256.0F;
			float n = (j12 / 16 * 16 + 0) / 256.0F;
			float o = (j12 / 16 * 16 + 16) / 256.0F;
			float p = 1.0F;
			float q = 0.5F;
			float r = 0.25F;
			if (this.useCustomDisplayColor) {
				int l25 = Item.ITEMS[itemStack.itemId].getColorMultiplier(itemStack.getDamage());
				float s = (l25 >> 16 & 0xFF) / 255.0F;
				float u = (l25 >> 8 & 0xFF) / 255.0F;
				float w = (l25 & 0xFF) / 255.0F;
				float y = itemEntity.getBrightnessAtEyes(h);
				GL11.glColor4f(s * y, u * y, w * y, 1.0F);
			}

			for (int m26 = 0; m26 < i10; m26++) {
				GL11.glPushMatrix();
				if (m26 > 0) {
					float t = (this.random.nextFloat() * 2.0F - 1.0F) * 0.3F;
					float v = (this.random.nextFloat() * 2.0F - 1.0F) * 0.3F;
					float x = (this.random.nextFloat() * 2.0F - 1.0F) * 0.3F;
					GL11.glTranslatef(t, v, x);
				}

				GL11.glRotatef(180.0F - this.dispatcher.yaw, 0.0F, 1.0F, 0.0F);
				tessellator.startQuads();
				tessellator.normal(0.0F, 1.0F, 0.0F);
				tessellator.vertex(0.0F - q, 0.0F - r, 0.0, j16, o);
				tessellator.vertex(p - q, 0.0F - r, 0.0, l18, o);
				tessellator.vertex(p - q, 1.0F - r, 0.0, l18, n);
				tessellator.vertex(0.0F - q, 1.0F - r, 0.0, j16, n);
				tessellator.draw();
				GL11.glPopMatrix();
			}
		}

		GL11.glDisable(32826);
		GL11.glPopMatrix();
	}

	public void renderGuiItem(TextRenderer textRenderer, TextureManager textureManager, int item, int meta, int sprite, int x, int y) {
		if (item < 256 && BlockRenderManager.isSideLit(Block.BLOCKS[item].getRenderType())) {
			int i8 = item;
			textureManager.bindTexture(textureManager.getTextureId("/terrain.png"));
			Block block = Block.BLOCKS[i8];
			GL11.glPushMatrix();
			GL11.glTranslatef(x - 2, y + 3, -3.0F);
			GL11.glScalef(10.0F, 10.0F, 10.0F);
			GL11.glTranslatef(1.0F, 0.5F, 1.0F);
			GL11.glScalef(1.0F, 1.0F, -1.0F);
			GL11.glRotatef(210.0F, 1.0F, 0.0F, 0.0F);
			GL11.glRotatef(45.0F, 0.0F, 1.0F, 0.0F);
			int k12 = Item.ITEMS[item].getColorMultiplier(meta);
			float h = (k12 >> 16 & 0xFF) / 255.0F;
			float j16 = (k12 >> 8 & 0xFF) / 255.0F;
			float k17 = (k12 & 0xFF) / 255.0F;
			if (this.useCustomDisplayColor) {
				GL11.glColor4f(h, j16, k17, 1.0F);
			}

			GL11.glRotatef(-90.0F, 0.0F, 1.0F, 0.0F);
			this.blockRenderer.inventoryColorEnabled = this.useCustomDisplayColor;
			this.blockRenderer.render(block, meta, 1.0F);
			this.blockRenderer.inventoryColorEnabled = true;
			GL11.glPopMatrix();
		} else if (sprite >= 0) {
			GL11.glDisable(2896);
			if (item < 256) {
				textureManager.bindTexture(textureManager.getTextureId("/terrain.png"));
			} else {
				textureManager.bindTexture(textureManager.getTextureId("/gui/items.png"));
			}

			int j9 = Item.ITEMS[item].getColorMultiplier(meta);
			float f = (j9 >> 16 & 0xFF) / 255.0F;
			float g = (j9 >> 8 & 0xFF) / 255.0F;
			float i15 = (j9 & 0xFF) / 255.0F;
			if (this.useCustomDisplayColor) {
				GL11.glColor4f(f, g, i15, 1.0F);
			}

			this.drawTexture(x, y, sprite % 16 * 16, sprite / 16 * 16, 16, 16);
			GL11.glEnable(2896);
		}

		GL11.glEnable(2884);
	}

	public void renderGuiItem(TextRenderer textRenderer, TextureManager textureManager, ItemStack stack, int x, int y) {
		if (stack != null) {
			this.renderGuiItem(textRenderer, textureManager, stack.itemId, stack.getDamage(), stack.getTextureId(), x, y);
		}
	}

	public void renderGuiItemDecoration(TextRenderer textrenderer, TextureManager textureManager, ItemStack stack, int x, int y) {
		if (stack != null) {
			if (stack.count > 1) {
				String string = "" + stack.count;
				GL11.glDisable(2896);
				GL11.glDisable(2929);
				textrenderer.drawWithShadow(string, x + 19 - 2 - textrenderer.getWidth(string), y + 6 + 3, 16777215);
				GL11.glEnable(2896);
				GL11.glEnable(2929);
			}

			if (stack.isDamaged()) {
				int i = (int)Math.round(13.0 - stack.getDamage2() * 13.0 / stack.getMaxDamage());
				int j = (int)Math.round(255.0 - stack.getDamage2() * 255.0 / stack.getMaxDamage());
				GL11.glDisable(2896);
				GL11.glDisable(2929);
				GL11.glDisable(3553);
				Tessellator tessellator = Tessellator.INSTANCE;
				int k = 255 - j << 16 | j << 8;
				int l = (255 - j) / 4 << 16 | 16128;
				this.fillRect(tessellator, x + 2, y + 13, 13, 2, 0);
				this.fillRect(tessellator, x + 2, y + 13, 12, 1, l);
				this.fillRect(tessellator, x + 2, y + 13, i, 1, k);
				GL11.glEnable(3553);
				GL11.glEnable(2896);
				GL11.glEnable(2929);
				GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
			}
		}
	}

	private void fillRect(Tessellator tessellator, int x, int y, int width, int height, int color) {
		tessellator.startQuads();
		tessellator.color(color);
		tessellator.vertex(x + 0, y + 0, 0.0);
		tessellator.vertex(x + 0, y + height, 0.0);
		tessellator.vertex(x + width, y + height, 0.0);
		tessellator.vertex(x + width, y + 0, 0.0);
		tessellator.draw();
	}

	public void drawTexture(int x, int y, int u, int v, int width, int height) {
		float f = 0.0F;
		float g = 0.00390625F;
		float h = 0.00390625F;
		Tessellator tessellator = Tessellator.INSTANCE;
		tessellator.startQuads();
		tessellator.vertex(x + 0, y + height, f, (u + 0) * g, (v + height) * h);
		tessellator.vertex(x + width, y + height, f, (u + width) * g, (v + height) * h);
		tessellator.vertex(x + width, y + 0, f, (u + width) * g, (v + 0) * h);
		tessellator.vertex(x + 0, y + 0, f, (u + 0) * g, (v + 0) * h);
		tessellator.draw();
	}
}
