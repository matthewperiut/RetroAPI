package net.minecraft.client.gui.screen;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.resource.language.TranslationStorage;

@Environment(EnvType.CLIENT)
public class DisconnectedScreen extends Screen {
	private String title;
	private String reason;

	public DisconnectedScreen(String title, String reason, Object... args) {
		TranslationStorage translationStorage = TranslationStorage.getInstance();
		this.title = translationStorage.get(title);
		if (args != null) {
			this.reason = translationStorage.get(reason, args);
		} else {
			this.reason = translationStorage.get(reason);
		}
	}

	@Override
	public void tick() {
	}

	@Override
	protected void keyPressed(char character, int keyCode) {
	}

	@Override
	public void init() {
		TranslationStorage translationStorage = TranslationStorage.getInstance();
		this.buttons.clear();
		this.buttons.add(new ButtonWidget(0, this.width / 2 - 100, this.height / 4 + 120 + 12, translationStorage.get("gui.toMenu")));
	}

	@Override
	protected void buttonClicked(ButtonWidget button) {
		if (button.id == 0) {
			this.minecraft.setScreen(new TitleScreen());
		}
	}

	@Override
	public void render(int mouseX, int mouseY, float delta) {
		this.renderBackground();
		this.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, this.height / 2 - 50, 16777215);
		this.drawCenteredTextWithShadow(this.textRenderer, this.reason, this.width / 2, this.height / 2 - 10, 16777215);
		super.render(mouseX, mouseY, delta);
	}
}
