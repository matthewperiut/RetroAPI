package net.minecraft.client.gui.screen.ingame;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.achievement.Achievements;
import net.minecraft.client.gui.screen.AchievementsScreen;
import net.minecraft.client.gui.screen.StatsScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.render.platform.Lighting;
import net.minecraft.entity.player.PlayerEntity;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public class InventoryScreen extends HandledScreen {
	private float mouseX;
	private float mouseY;

	public InventoryScreen(PlayerEntity player) {
		super(player.playerScreenHandler);
		this.passEvents = true;
		player.increaseStat(Achievements.OPEN_INVENTORY, 1);
	}

	@Override
	public void init() {
		this.buttons.clear();
	}

	@Override
	protected void drawForeground() {
		this.textRenderer.draw("Crafting", 86, 16, 4210752);
	}

	@Override
	public void render(int mouseX, int mouseY, float delta) {
		super.render(mouseX, mouseY, delta);
		this.mouseX = mouseX;
		this.mouseY = mouseY;
	}

	@Override
	protected void drawBackground(float tickDelta) {
		int i2 = this.minecraft.textureManager.getTextureId("/gui/inventory.png");
		GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
		this.minecraft.textureManager.bindTexture(i2);
		int j3 = (this.width - this.backgroundWidth) / 2;
		int k4 = (this.height - this.backgroundHeight) / 2;
		this.drawTexture(j3, k4, 0, 0, this.backgroundWidth, this.backgroundHeight);
		GL11.glEnable(32826);
		GL11.glEnable(2903);
		GL11.glPushMatrix();
		GL11.glTranslatef(j3 + 51, k4 + 75, 50.0F);
		float f = 30.0F;
		GL11.glScalef(-f, f, f);
		GL11.glRotatef(180.0F, 0.0F, 0.0F, 1.0F);
		float g = this.minecraft.player.bodyYaw;
		float h = this.minecraft.player.yaw;
		float i8 = this.minecraft.player.pitch;
		float j9 = j3 + 51 - this.mouseX;
		float k10 = k4 + 75 - 50 - this.mouseY;
		GL11.glRotatef(135.0F, 0.0F, 1.0F, 0.0F);
		Lighting.turnOn();
		GL11.glRotatef(-135.0F, 0.0F, 1.0F, 0.0F);
		GL11.glRotatef(-((float)Math.atan(k10 / 40.0F)) * 20.0F, 1.0F, 0.0F, 0.0F);
		this.minecraft.player.bodyYaw = (float)Math.atan(j9 / 40.0F) * 20.0F;
		this.minecraft.player.yaw = (float)Math.atan(j9 / 40.0F) * 40.0F;
		this.minecraft.player.pitch = -((float)Math.atan(k10 / 40.0F)) * 20.0F;
		this.minecraft.player.minBrightness = 1.0F;
		GL11.glTranslatef(0.0F, this.minecraft.player.standingEyeHeight, 0.0F);
		EntityRenderDispatcher.INSTANCE.yaw = 180.0F;
		EntityRenderDispatcher.INSTANCE.render(this.minecraft.player, 0.0, 0.0, 0.0, 0.0F, 1.0F);
		this.minecraft.player.minBrightness = 0.0F;
		this.minecraft.player.bodyYaw = g;
		this.minecraft.player.yaw = h;
		this.minecraft.player.pitch = i8;
		GL11.glPopMatrix();
		Lighting.turnOff();
		GL11.glDisable(32826);
	}

	@Override
	protected void buttonClicked(ButtonWidget button) {
		if (button.id == 0) {
			this.minecraft.setScreen(new AchievementsScreen(this.minecraft.stats));
		}

		if (button.id == 1) {
			this.minecraft.setScreen(new StatsScreen(this, this.minecraft.stats));
		}
	}
}
