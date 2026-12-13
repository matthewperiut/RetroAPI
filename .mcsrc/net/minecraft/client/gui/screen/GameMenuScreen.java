package net.minecraft.client.gui.screen;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.resource.language.I18n;
import net.minecraft.stat.Stats;
import net.minecraft.util.math.MathHelper;

@Environment(EnvType.CLIENT)
public class GameMenuScreen extends Screen {
	private int saveStep = 0;
	private int ticks = 0;

	@Override
	public void init() {
		this.saveStep = 0;
		this.buttons.clear();
		int i = -16;
		this.buttons.add(new ButtonWidget(1, this.width / 2 - 100, this.height / 4 + 120 + i, "Save and quit to title"));
		if (this.minecraft.isWorldRemote()) {
			this.buttons.get(0).text = "Disconnect";
		}

		this.buttons.add(new ButtonWidget(4, this.width / 2 - 100, this.height / 4 + 24 + i, "Back to game"));
		this.buttons.add(new ButtonWidget(0, this.width / 2 - 100, this.height / 4 + 96 + i, "Options..."));
		this.buttons.add(new ButtonWidget(5, this.width / 2 - 100, this.height / 4 + 48 + i, 98, 20, I18n.getTranslation("gui.achievements")));
		this.buttons.add(new ButtonWidget(6, this.width / 2 + 2, this.height / 4 + 48 + i, 98, 20, I18n.getTranslation("gui.stats")));
	}

	@Override
	protected void buttonClicked(ButtonWidget button) {
		if (button.id == 0) {
			this.minecraft.setScreen(new OptionsScreen(this, this.minecraft.options));
		}

		if (button.id == 1) {
			this.minecraft.stats.increment(Stats.LEAVE_GAME, 1);
			if (this.minecraft.isWorldRemote()) {
				this.minecraft.world.disconnect();
			}

			this.minecraft.setWorld(null);
			this.minecraft.setScreen(new TitleScreen());
		}

		if (button.id == 4) {
			this.minecraft.setScreen(null);
			this.minecraft.lockMouse();
		}

		if (button.id == 5) {
			this.minecraft.setScreen(new AchievementsScreen(this.minecraft.stats));
		}

		if (button.id == 6) {
			this.minecraft.setScreen(new StatsScreen(this, this.minecraft.stats));
		}
	}

	@Override
	public void tick() {
		super.tick();
		this.ticks++;
	}

	@Override
	public void render(int mouseX, int mouseY, float delta) {
		this.renderBackground();
		int i = !this.minecraft.world.attemptSaving(this.saveStep++) ? 1 : 0;
		if (i != 0 || this.ticks < 20) {
			float f = (this.ticks % 10 + delta) / 10.0F;
			f = MathHelper.sin(f * (float) Math.PI * 2.0F) * 0.2F + 0.8F;
			int j = (int)(255.0F * f);
			this.drawTextWithShadow(this.textRenderer, "Saving level..", 8, this.height - 16, j << 16 | j << 8 | j);
		}

		this.drawCenteredTextWithShadow(this.textRenderer, "Game menu", this.width / 2, 40, 16777215);
		super.render(mouseX, mouseY, delta);
	}
}
