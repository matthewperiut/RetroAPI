package net.minecraft.client.gui.screen;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.resource.language.TranslationStorage;
import org.lwjgl.input.Keyboard;

@Environment(EnvType.CLIENT)
public class MultiplayerScreen extends Screen {
	private Screen parent;
	private TextFieldWidget serverField;

	public MultiplayerScreen(Screen parent) {
		this.parent = parent;
	}

	@Override
	public void tick() {
		this.serverField.tick();
	}

	@Override
	public void init() {
		TranslationStorage translationStorage = TranslationStorage.getInstance();
		Keyboard.enableRepeatEvents(true);
		this.buttons.clear();
		this.buttons.add(new ButtonWidget(0, this.width / 2 - 100, this.height / 4 + 96 + 12, translationStorage.get("multiplayer.connect")));
		this.buttons.add(new ButtonWidget(1, this.width / 2 - 100, this.height / 4 + 120 + 12, translationStorage.get("gui.cancel")));
		String string = this.minecraft.options.lastServer.replaceAll("_", ":");
		this.buttons.get(0).active = string.length() > 0;
		this.serverField = new TextFieldWidget(this, this.textRenderer, this.width / 2 - 100, this.height / 4 - 10 + 50 + 18, 200, 20, string);
		this.serverField.focused = true;
		this.serverField.setMaxLength(128);
	}

	@Override
	public void removed() {
		Keyboard.enableRepeatEvents(false);
	}

	@Override
	protected void buttonClicked(ButtonWidget button) {
		if (button.active) {
			if (button.id == 1) {
				this.minecraft.setScreen(this.parent);
			} else if (button.id == 0) {
				String string2 = this.serverField.getText().trim();
				this.minecraft.options.lastServer = string2.replaceAll(":", "_");
				this.minecraft.options.save();
				String[] strings = string2.split(":");
				if (string2.startsWith("[")) {
					int i = string2.indexOf("]");
					if (i > 0) {
						String string5 = string2.substring(1, i);
						String string6 = string2.substring(i + 1).trim();
						if (string6.startsWith(":") && string6.length() > 0) {
							string6 = string6.substring(1);
							strings = new String[]{string5, string6};
						} else {
							strings = new String[]{string5};
						}
					}
				}

				if (strings.length > 2) {
					strings = new String[]{string2};
				}

				this.minecraft.setScreen(new ConnectScreen(this.minecraft, strings[0], strings.length > 1 ? this.parseInt(strings[1], 25565) : 25565));
			}
		}
	}

	private int parseInt(String s, int defaultValue) {
		try {
			return Integer.parseInt(s.trim());
		} catch (Exception exception) {
			return defaultValue;
		}
	}

	@Override
	protected void keyPressed(char character, int keyCode) {
		this.serverField.keyPressed((char)character, keyCode);
		if (character == 13) {
			this.buttonClicked(this.buttons.get(0));
		}

		this.buttons.get(0).active = this.serverField.getText().length() > 0;
	}

	@Override
	protected void mouseClicked(int mouseX, int mouseY, int button) {
		super.mouseClicked(mouseX, mouseY, button);
		this.serverField.mouseClicked(mouseX, mouseY, button);
	}

	@Override
	public void render(int mouseX, int mouseY, float delta) {
		TranslationStorage translationStorage = TranslationStorage.getInstance();
		this.renderBackground();
		this.drawCenteredTextWithShadow(this.textRenderer, translationStorage.get("multiplayer.title"), this.width / 2, this.height / 4 - 60 + 20, 16777215);
		this.drawTextWithShadow(this.textRenderer, translationStorage.get("multiplayer.info1"), this.width / 2 - 140, this.height / 4 - 60 + 60 + 0, 10526880);
		this.drawTextWithShadow(this.textRenderer, translationStorage.get("multiplayer.info2"), this.width / 2 - 140, this.height / 4 - 60 + 60 + 9, 10526880);
		this.drawTextWithShadow(this.textRenderer, translationStorage.get("multiplayer.ipinfo"), this.width / 2 - 140, this.height / 4 - 60 + 60 + 36, 10526880);
		this.serverField.render();
		super.render(mouseX, mouseY, delta);
	}
}
