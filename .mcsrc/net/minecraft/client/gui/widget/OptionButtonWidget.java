package net.minecraft.client.gui.widget;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.option.Option;

@Environment(EnvType.CLIENT)
public class OptionButtonWidget extends ButtonWidget {
	private final Option option;

	public OptionButtonWidget(int i, int j, int k, String string) {
		this(i, j, k, null, string);
	}

	public OptionButtonWidget(int i, int j, int k, int l, int m, String string) {
		super(i, j, k, l, m, string);
		this.option = null;
	}

	public OptionButtonWidget(int id, int x, int y, Option option, String text) {
		super(id, x, y, 150, 20, text);
		this.option = option;
	}

	public Option getOption() {
		return this.option;
	}
}
