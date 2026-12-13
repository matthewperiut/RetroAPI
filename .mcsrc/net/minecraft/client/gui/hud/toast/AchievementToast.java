package net.minecraft.client.gui.hud.toast;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.achievement.Achievement;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.client.render.platform.Lighting;
import net.minecraft.client.resource.language.I18n;
import net.minecraft.client.util.ScreenScaler;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public class AchievementToast extends DrawContext {
	private Minecraft client;
	private int width;
	private int height;
	private String title;
	private String description;
	private Achievement achievement;
	private long startTime;
	private ItemRenderer itemRenderer;
	private boolean tutorial;

	public AchievementToast(Minecraft client) {
		this.client = client;
		this.itemRenderer = new ItemRenderer();
	}

	public void set(Achievement achievement) {
		this.title = I18n.getTranslation("achievement.get");
		this.description = achievement.stringId;
		this.startTime = System.currentTimeMillis();
		this.achievement = achievement;
		this.tutorial = false;
	}

	public void setTutorial(Achievement achievement) {
		this.title = achievement.stringId;
		this.description = achievement.getTranslatedDescription();
		this.startTime = System.currentTimeMillis() - 2500L;
		this.achievement = achievement;
		this.tutorial = true;
	}

	private void render() {
		GL11.glViewport(0, 0, this.client.displayWidth, this.client.displayHeight);
		GL11.glMatrixMode(5889);
		GL11.glLoadIdentity();
		GL11.glMatrixMode(5888);
		GL11.glLoadIdentity();
		this.width = this.client.displayWidth;
		this.height = this.client.displayHeight;
		ScreenScaler screenScaler = new ScreenScaler(this.client.options, this.client.displayWidth, this.client.displayHeight);
		this.width = screenScaler.getScaledWidth();
		this.height = screenScaler.getScaledHeight();
		GL11.glClear(256);
		GL11.glMatrixMode(5889);
		GL11.glLoadIdentity();
		GL11.glOrtho(0.0, this.width, this.height, 0.0, 1000.0, 3000.0);
		GL11.glMatrixMode(5888);
		GL11.glLoadIdentity();
		GL11.glTranslatef(0.0F, 0.0F, -2000.0F);
	}

	public void tick() {
		if (Minecraft.failedSessionCheckTime > 0L) {
			GL11.glDisable(2929);
			GL11.glDepthMask(false);
			Lighting.turnOff();
			this.render();
			String string1 = "Minecraft Beta 1.7.3   Unlicensed Copy :(";
			String string3 = "(Or logged in from another location)";
			String string4 = "Purchase at minecraft.net";
			this.client.textRenderer.drawWithShadow(string1, 2, 2, 16777215);
			this.client.textRenderer.drawWithShadow(string3, 2, 11, 16777215);
			this.client.textRenderer.drawWithShadow(string4, 2, 20, 16777215);
			GL11.glDepthMask(true);
			GL11.glEnable(2929);
		}

		if (this.achievement != null && this.startTime != 0L) {
			double d = (System.currentTimeMillis() - this.startTime) / 3000.0;
			if (this.tutorial || this.tutorial || !(d < 0.0) && !(d > 1.0)) {
				this.render();
				GL11.glDisable(2929);
				GL11.glDepthMask(false);
				double e = d * 2.0;
				if (e > 1.0) {
					e = 2.0 - e;
				}

				e *= 4.0;
				e = 1.0 - e;
				if (e < 0.0) {
					e = 0.0;
				}

				e *= e;
				e *= e;
				int i = this.width - 160;
				int j = 0 - (int)(e * 36.0);
				int k = this.client.textureManager.getTextureId("/achievement/bg.png");
				GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
				GL11.glEnable(3553);
				GL11.glBindTexture(3553, k);
				GL11.glDisable(2896);
				this.drawTexture(i, j, 96, 202, 160, 32);
				if (this.tutorial) {
					this.client.textRenderer.drawSplit(this.description, i + 30, j + 7, 120, -1);
				} else {
					this.client.textRenderer.draw(this.title, i + 30, j + 7, -256);
					this.client.textRenderer.draw(this.description, i + 30, j + 18, -1);
				}

				GL11.glPushMatrix();
				GL11.glRotatef(180.0F, 1.0F, 0.0F, 0.0F);
				Lighting.turnOn();
				GL11.glPopMatrix();
				GL11.glDisable(2896);
				GL11.glEnable(32826);
				GL11.glEnable(2903);
				GL11.glEnable(2896);
				this.itemRenderer.renderGuiItem(this.client.textRenderer, this.client.textureManager, this.achievement.icon, i + 8, j + 8);
				GL11.glDisable(2896);
				GL11.glDepthMask(true);
				GL11.glEnable(2929);
			} else {
				this.startTime = 0L;
			}
		}
	}
}
