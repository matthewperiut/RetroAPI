package net.minecraft.client.gui.screen;

import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.achievement.Achievement;
import net.minecraft.achievement.Achievements;
import net.minecraft.block.Block;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.OptionButtonWidget;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.client.render.platform.Lighting;
import net.minecraft.client.resource.language.I18n;
import net.minecraft.stat.PlayerStats;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public class AchievementsScreen extends Screen {
	private static final int MIN_COLUMN = Achievements.minColumn * 24 - 112;
	private static final int MIN_ROW = Achievements.minRow * 24 - 112;
	private static final int MAX_COLUMN = Achievements.maxColumn * 24 - 77;
	private static final int MAX_ROW = Achievements.maxRow * 24 - 77;
	protected int iconWidth = 256;
	protected int iconHeight = 202;
	protected int prevMouseX = 0;
	protected int prevMouseY = 0;
	protected double mouseX;
	protected double mouseY;
	protected double scaledMouseDx;
	protected double scaledMouseDy;
	protected double scrollX;
	protected double scrollY;
	private int scroll = 0;
	private PlayerStats stats;

	public AchievementsScreen(PlayerStats stats) {
		this.stats = stats;
		int i = 141;
		int j = 141;
		this.mouseX = this.scaledMouseDx = this.scrollX = Achievements.OPEN_INVENTORY.column * 24 - i / 2 - 12;
		this.mouseY = this.scaledMouseDy = this.scrollY = Achievements.OPEN_INVENTORY.row * 24 - j / 2;
	}

	@Override
	public void init() {
		this.buttons.clear();
		this.buttons.add(new OptionButtonWidget(1, this.width / 2 + 24, this.height / 2 + 74, 80, 20, I18n.getTranslation("gui.done")));
	}

	@Override
	protected void buttonClicked(ButtonWidget button) {
		if (button.id == 1) {
			this.minecraft.setScreen(null);
			this.minecraft.lockMouse();
		}

		super.buttonClicked(button);
	}

	@Override
	protected void keyPressed(char character, int keyCode) {
		if (keyCode == this.minecraft.options.inventoryKey.code) {
			this.minecraft.setScreen(null);
			this.minecraft.lockMouse();
		} else {
			super.keyPressed((char)character, keyCode);
		}
	}

	@Override
	public void render(int mouseX, int mouseY, float delta) {
		if (Mouse.isButtonDown(0)) {
			int i = (this.width - this.iconWidth) / 2;
			int j = (this.height - this.iconHeight) / 2;
			int k = i + 8;
			int l = j + 17;
			if ((this.scroll == 0 || this.scroll == 1) && mouseX >= k && mouseX < k + 224 && mouseY >= l && mouseY < l + 155) {
				if (this.scroll == 0) {
					this.scroll = 1;
				} else {
					this.scaledMouseDx = this.scaledMouseDx - (mouseX - this.prevMouseX);
					this.scaledMouseDy = this.scaledMouseDy - (mouseY - this.prevMouseY);
					this.scrollX = this.mouseX = this.scaledMouseDx;
					this.scrollY = this.mouseY = this.scaledMouseDy;
				}

				this.prevMouseX = mouseX;
				this.prevMouseY = mouseY;
			}

			if (this.scrollX < MIN_COLUMN) {
				this.scrollX = MIN_COLUMN;
			}

			if (this.scrollY < MIN_ROW) {
				this.scrollY = MIN_ROW;
			}

			if (this.scrollX >= MAX_COLUMN) {
				this.scrollX = MAX_COLUMN - 1;
			}

			if (this.scrollY >= MAX_ROW) {
				this.scrollY = MAX_ROW - 1;
			}
		} else {
			this.scroll = 0;
		}

		this.renderBackground();
		this.renderIcons(mouseX, mouseY, delta);
		GL11.glDisable(2896);
		GL11.glDisable(2929);
		this.setTitle();
		GL11.glEnable(2896);
		GL11.glEnable(2929);
	}

	@Override
	public void tick() {
		this.mouseX = this.scaledMouseDx;
		this.mouseY = this.scaledMouseDy;
		double d = this.scrollX - this.scaledMouseDx;
		double e = this.scrollY - this.scaledMouseDy;
		if (d * d + e * e < 4.0) {
			this.scaledMouseDx += d;
			this.scaledMouseDy += e;
		} else {
			this.scaledMouseDx += d * 0.85;
			this.scaledMouseDy += e * 0.85;
		}
	}

	protected void setTitle() {
		int i = (this.width - this.iconWidth) / 2;
		int j = (this.height - this.iconHeight) / 2;
		this.textRenderer.draw("Achievements", i + 15, j + 5, 4210752);
	}

	protected void renderIcons(int mouseX, int mouseY, float tickDelta) {
		int i4 = MathHelper.floor(this.mouseX + (this.scaledMouseDx - this.mouseX) * tickDelta);
		int j5 = MathHelper.floor(this.mouseY + (this.scaledMouseDy - this.mouseY) * tickDelta);
		if (i4 < MIN_COLUMN) {
			i4 = MIN_COLUMN;
		}

		if (j5 < MIN_ROW) {
			j5 = MIN_ROW;
		}

		if (i4 >= MAX_COLUMN) {
			i4 = MAX_COLUMN - 1;
		}

		if (j5 >= MAX_ROW) {
			j5 = MAX_ROW - 1;
		}

		int k = this.minecraft.textureManager.getTextureId("/terrain.png");
		int l = this.minecraft.textureManager.getTextureId("/achievement/bg.png");
		int m = (this.width - this.iconWidth) / 2;
		int n = (this.height - this.iconHeight) / 2;
		int o = m + 16;
		int p = n + 17;
		this.zOffset = 0.0F;
		GL11.glDepthFunc(518);
		GL11.glPushMatrix();
		GL11.glTranslatef(0.0F, 0.0F, -200.0F);
		GL11.glEnable(3553);
		GL11.glDisable(2896);
		GL11.glEnable(32826);
		GL11.glEnable(2903);
		this.minecraft.textureManager.bindTexture(k);
		int q = i4 + 288 >> 4;
		int r = j5 + 288 >> 4;
		int s = (i4 + 288) % 16;
		int t = (j5 + 288) % 16;
		Random random = new Random();

		for (int ik = 0; ik * 16 - t < 155; ik++) {
			float j47 = 0.6F - (r + ik) / 25.0F * 0.3F;
			GL11.glColor4f(j47, j47, j47, 1.0F);

			for (int il = 0; il * 16 - s < 224; il++) {
				random.setSeed(1234 + q + il);
				random.nextInt();
				int im = random.nextInt(1 + r + ik) + (r + ik) / 2;
				int in = Block.SAND.textureId;
				if (im > 37 || r + ik == 35) {
					in = Block.BEDROCK.textureId;
				} else if (im == 22) {
					if (random.nextInt(2) == 0) {
						in = Block.DIAMOND_ORE.textureId;
					} else {
						in = Block.REDSTONE_ORE.textureId;
					}
				} else if (im == 10) {
					in = Block.IRON_ORE.textureId;
				} else if (im == 8) {
					in = Block.COAL_ORE.textureId;
				} else if (im > 4) {
					in = Block.STONE.textureId;
				} else if (im > 0) {
					in = Block.DIRT.textureId;
				}

				this.drawTexture(o + il * 16 - s, p + ik * 16 - t, in % 16 << 4, in >> 4 << 4, 16, 16);
			}
		}

		GL11.glEnable(2929);
		GL11.glDepthFunc(515);
		GL11.glDisable(3553);

		for (int var27 = 0; var27 < Achievements.ACHIEVEMENTS.size(); var27++) {
			Achievement achievement16 = Achievements.ACHIEVEMENTS.get(var27);
			if (achievement16.parent != null) {
				s = achievement16.column * 24 - i4 + 11 + o;
				t = achievement16.row * 24 - j5 + 11 + p;
				int u = achievement16.parent.column * 24 - i4 + 11 + o;
				int w = achievement16.parent.row * 24 - j5 + 11 + p;
				int z = 0;
				int c = this.stats.hasAchievement(achievement16);
				int g39 = this.stats.hasParentAchievement(achievement16);
				int ii = Math.sin(System.currentTimeMillis() % 600L / 600.0 * Math.PI * 2.0) > 0.6 ? 255 : 130;
				if (c != 0) {
					z = -9408400;
				} else if (g39 != 0) {
					z = 65280 + (ii << 24);
				} else {
					z = -16777216;
				}

				this.drawHorizontalLine(s, u, t, z);
				this.drawVerticalLine(u, t, w, z);
			}
		}

		q = null;
		ItemRenderer itemRenderer = new ItemRenderer();
		GL11.glPushMatrix();
		GL11.glRotatef(180.0F, 1.0F, 0.0F, 0.0F);
		Lighting.turnOn();
		GL11.glPopMatrix();
		GL11.glDisable(2896);
		GL11.glEnable(32826);
		GL11.glEnable(2903);

		for (int var32 = 0; var32 < Achievements.ACHIEVEMENTS.size(); var32++) {
			Achievement achievement21 = Achievements.ACHIEVEMENTS.get(var32);
			int v = achievement21.column * 24 - i4;
			int x = achievement21.row * 24 - j5;
			if (v >= -24 && x >= -24 && v <= 224 && x <= 155) {
				if (this.stats.hasAchievement(achievement21)) {
					float f30 = 1.0F;
					GL11.glColor4f(f30, f30, f30, 1.0F);
				} else if (this.stats.hasParentAchievement(achievement21)) {
					float g31 = Math.sin(System.currentTimeMillis() % 600L / 600.0 * Math.PI * 2.0) < 0.6 ? 0.6F : 0.8F;
					GL11.glColor4f(g31, g31, g31, 1.0F);
				} else {
					float h32 = 0.3F;
					GL11.glColor4f(h32, h32, h32, 1.0F);
				}

				this.minecraft.textureManager.bindTexture(l);
				int a = o + v;
				int d = p + x;
				if (achievement21.isChallenge()) {
					this.drawTexture(a - 2, d - 2, 26, 202, 26, 26);
				} else {
					this.drawTexture(a - 2, d - 2, 0, 202, 26, 26);
				}

				if (!this.stats.hasParentAchievement(achievement21)) {
					float i40 = 0.1F;
					GL11.glColor4f(i40, i40, i40, 1.0F);
					itemRenderer.useCustomDisplayColor = false;
				}

				GL11.glEnable(2896);
				GL11.glEnable(2884);
				itemRenderer.renderGuiItem(this.minecraft.textRenderer, this.minecraft.textureManager, achievement21.icon, a + 3, d + 3);
				GL11.glDisable(2896);
				if (!this.stats.hasParentAchievement(achievement21)) {
					itemRenderer.useCustomDisplayColor = true;
				}

				GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
				if (mouseX >= o && mouseY >= p && mouseX < o + 224 && mouseY < p + 155 && mouseX >= a && mouseX <= a + 22 && mouseY >= d && mouseY <= d + 22) {
					q = (int)achievement21;
				}
			}
		}

		GL11.glDisable(2929);
		GL11.glEnable(3042);
		GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
		this.minecraft.textureManager.bindTexture(l);
		this.drawTexture(m, n, 0, 0, this.iconWidth, this.iconHeight);
		GL11.glPopMatrix();
		this.zOffset = 0.0F;
		GL11.glDepthFunc(515);
		GL11.glDisable(2929);
		GL11.glEnable(3553);
		super.render(mouseX, mouseY, tickDelta);
		if (q != null) {
			Achievement achievement19 = q;
			String string22 = achievement19.stringId;
			String string25 = achievement19.getTranslatedDescription();
			int y = mouseX + 12;
			int b = mouseY - 4;
			if (this.stats.hasParentAchievement(achievement19)) {
				int e = Math.max(this.textRenderer.getWidth(string22), 120);
				int h41 = this.textRenderer.splitAndGetHeight(string25, e);
				if (this.stats.hasAchievement(achievement19)) {
					h41 += 12;
				}

				this.fillGradient(y - 3, b - 3, y + e + 3, b + h41 + 3 + 12, -1073741824, -1073741824);
				this.textRenderer.drawSplit(string25, y, b + 12, e, -6250336);
				if (this.stats.hasAchievement(achievement19)) {
					this.textRenderer.drawWithShadow(I18n.getTranslation("achievement.taken"), y, b + h41 + 4, -7302913);
				}
			} else {
				int f38 = Math.max(this.textRenderer.getWidth(string22), 120);
				String string42 = I18n.getTranslation("achievement.requires", achievement19.parent.stringId);
				int ij = this.textRenderer.splitAndGetHeight(string42, f38);
				this.fillGradient(y - 3, b - 3, y + f38 + 3, b + ij + 12 + 3, -1073741824, -1073741824);
				this.textRenderer.drawSplit(string42, y, b + 12, f38, -9416624);
			}

			this.textRenderer
				.drawWithShadow(
					string22,
					y,
					b,
					this.stats.hasParentAchievement(achievement19) ? (achievement19.isChallenge() ? -128 : -1) : (achievement19.isChallenge() ? -8355776 : -8355712)
				);
		}

		GL11.glEnable(2929);
		GL11.glEnable(2896);
		Lighting.turnOff();
	}

	@Override
	public boolean shouldPause() {
		return true;
	}
}
