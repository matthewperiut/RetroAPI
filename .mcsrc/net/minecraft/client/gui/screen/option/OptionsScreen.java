package net.minecraft.client.gui.screen.option;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.OptionButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.Option;
import net.minecraft.client.resource.language.TranslationStorage;

@Environment(EnvType.CLIENT)
public class OptionsScreen extends Screen {
	private Screen parent;
	protected String title = "Options";
	private GameOptions options;
	private static Option[] RENDER_OPTIONS = new Option[]{Option.MUSIC, Option.SOUND, Option.INVERT_MOUSE, Option.SENSITIVITY, Option.DIFFICULTY};

	public OptionsScreen(Screen parent, GameOptions options) {
		this.parent = parent;
		this.options = options;
	}

	@Override
	public void init() {
		TranslationStorage translationStorage = TranslationStorage.getInstance();
		this.title = translationStorage.get("options.title");
		int i = 0;

		for (Option option : RENDER_OPTIONS) {
			if (!option.isSlider()) {
				this.buttons
					.add(new OptionButtonWidget(option.getId(), this.width / 2 - 155 + i % 2 * 160, this.height / 6 + 24 * (i >> 1), option, this.options.getString(option)));
			} else {
				this.buttons
					.add(
						new SliderWidget(
							option.getId(),
							this.width / 2 - 155 + i % 2 * 160,
							this.height / 6 + 24 * (i >> 1),
							option,
							this.options.getString(option),
							this.options.getFloat(option)
						)
					);
			}

			i++;
		}

		this.buttons.add(new ButtonWidget(101, this.width / 2 - 100, this.height / 6 + 96 + 12, translationStorage.get("options.video")));
		this.buttons.add(new ButtonWidget(100, this.width / 2 - 100, this.height / 6 + 120 + 12, translationStorage.get("options.controls")));
		this.buttons.add(new ButtonWidget(200, this.width / 2 - 100, this.height / 6 + 168, translationStorage.get("gui.done")));
	}

	@Override
	protected void buttonClicked(ButtonWidget button) {
		if (button.active) {
			if (button.id < 100 && button instanceof OptionButtonWidget) {
				this.options.setInt(((OptionButtonWidget)button).getOption(), 1);
				button.text = this.options.getString(Option.getById(button.id));
			}

			if (button.id == 101) {
				this.minecraft.options.save();
				this.minecraft.setScreen(new VideoOptionsScreen(this, this.options));
			}

			if (button.id == 100) {
				this.minecraft.options.save();
				this.minecraft.setScreen(new KeybindsScreen(this, this.options));
			}

			if (button.id == 200) {
				this.minecraft.options.save();
				this.minecraft.setScreen(this.parent);
			}
		}
	}

	@Override
	public void render(int mouseX, int mouseY, float delta) {
		this.renderBackground();
		this.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 20, 16777215);
		super.render(mouseX, mouseY, delta);
	}
}
