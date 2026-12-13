package net.minecraft.client.render.item;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.client.render.MapRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.block.BlockRenderManager;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.platform.Lighting;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.ClientPlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.map.MapState;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public class HeldItemRenderer {
	private Minecraft minecraft;
	private ItemStack stack = null;
	private float height = 0.0F;
	private float prevHeight = 0.0F;
	private BlockRenderManager blockRenderManager = new BlockRenderManager();
	private MapRenderer mapRenderer;
	private int slot = -1;

	public HeldItemRenderer(Minecraft minecraft) {
		this.minecraft = minecraft;
		this.mapRenderer = new MapRenderer(minecraft.textRenderer, minecraft.options, minecraft.textureManager);
	}

	public void renderItem(LivingEntity entity, ItemStack stack) {
		GL11.glPushMatrix();
		if (stack.itemId < 256 && BlockRenderManager.isSideLit(Block.BLOCKS[stack.itemId].getRenderType())) {
			GL11.glBindTexture(3553, this.minecraft.textureManager.getTextureId("/terrain.png"));
			this.blockRenderManager.render(Block.BLOCKS[stack.itemId], stack.getDamage(), entity.getBrightnessAtEyes(1.0F));
		} else {
			if (stack.itemId < 256) {
				GL11.glBindTexture(3553, this.minecraft.textureManager.getTextureId("/terrain.png"));
			} else {
				GL11.glBindTexture(3553, this.minecraft.textureManager.getTextureId("/gui/items.png"));
			}

			Tessellator tessellator = Tessellator.INSTANCE;
			int i4 = entity.getItemStackTextureId(stack);
			float f = (i4 % 16 * 16 + 0.0F) / 256.0F;
			float g = (i4 % 16 * 16 + 15.99F) / 256.0F;
			float h = (i4 / 16 * 16 + 0.0F) / 256.0F;
			float i8 = (i4 / 16 * 16 + 15.99F) / 256.0F;
			float j9 = 1.0F;
			float k = 0.0F;
			float l = 0.3F;
			GL11.glEnable(32826);
			GL11.glTranslatef(-k, -l, 0.0F);
			float m = 1.5F;
			GL11.glScalef(m, m, m);
			GL11.glRotatef(50.0F, 0.0F, 1.0F, 0.0F);
			GL11.glRotatef(335.0F, 0.0F, 0.0F, 1.0F);
			GL11.glTranslatef(-0.9375F, -0.0625F, 0.0F);
			float n = 0.0625F;
			tessellator.startQuads();
			tessellator.normal(0.0F, 0.0F, 1.0F);
			tessellator.vertex(0.0, 0.0, 0.0, g, i8);
			tessellator.vertex(j9, 0.0, 0.0, f, i8);
			tessellator.vertex(j9, 1.0, 0.0, f, h);
			tessellator.vertex(0.0, 1.0, 0.0, g, h);
			tessellator.draw();
			tessellator.startQuads();
			tessellator.normal(0.0F, 0.0F, -1.0F);
			tessellator.vertex(0.0, 1.0, 0.0F - n, g, h);
			tessellator.vertex(j9, 1.0, 0.0F - n, f, h);
			tessellator.vertex(j9, 0.0, 0.0F - n, f, i8);
			tessellator.vertex(0.0, 0.0, 0.0F - n, g, i8);
			tessellator.draw();
			tessellator.startQuads();
			tessellator.normal(-1.0F, 0.0F, 0.0F);

			for (int j14 = 0; j14 < 16; j14++) {
				float o = j14 / 16.0F;
				float s = g + (f - g) * o - 0.001953125F;
				float w = j9 * o;
				tessellator.vertex(w, 0.0, 0.0F - n, s, i8);
				tessellator.vertex(w, 0.0, 0.0, s, i8);
				tessellator.vertex(w, 1.0, 0.0, s, h);
				tessellator.vertex(w, 1.0, 0.0F - n, s, h);
			}

			tessellator.draw();
			tessellator.startQuads();
			tessellator.normal(1.0F, 0.0F, 0.0F);

			for (int var18 = 0; var18 < 16; var18++) {
				float p = var18 / 16.0F;
				float t = g + (f - g) * p - 0.001953125F;
				float x = j9 * p + 0.0625F;
				tessellator.vertex(x, 1.0, 0.0F - n, t, h);
				tessellator.vertex(x, 1.0, 0.0, t, h);
				tessellator.vertex(x, 0.0, 0.0, t, i8);
				tessellator.vertex(x, 0.0, 0.0F - n, t, i8);
			}

			tessellator.draw();
			tessellator.startQuads();
			tessellator.normal(0.0F, 1.0F, 0.0F);

			for (int var19 = 0; var19 < 16; var19++) {
				float q = var19 / 16.0F;
				float u = i8 + (h - i8) * q - 0.001953125F;
				float y = j9 * q + 0.0625F;
				tessellator.vertex(0.0, y, 0.0, g, u);
				tessellator.vertex(j9, y, 0.0, f, u);
				tessellator.vertex(j9, y, 0.0F - n, f, u);
				tessellator.vertex(0.0, y, 0.0F - n, g, u);
			}

			tessellator.draw();
			tessellator.startQuads();
			tessellator.normal(0.0F, -1.0F, 0.0F);

			for (int var20 = 0; var20 < 16; var20++) {
				float r = var20 / 16.0F;
				float v = i8 + (h - i8) * r - 0.001953125F;
				float z = j9 * r;
				tessellator.vertex(j9, z, 0.0, f, v);
				tessellator.vertex(0.0, z, 0.0, g, v);
				tessellator.vertex(0.0, z, 0.0F - n, g, v);
				tessellator.vertex(j9, z, 0.0F - n, f, v);
			}

			tessellator.draw();
			GL11.glDisable(32826);
		}

		GL11.glPopMatrix();
	}

	public void render(float tickDelta) {
		float f = this.prevHeight + (this.height - this.prevHeight) * tickDelta;
		ClientPlayerEntity clientPlayerEntity = this.minecraft.player;
		float g = clientPlayerEntity.prevPitch + (clientPlayerEntity.pitch - clientPlayerEntity.prevPitch) * tickDelta;
		GL11.glPushMatrix();
		GL11.glRotatef(g, 1.0F, 0.0F, 0.0F);
		GL11.glRotatef(clientPlayerEntity.prevYaw + (clientPlayerEntity.yaw - clientPlayerEntity.prevYaw) * tickDelta, 0.0F, 1.0F, 0.0F);
		Lighting.turnOn();
		GL11.glPopMatrix();
		ItemStack itemStack = this.stack;
		float h = this.minecraft
			.world
			.getLuminance(MathHelper.floor(clientPlayerEntity.x), MathHelper.floor(clientPlayerEntity.y), MathHelper.floor(clientPlayerEntity.z));
		if (itemStack != null) {
			int i7 = Item.ITEMS[itemStack.itemId].getColorMultiplier(itemStack.getDamage());
			float l11 = (i7 >> 16 & 0xFF) / 255.0F;
			float p = (i7 >> 8 & 0xFF) / 255.0F;
			float u = (i7 & 0xFF) / 255.0F;
			GL11.glColor4f(h * l11, h * p, h * u, 1.0F);
		} else {
			GL11.glColor4f(h, h, h, 1.0F);
		}

		if (itemStack != null && itemStack.itemId == Item.MAP.id) {
			GL11.glPushMatrix();
			float i8 = 0.8F;
			float m = clientPlayerEntity.getHandSwingProgress(tickDelta);
			float q = MathHelper.sin(m * (float) Math.PI);
			float v = MathHelper.sin(MathHelper.sqrt(m) * (float) Math.PI);
			GL11.glTranslatef(-v * 0.4F, MathHelper.sin(MathHelper.sqrt(m) * (float) Math.PI * 2.0F) * 0.2F, -q * 0.2F);
			m = 1.0F - g / 45.0F + 0.1F;
			if (m < 0.0F) {
				m = 0.0F;
			}

			if (m > 1.0F) {
				m = 1.0F;
			}

			m = -MathHelper.cos(m * (float) Math.PI) * 0.5F + 0.5F;
			GL11.glTranslatef(0.0F, 0.0F * i8 - (1.0F - f) * 1.2F - m * 0.5F + 0.04F, -0.9F * i8);
			GL11.glRotatef(90.0F, 0.0F, 1.0F, 0.0F);
			GL11.glRotatef(m * -85.0F, 0.0F, 0.0F, 1.0F);
			GL11.glEnable(32826);
			GL11.glBindTexture(3553, this.minecraft.textureManager.downloadTexture(this.minecraft.player.skinUrl, this.minecraft.player.getTexture()));

			for (int j18 = 0; j18 < 2; j18++) {
				int k25 = j18 * 2 - 1;
				GL11.glPushMatrix();
				GL11.glTranslatef(-0.0F, -0.6F, 1.1F * k25);
				GL11.glRotatef(-45 * k25, 1.0F, 0.0F, 0.0F);
				GL11.glRotatef(-90.0F, 0.0F, 0.0F, 1.0F);
				GL11.glRotatef(59.0F, 0.0F, 0.0F, 1.0F);
				GL11.glRotatef(-65 * k25, 0.0F, 1.0F, 0.0F);
				EntityRenderer entityRenderer29 = EntityRenderDispatcher.INSTANCE.get(this.minecraft.player);
				PlayerEntityRenderer playerEntityRenderer32 = (PlayerEntityRenderer)entityRenderer29;
				float a = 1.0F;
				GL11.glScalef(a, a, a);
				playerEntityRenderer32.renderHand();
				GL11.glPopMatrix();
			}

			q = clientPlayerEntity.getHandSwingProgress(tickDelta);
			v = MathHelper.sin(q * q * (float) Math.PI);
			float z = MathHelper.sin(MathHelper.sqrt(q) * (float) Math.PI);
			GL11.glRotatef(-v * 20.0F, 0.0F, 1.0F, 0.0F);
			GL11.glRotatef(-z * 20.0F, 0.0F, 0.0F, 1.0F);
			GL11.glRotatef(-z * 80.0F, 1.0F, 0.0F, 0.0F);
			q = 0.38F;
			GL11.glScalef(q, q, q);
			GL11.glRotatef(90.0F, 0.0F, 1.0F, 0.0F);
			GL11.glRotatef(180.0F, 0.0F, 0.0F, 1.0F);
			GL11.glTranslatef(-1.0F, -1.0F, 0.0F);
			v = 0.015625F;
			GL11.glScalef(v, v, v);
			this.minecraft.textureManager.bindTexture(this.minecraft.textureManager.getTextureId("/misc/mapbg.png"));
			Tessellator tessellator = Tessellator.INSTANCE;
			GL11.glNormal3f(0.0F, 0.0F, -1.0F);
			tessellator.startQuads();
			int l33 = 7;
			tessellator.vertex(0 - l33, 128 + l33, 0.0, 0.0, 1.0);
			tessellator.vertex(128 + l33, 128 + l33, 0.0, 1.0, 1.0);
			tessellator.vertex(128 + l33, 0 - l33, 0.0, 1.0, 0.0);
			tessellator.vertex(0 - l33, 0 - l33, 0.0, 0.0, 0.0);
			tessellator.draw();
			MapState mapState = Item.MAP.getSavedMapState(itemStack, this.minecraft.world);
			this.mapRenderer.render(this.minecraft.player, this.minecraft.textureManager, mapState);
			GL11.glPopMatrix();
		} else if (itemStack != null) {
			GL11.glPushMatrix();
			float j9 = 0.8F;
			float n = clientPlayerEntity.getHandSwingProgress(tickDelta);
			float s = MathHelper.sin(n * (float) Math.PI);
			float x = MathHelper.sin(MathHelper.sqrt(n) * (float) Math.PI);
			GL11.glTranslatef(-x * 0.4F, MathHelper.sin(MathHelper.sqrt(n) * (float) Math.PI * 2.0F) * 0.2F, -s * 0.2F);
			GL11.glTranslatef(0.7F * j9, -0.65F * j9 - (1.0F - f) * 0.6F, -0.9F * j9);
			GL11.glRotatef(45.0F, 0.0F, 1.0F, 0.0F);
			GL11.glEnable(32826);
			n = clientPlayerEntity.getHandSwingProgress(tickDelta);
			s = MathHelper.sin(n * n * (float) Math.PI);
			x = MathHelper.sin(MathHelper.sqrt(n) * (float) Math.PI);
			GL11.glRotatef(-s * 20.0F, 0.0F, 1.0F, 0.0F);
			GL11.glRotatef(-x * 20.0F, 0.0F, 0.0F, 1.0F);
			GL11.glRotatef(-x * 80.0F, 1.0F, 0.0F, 0.0F);
			n = 0.4F;
			GL11.glScalef(n, n, n);
			if (itemStack.getItem().isHandheldRod()) {
				GL11.glRotatef(180.0F, 0.0F, 1.0F, 0.0F);
			}

			this.renderItem(clientPlayerEntity, itemStack);
			GL11.glPopMatrix();
		} else {
			GL11.glPushMatrix();
			float k10 = 0.8F;
			float o = clientPlayerEntity.getHandSwingProgress(tickDelta);
			float t = MathHelper.sin(o * (float) Math.PI);
			float y = MathHelper.sin(MathHelper.sqrt(o) * (float) Math.PI);
			GL11.glTranslatef(-y * 0.3F, MathHelper.sin(MathHelper.sqrt(o) * (float) Math.PI * 2.0F) * 0.4F, -t * 0.4F);
			GL11.glTranslatef(0.8F * k10, -0.75F * k10 - (1.0F - f) * 0.6F, -0.9F * k10);
			GL11.glRotatef(45.0F, 0.0F, 1.0F, 0.0F);
			GL11.glEnable(32826);
			o = clientPlayerEntity.getHandSwingProgress(tickDelta);
			t = MathHelper.sin(o * o * (float) Math.PI);
			y = MathHelper.sin(MathHelper.sqrt(o) * (float) Math.PI);
			GL11.glRotatef(y * 70.0F, 0.0F, 1.0F, 0.0F);
			GL11.glRotatef(-t * 20.0F, 0.0F, 0.0F, 1.0F);
			GL11.glBindTexture(3553, this.minecraft.textureManager.downloadTexture(this.minecraft.player.skinUrl, this.minecraft.player.getTexture()));
			GL11.glTranslatef(-1.0F, 3.6F, 3.5F);
			GL11.glRotatef(120.0F, 0.0F, 0.0F, 1.0F);
			GL11.glRotatef(200.0F, 1.0F, 0.0F, 0.0F);
			GL11.glRotatef(-135.0F, 0.0F, 1.0F, 0.0F);
			GL11.glScalef(1.0F, 1.0F, 1.0F);
			GL11.glTranslatef(5.6F, 0.0F, 0.0F);
			EntityRenderer entityRenderer15 = EntityRenderDispatcher.INSTANCE.get(this.minecraft.player);
			PlayerEntityRenderer playerEntityRenderer22 = (PlayerEntityRenderer)entityRenderer15;
			y = 1.0F;
			GL11.glScalef(y, y, y);
			playerEntityRenderer22.renderHand();
			GL11.glPopMatrix();
		}

		GL11.glDisable(32826);
		Lighting.turnOff();
	}

	public void renderScreenOverlays(float tickDelta) {
		GL11.glDisable(3008);
		if (this.minecraft.player.isOnFire()) {
			int i = this.minecraft.textureManager.getTextureId("/terrain.png");
			GL11.glBindTexture(3553, i);
			this.renderFireOverlay(tickDelta);
		}

		if (this.minecraft.player.isInsideWall()) {
			int j = MathHelper.floor(this.minecraft.player.x);
			int l = MathHelper.floor(this.minecraft.player.y);
			int m = MathHelper.floor(this.minecraft.player.z);
			int n = this.minecraft.textureManager.getTextureId("/terrain.png");
			GL11.glBindTexture(3553, n);
			int o = this.minecraft.world.getBlockId(j, l, m);
			if (this.minecraft.world.shouldSuffocate(j, l, m)) {
				this.renderTexturedOverlay(tickDelta, Block.BLOCKS[o].getTexture(2));
			} else {
				for (int p = 0; p < 8; p++) {
					float f = ((p >> 0) % 2 - 0.5F) * this.minecraft.player.width * 0.9F;
					float g = ((p >> 1) % 2 - 0.5F) * this.minecraft.player.height * 0.2F;
					float h = ((p >> 2) % 2 - 0.5F) * this.minecraft.player.width * 0.9F;
					int q = MathHelper.floor(j + f);
					int r = MathHelper.floor(l + g);
					int s = MathHelper.floor(m + h);
					if (this.minecraft.world.shouldSuffocate(q, r, s)) {
						o = this.minecraft.world.getBlockId(q, r, s);
					}
				}
			}

			if (Block.BLOCKS[o] != null) {
				this.renderTexturedOverlay(tickDelta, Block.BLOCKS[o].getTexture(2));
			}
		}

		if (this.minecraft.player.isInFluid(Material.WATER)) {
			int k = this.minecraft.textureManager.getTextureId("/misc/water.png");
			GL11.glBindTexture(3553, k);
			this.renderUnderwaterOverlay(tickDelta);
		}

		GL11.glEnable(3008);
	}

	private void renderTexturedOverlay(float height, int textureId) {
		Tessellator tessellator = Tessellator.INSTANCE;
		float f = this.minecraft.player.getBrightnessAtEyes(height);
		f = 0.1F;
		GL11.glColor4f(f, f, f, 0.5F);
		GL11.glPushMatrix();
		float g = -1.0F;
		float h = 1.0F;
		float i = -1.0F;
		float j = 1.0F;
		float k = -0.5F;
		float l = 0.0078125F;
		float m = textureId % 16 / 256.0F - l;
		float n = (textureId % 16 + 15.99F) / 256.0F + l;
		float o = textureId / 16 / 256.0F - l;
		float p = (textureId / 16 + 15.99F) / 256.0F + l;
		tessellator.startQuads();
		tessellator.vertex(g, i, k, n, p);
		tessellator.vertex(h, i, k, m, p);
		tessellator.vertex(h, j, k, m, o);
		tessellator.vertex(g, j, k, n, o);
		tessellator.draw();
		GL11.glPopMatrix();
		GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
	}

	private void renderUnderwaterOverlay(float delta) {
		Tessellator tessellator = Tessellator.INSTANCE;
		float f = this.minecraft.player.getBrightnessAtEyes(delta);
		GL11.glColor4f(f, f, f, 0.5F);
		GL11.glEnable(3042);
		GL11.glBlendFunc(770, 771);
		GL11.glPushMatrix();
		float g = 4.0F;
		float h = -1.0F;
		float i = 1.0F;
		float j = -1.0F;
		float k = 1.0F;
		float l = -0.5F;
		float m = -this.minecraft.player.yaw / 64.0F;
		float n = this.minecraft.player.pitch / 64.0F;
		tessellator.startQuads();
		tessellator.vertex(h, j, l, g + m, g + n);
		tessellator.vertex(i, j, l, 0.0F + m, g + n);
		tessellator.vertex(i, k, l, 0.0F + m, 0.0F + n);
		tessellator.vertex(h, k, l, g + m, 0.0F + n);
		tessellator.draw();
		GL11.glPopMatrix();
		GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
		GL11.glDisable(3042);
	}

	private void renderFireOverlay(float tickDelta) {
		Tessellator tessellator = Tessellator.INSTANCE;
		GL11.glColor4f(1.0F, 1.0F, 1.0F, 0.9F);
		GL11.glEnable(3042);
		GL11.glBlendFunc(770, 771);
		float f = 1.0F;

		for (int i4 = 0; i4 < 2; i4++) {
			GL11.glPushMatrix();
			int j5 = Block.FIRE.textureId + i4 * 16;
			int k6 = (j5 & 15) << 4;
			int l7 = j5 & 240;
			float g = k6 / 256.0F;
			float h = (k6 + 15.99F) / 256.0F;
			float i10 = l7 / 256.0F;
			float j11 = (l7 + 15.99F) / 256.0F;
			float k12 = (0.0F - f) / 2.0F;
			float l13 = k12 + f;
			float m = 0.0F - f / 2.0F;
			float n = m + f;
			float o = -0.5F;
			GL11.glTranslatef(-(i4 * 2 - 1) * 0.24F, -0.3F, 0.0F);
			GL11.glRotatef((i4 * 2 - 1) * 10.0F, 0.0F, 1.0F, 0.0F);
			tessellator.startQuads();
			tessellator.vertex(k12, m, o, h, j11);
			tessellator.vertex(l13, m, o, g, j11);
			tessellator.vertex(l13, n, o, g, i10);
			tessellator.vertex(k12, n, o, h, i10);
			tessellator.draw();
			GL11.glPopMatrix();
		}

		GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
		GL11.glDisable(3042);
	}

	public void tick() {
		this.prevHeight = this.height;
		ClientPlayerEntity clientPlayerEntity = this.minecraft.player;
		ItemStack itemStack2 = clientPlayerEntity.inventory.getSelectedItem();
		ItemStack itemStack3 = itemStack2;
		int i = this.slot == clientPlayerEntity.inventory.selectedSlot && itemStack3 == this.stack ? 1 : 0;
		if (this.stack == null && itemStack3 == null) {
			i = 1;
		}

		if (itemStack3 != null
			&& this.stack != null
			&& itemStack3 != this.stack
			&& itemStack3.itemId == this.stack.itemId
			&& itemStack3.getDamage() == this.stack.getDamage()) {
			this.stack = itemStack3;
			i = 1;
		}

		float f = 0.4F;
		float g = i != 0 ? 1.0F : 0.0F;
		float h = g - this.height;
		if (h < -f) {
			h = -f;
		}

		if (h > f) {
			h = f;
		}

		this.height += h;
		if (this.height < 0.1F) {
			this.stack = itemStack3;
			this.slot = clientPlayerEntity.inventory.selectedSlot;
		}
	}

	public void place() {
		this.height = 0.0F;
	}

	public void use() {
		this.height = 0.0F;
	}
}
