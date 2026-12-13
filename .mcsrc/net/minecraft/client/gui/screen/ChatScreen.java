package net.minecraft.client.gui.screen;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.CharacterUtils;
import org.lwjgl.input.Keyboard;

@Environment(EnvType.CLIENT)
public class ChatScreen extends Screen {
	protected String text = "";
	private int focusedTicks = 0;
	private static final String VALID_CHARACTERS = CharacterUtils.VALID_CHARACTERS;

	@Override
	public void init() {
		Keyboard.enableRepeatEvents(true);
	}

	@Override
	public void removed() {
		Keyboard.enableRepeatEvents(false);
	}

	@Override
	public void tick() {
		this.focusedTicks++;
	}

	@Override
	protected void keyPressed(char character, int keyCode) {
		if (keyCode == 1) {
			this.minecraft.setScreen(null);
		} else if (keyCode == 28) {
			String string3 = this.text.trim();
			if (string3.length() > 0) {
				String string4 = this.text.trim();
				if (!this.minecraft.isCommand(string4)) {
					this.minecraft.player.sendChatMessage(string4);
				}
			}

			this.minecraft.setScreen(null);
		} else {
			if (keyCode == 14 && this.text.length() > 0) {
				this.text = this.text.substring(0, this.text.length() - 1);
			}

			if (VALID_CHARACTERS.indexOf(character) >= 0 && this.text.length() < 100) {
				this.text = this.text + character;
			}
		}
	}

	@Override
	public void render(int mouseX, int mouseY, float delta) {
		this.fill(2, this.height - 14, this.width - 2, this.height - 2, Integer.MIN_VALUE);
		this.drawTextWithShadow(this.textRenderer, "> " + this.text + (this.focusedTicks / 6 % 2 == 0 ? "_" : ""), 4, this.height - 12, 14737632);
		super.render(mouseX, mouseY, delta);
	}

	@Override
	protected void mouseClicked(int mouseX, int mouseY, int button) {
		if (button == 0) {
			if (this.minecraft.inGameHud.selectedName != null) {
				if (this.text.length() > 0 && !this.text.endsWith(" ")) {
					this.text = this.text + " ";
				}

				this.text = this.text + this.minecraft.inGameHud.selectedName;
				int i = 100;
				if (this.text.length() > i) {
					this.text = this.text.substring(0, i);
				}
			} else {
				super.mouseClicked(mouseX, mouseY, button);
			}
		}
	}
}
