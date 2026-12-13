package net.minecraft.client.gui.screen;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class FatalErrorScreen extends Screen {
	private String title;
	private String description;

	@Override
	public void init() {
	}

	@Override
	public void render(int mouseX, int mouseY, float delta) {
		this.fillGradient(0, 0, this.width, this.height, -12574688, -11530224);
		this.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 90, 16777215);
		this.drawCenteredTextWithShadow(this.textRenderer, this.description, this.width / 2, 110, 16777215);
		super.render(mouseX, mouseY, delta);
	}

	@Override
	protected void keyPressed(char character, int keyCode) {
	}
}
