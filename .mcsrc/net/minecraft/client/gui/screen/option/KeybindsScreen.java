package net.minecraft.client.gui.screen.option;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.OptionButtonWidget;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.resource.language.TranslationStorage;

@Environment(EnvType.CLIENT)
public class KeybindsScreen extends Screen {
	private Screen parent;
	protected String title = "Controls";
	private GameOptions gameOptions;
	private int selectedKeyBinding = -1;

	public KeybindsScreen(Screen parent, GameOptions gameOptions) {
		this.parent = parent;
		this.gameOptions = gameOptions;
	}

	private int getControlsListX() {
		return this.width / 2 - 155;
	}

	@Override
	public void init() {
		TranslationStorage translationStorage = TranslationStorage.getInstance();
		int i = this.getControlsListX();

		for (int j = 0; j < this.gameOptions.allKeys.length; j++) {
			this.buttons.add(new OptionButtonWidget(j, i + j % 2 * 160, this.height / 6 + 24 * (j >> 1), 70, 20, this.gameOptions.getKeybindKey(j)));
		}

		this.buttons.add(new ButtonWidget(200, this.width / 2 - 100, this.height / 6 + 168, translationStorage.get("gui.done")));
		this.title = translationStorage.get("controls.title");
	}

	@Override
	protected void buttonClicked(ButtonWidget button) {
		for (int i = 0; i < this.gameOptions.allKeys.length; i++) {
			this.buttons.get(i).text = this.gameOptions.getKeybindKey(i);
		}

		if (button.id == 200) {
			this.minecraft.setScreen(this.parent);
		} else {
			this.selectedKeyBinding = button.id;
			button.text = "> " + this.gameOptions.getKeybindKey(button.id) + " <";
		}
	}

	@Override
	protected void keyPressed(char character, int keyCode) {
		if (this.selectedKeyBinding >= 0) {
			this.gameOptions.setKeybindKey(this.selectedKeyBinding, keyCode);
			this.buttons.get(this.selectedKeyBinding).text = this.gameOptions.getKeybindKey(this.selectedKeyBinding);
			this.selectedKeyBinding = -1;
		} else {
			super.keyPressed((char)character, keyCode);
		}
	}

	@Override
	public void render(int mouseX, int mouseY, float delta) {
		this.renderBackground();
		this.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 20, 16777215);
		int i = this.getControlsListX();

		for (int j = 0; j < this.gameOptions.allKeys.length; j++) {
			this.drawTextWithShadow(this.textRenderer, this.gameOptions.getKeybindName(j), i + j % 2 * 160 + 70 + 6, this.height / 6 + 24 * (j >> 1) + 7, -1);
		}

		super.render(mouseX, mouseY, delta);
	}
}
