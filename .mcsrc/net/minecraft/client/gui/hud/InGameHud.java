package net.minecraft.client.gui.hud;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.client.render.platform.Lighting;
import net.minecraft.client.resource.language.TranslationStorage;
import net.minecraft.client.util.ScreenScaler;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public class InGameHud extends DrawContext {
	private static ItemRenderer ITEM_RENDERER = new ItemRenderer();
	private List<ChatHudLine> messages = new ArrayList<>();
	private Random random = new Random();
	private Minecraft minecraft;
	public String selectedName = null;
	private int ticks = 0;
	private String overlayMessage = "";
	private int overlayRemaining = 0;
	private boolean overlayTinted = false;
	public float progress;
	float vignetteDarkness = 1.0F;

	public InGameHud(Minecraft minecraft) {
		this.minecraft = minecraft;
	}

	public void render(float tickDelta, boolean screenOpen, int mouseX, int mouseY) {
		ScreenScaler screenScaler = new ScreenScaler(this.minecraft.options, this.minecraft.displayWidth, this.minecraft.displayHeight);
		int i = screenScaler.getScaledWidth();
		int j = screenScaler.getScaledHeight();
		TextRenderer textRenderer = this.minecraft.textRenderer;
		this.minecraft.gameRenderer.setupHudRender();
		GL11.glEnable(3042);
		if (Minecraft.isFancyGraphicsEnabled()) {
			this.renderVignette(this.minecraft.player.getBrightnessAtEyes(tickDelta), i, j);
		}

		ItemStack itemStack = this.minecraft.player.inventory.getArmorStack(3);
		if (!this.minecraft.options.thirdPerson && itemStack != null && itemStack.itemId == Block.PUMPKIN.id) {
			this.renderPumpkinOverlay(i, j);
		}

		float f10 = this.minecraft.player.lastScreenDistortion
			+ (this.minecraft.player.changeDimensionCooldown - this.minecraft.player.lastScreenDistortion) * tickDelta;
		if (f10 > 0.0F) {
			this.renderPortalOverlay(f10, i, j);
		}

		GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
		GL11.glBindTexture(3553, this.minecraft.textureManager.getTextureId("/gui/gui.png"));
		PlayerInventory playerInventory = this.minecraft.player.inventory;
		this.zOffset = -90.0F;
		this.drawTexture(i / 2 - 91, j - 22, 0, 0, 182, 22);
		this.drawTexture(i / 2 - 91 - 1 + playerInventory.selectedSlot * 20, j - 22 - 1, 0, 22, 24, 22);
		GL11.glBindTexture(3553, this.minecraft.textureManager.getTextureId("/gui/icons.png"));
		GL11.glEnable(3042);
		GL11.glBlendFunc(775, 769);
		this.drawTexture(i / 2 - 7, j / 2 - 7, 0, 0, 16, 16);
		GL11.glDisable(3042);
		int k = this.minecraft.player.hearts / 3 % 2 == 1 ? 1 : 0;
		if (this.minecraft.player.hearts < 10) {
			k = 0;
		}

		int l13 = this.minecraft.player.health;
		int m14 = this.minecraft.player.lastHealth;
		this.random.setSeed(this.ticks * 312871);
		if (this.minecraft.interactionManager.canBeRendered()) {
			int n15 = this.minecraft.player.getTotalArmorDurability();

			for (int q = 0; q < 10; q++) {
				int u = j - 32;
				if (n15 > 0) {
					int a = i / 2 + 91 - q * 8 - 9;
					if (q * 2 + 1 < n15) {
						this.drawTexture(a, u, 34, 9, 9, 9);
					}

					if (q * 2 + 1 == n15) {
						this.drawTexture(a, u, 25, 9, 9, 9);
					}

					if (q * 2 + 1 > n15) {
						this.drawTexture(a, u, 16, 9, 9, 9);
					}
				}

				int b = 0;
				if (k != 0) {
					b = 1;
				}

				int d36 = i / 2 - 91 + q * 8;
				if (l13 <= 4) {
					u += this.random.nextInt(2);
				}

				this.drawTexture(d36, u, 16 + b * 9, 0, 9, 9);
				if (k != 0) {
					if (q * 2 + 1 < m14) {
						this.drawTexture(d36, u, 70, 0, 9, 9);
					}

					if (q * 2 + 1 == m14) {
						this.drawTexture(d36, u, 79, 0, 9, 9);
					}
				}

				if (q * 2 + 1 < l13) {
					this.drawTexture(d36, u, 52, 0, 9, 9);
				}

				if (q * 2 + 1 == l13) {
					this.drawTexture(d36, u, 61, 0, 9, 9);
				}
			}

			if (this.minecraft.player.isInFluid(Material.WATER)) {
				int var29 = (int)Math.ceil((this.minecraft.player.air - 2) * 10.0 / 300.0);
				int v = (int)Math.ceil(this.minecraft.player.air * 10.0 / 300.0) - var29;

				for (int c = 0; c < var29 + v; c++) {
					if (c < var29) {
						this.drawTexture(i / 2 - 91 + c * 8, j - 32 - 9, 16, 18, 9, 9);
					} else {
						this.drawTexture(i / 2 - 91 + c * 8, j - 32 - 9, 25, 18, 9, 9);
					}
				}
			}
		}

		GL11.glDisable(3042);
		GL11.glEnable(32826);
		GL11.glPushMatrix();
		GL11.glRotatef(120.0F, 1.0F, 0.0F, 0.0F);
		Lighting.turnOn();
		GL11.glPopMatrix();

		for (int o16 = 0; o16 < 9; o16++) {
			int r = i / 2 - 90 + o16 * 20 + 2;
			int w = j - 16 - 3;
			this.renderHotbarItem(o16, r, w, tickDelta);
		}

		Lighting.turnOff();
		GL11.glDisable(32826);
		if (this.minecraft.player.getSleepTimer() > 0) {
			GL11.glDisable(2929);
			GL11.glDisable(3008);
			int var25 = this.minecraft.player.getSleepTimer();
			float h = var25 / 100.0F;
			if (h > 1.0F) {
				h = 1.0F - (var25 - 100) / 10.0F;
			}

			int x = (int)(220.0F * h) << 24 | 1052704;
			this.fill(0, 0, i, j, x);
			GL11.glEnable(3008);
			GL11.glEnable(2929);
		}

		if (this.minecraft.options.debugHud) {
			GL11.glPushMatrix();
			if (Minecraft.failedSessionCheckTime > 0L) {
				GL11.glTranslatef(0.0F, 32.0F, 0.0F);
			}

			textRenderer.drawWithShadow("Minecraft Beta 1.7.3 (" + this.minecraft.debugText + ")", 2, 2, 16777215);
			textRenderer.drawWithShadow(this.minecraft.getRenderChunkDebugInfo(), 2, 12, 16777215);
			textRenderer.drawWithShadow(this.minecraft.getRenderEntityDebugInfo(), 2, 22, 16777215);
			textRenderer.drawWithShadow(this.minecraft.getWorldDebugInfo(), 2, 32, 16777215);
			textRenderer.drawWithShadow(this.minecraft.getChunkSourceDebugInfo(), 2, 42, 16777215);
			long l17 = Runtime.getRuntime().maxMemory();
			long m29 = Runtime.getRuntime().totalMemory();
			long n37 = Runtime.getRuntime().freeMemory();
			long o39 = m29 - n37;
			String string42 = "Used memory: " + o39 * 100L / l17 + "% (" + o39 / 1024L / 1024L + "MB) of " + l17 / 1024L / 1024L + "MB";
			this.drawTextWithShadow(textRenderer, string42, i - textRenderer.getWidth(string42) - 2, 2, 14737632);
			string42 = "Allocated memory: " + m29 * 100L / l17 + "% (" + m29 / 1024L / 1024L + "MB)";
			this.drawTextWithShadow(textRenderer, string42, i - textRenderer.getWidth(string42) - 2, 12, 14737632);
			this.drawTextWithShadow(textRenderer, "x: " + this.minecraft.player.x, 2, 64, 14737632);
			this.drawTextWithShadow(textRenderer, "y: " + this.minecraft.player.y, 2, 72, 14737632);
			this.drawTextWithShadow(textRenderer, "z: " + this.minecraft.player.z, 2, 80, 14737632);
			this.drawTextWithShadow(textRenderer, "f: " + (MathHelper.floor(this.minecraft.player.yaw * 4.0F / 360.0F + 0.5) & 3), 2, 88, 14737632);
			GL11.glPopMatrix();
		}

		if (this.overlayRemaining > 0) {
			float g18 = this.overlayRemaining - tickDelta;
			int s = (int)(g18 * 256.0F / 20.0F);
			if (s > 255) {
				s = 255;
			}

			if (s > 0) {
				GL11.glPushMatrix();
				GL11.glTranslatef(i / 2, j - 48, 0.0F);
				GL11.glEnable(3042);
				GL11.glBlendFunc(770, 771);
				int y = 16777215;
				if (this.overlayTinted) {
					y = Color.HSBtoRGB(g18 / 50.0F, 0.7F, 0.6F) & 16777215;
				}

				textRenderer.draw(this.overlayMessage, -textRenderer.getWidth(this.overlayMessage) / 2, -4, y + (s << 24));
				GL11.glDisable(3042);
				GL11.glPopMatrix();
			}
		}

		int p = 10;
		int t = 0;
		if (this.minecraft.currentScreen instanceof ChatScreen) {
			p = 20;
			t = 1;
		}

		GL11.glEnable(3042);
		GL11.glBlendFunc(770, 771);
		GL11.glDisable(3008);
		GL11.glPushMatrix();
		GL11.glTranslatef(0.0F, j - 48, 0.0F);

		for (int z = 0; z < this.messages.size() && z < p; z++) {
			if (this.messages.get(z).age < 200 || t != 0) {
				double d35 = this.messages.get(z).age / 200.0;
				d35 = 1.0 - d35;
				d35 *= 10.0;
				if (d35 < 0.0) {
					d35 = 0.0;
				}

				if (d35 > 1.0) {
					d35 = 1.0;
				}

				d35 *= d35;
				int e = (int)(255.0 * d35);
				if (t != 0) {
					e = 255;
				}

				if (e > 0) {
					int f40 = 2;
					int g41 = -z * 9;
					String string43 = this.messages.get(z).text;
					this.fill(f40, g41 - 1, f40 + 320, g41 + 8, e / 2 << 24);
					GL11.glEnable(3042);
					textRenderer.drawWithShadow(string43, f40, g41, 16777215 + (e << 24));
				}
			}
		}

		GL11.glPopMatrix();
		GL11.glEnable(3008);
		GL11.glDisable(3042);
	}

	private void renderPumpkinOverlay(int i, int j) {
		GL11.glDisable(2929);
		GL11.glDepthMask(false);
		GL11.glBlendFunc(770, 771);
		GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
		GL11.glDisable(3008);
		GL11.glBindTexture(3553, this.minecraft.textureManager.getTextureId("%blur%/misc/pumpkinblur.png"));
		Tessellator tessellator = Tessellator.INSTANCE;
		tessellator.startQuads();
		tessellator.vertex(0.0, j, -90.0, 0.0, 1.0);
		tessellator.vertex(i, j, -90.0, 1.0, 1.0);
		tessellator.vertex(i, 0.0, -90.0, 1.0, 0.0);
		tessellator.vertex(0.0, 0.0, -90.0, 0.0, 0.0);
		tessellator.draw();
		GL11.glDepthMask(true);
		GL11.glEnable(2929);
		GL11.glEnable(3008);
		GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
	}

	private void renderVignette(float f, int i, int j) {
		f = 1.0F - f;
		if (f < 0.0F) {
			f = 0.0F;
		}

		if (f > 1.0F) {
			f = 1.0F;
		}

		this.vignetteDarkness = (float)(this.vignetteDarkness + (f - this.vignetteDarkness) * 0.01);
		GL11.glDisable(2929);
		GL11.glDepthMask(false);
		GL11.glBlendFunc(0, 769);
		GL11.glColor4f(this.vignetteDarkness, this.vignetteDarkness, this.vignetteDarkness, 1.0F);
		GL11.glBindTexture(3553, this.minecraft.textureManager.getTextureId("%blur%/misc/vignette.png"));
		Tessellator tessellator = Tessellator.INSTANCE;
		tessellator.startQuads();
		tessellator.vertex(0.0, j, -90.0, 0.0, 1.0);
		tessellator.vertex(i, j, -90.0, 1.0, 1.0);
		tessellator.vertex(i, 0.0, -90.0, 1.0, 0.0);
		tessellator.vertex(0.0, 0.0, -90.0, 0.0, 0.0);
		tessellator.draw();
		GL11.glDepthMask(true);
		GL11.glEnable(2929);
		GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
		GL11.glBlendFunc(770, 771);
	}

	private void renderPortalOverlay(float f, int i, int j) {
		if (f < 1.0F) {
			f *= f;
			f *= f;
			f = f * 0.8F + 0.2F;
		}

		GL11.glDisable(3008);
		GL11.glDisable(2929);
		GL11.glDepthMask(false);
		GL11.glBlendFunc(770, 771);
		GL11.glColor4f(1.0F, 1.0F, 1.0F, f);
		GL11.glBindTexture(3553, this.minecraft.textureManager.getTextureId("/terrain.png"));
		float f4 = Block.NETHER_PORTAL.textureId % 16 / 16.0F;
		float g = Block.NETHER_PORTAL.textureId / 16 / 16.0F;
		float h = (Block.NETHER_PORTAL.textureId % 16 + 1) / 16.0F;
		float i7 = (Block.NETHER_PORTAL.textureId / 16 + 1) / 16.0F;
		Tessellator tessellator = Tessellator.INSTANCE;
		tessellator.startQuads();
		tessellator.vertex(0.0, j, -90.0, f4, i7);
		tessellator.vertex(i, j, -90.0, h, i7);
		tessellator.vertex(i, 0.0, -90.0, h, g);
		tessellator.vertex(0.0, 0.0, -90.0, f4, g);
		tessellator.draw();
		GL11.glDepthMask(true);
		GL11.glEnable(2929);
		GL11.glEnable(3008);
		GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
	}

	private void renderHotbarItem(int slot, int x, int y, float f) {
		ItemStack itemStack = this.minecraft.player.inventory.main[slot];
		if (itemStack != null) {
			float f6 = itemStack.bobbingAnimationTime - f;
			if (f6 > 0.0F) {
				GL11.glPushMatrix();
				float g = 1.0F + f6 / 5.0F;
				GL11.glTranslatef(x + 8, y + 12, 0.0F);
				GL11.glScalef(1.0F / g, (g + 1.0F) / 2.0F, 1.0F);
				GL11.glTranslatef(-(x + 8), -(y + 12), 0.0F);
			}

			ITEM_RENDERER.renderGuiItem(this.minecraft.textRenderer, this.minecraft.textureManager, itemStack, x, y);
			if (f6 > 0.0F) {
				GL11.glPopMatrix();
			}

			ITEM_RENDERER.renderGuiItemDecoration(this.minecraft.textRenderer, this.minecraft.textureManager, itemStack, x, y);
		}
	}

	public void tick() {
		if (this.overlayRemaining > 0) {
			this.overlayRemaining--;
		}

		this.ticks++;

		for (int i = 0; i < this.messages.size(); i++) {
			this.messages.get(i).age++;
		}
	}

	public void clearChat() {
		this.messages.clear();
	}

	public void addChatMessage(String message) {
		while (this.minecraft.textRenderer.getWidth(message) > 320) {
			int i = 1;

			while (i < message.length() && this.minecraft.textRenderer.getWidth(message.substring(0, i + 1)) <= 320) {
				i++;
			}

			this.addChatMessage(message.substring(0, i));
			message = message.substring(i);
		}

		this.messages.add(0, new ChatHudLine(message));

		while (this.messages.size() > 50) {
			this.messages.remove(this.messages.size() - 1);
		}
	}

	public void setRecordPlayingOverlay(String record) {
		this.overlayMessage = "Now playing: " + record;
		this.overlayRemaining = 60;
		this.overlayTinted = true;
	}

	public void addTranslatedChatMessage(String text) {
		TranslationStorage translationStorage = TranslationStorage.getInstance();
		String string = translationStorage.get(text);
		this.addChatMessage(string);
	}
}
