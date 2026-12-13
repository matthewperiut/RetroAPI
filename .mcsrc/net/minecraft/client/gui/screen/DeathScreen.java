package net.minecraft.client.gui.screen;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.widget.ButtonWidget;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public class DeathScreen extends Screen {
	@Override
	public void init() {
		this.buttons.clear();
		this.buttons.add(new ButtonWidget(1, this.width / 2 - 100, this.height / 4 + 72, "Respawn"));
		this.buttons.add(new ButtonWidget(2, this.width / 2 - 100, this.height / 4 + 96, "Title menu"));
		if (this.minecraft.session == null) {
			this.buttons.get(1).active = false;
		}
	}

	@Override
	protected void keyPressed(char character, int keyCode) {
	}

	@Override
	protected void buttonClicked(ButtonWidget button) {
		if (button.id == 0) {
		}

		if (button.id == 1) {
			this.minecraft.player.respawn();
			this.minecraft.setScreen(null);
		}

		if (button.id == 2) {
			this.minecraft.setWorld(null);
			this.minecraft.setScreen(new TitleScreen());
		}
	}

	@Override
	public void render(int mouseX, int mouseY, float delta) {
		this.fillGradient(0, 0, this.width, this.height, 1615855616, -1602211792);
		GL11.glPushMatrix();
		GL11.glScalef(2.0F, 2.0F, 2.0F);
		this.drawCenteredTextWithShadow(this.textRenderer, "Game over!", this.width / 2 / 2, 30, 16777215);
		GL11.glPopMatrix();
		this.drawCenteredTextWithShadow(this.textRenderer, "Score: &e" + this.minecraft.player.getScore(), this.width / 2, 100, 16777215);
		super.render(mouseX, mouseY, delta);
	}

	@Override
	public boolean shouldPause() {
		return false;
	}
}
