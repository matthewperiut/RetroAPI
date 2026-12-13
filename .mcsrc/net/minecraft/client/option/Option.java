package net.minecraft.client.option;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public enum Option {
	MUSIC("options.music", true, false),
	SOUND("options.sound", true, false),
	INVERT_MOUSE("options.invertMouse", false, true),
	SENSITIVITY("options.sensitivity", true, false),
	RENDER_DISTANCE("options.renderDistance", false, false),
	VIEW_BOBBING("options.viewBobbing", false, true),
	ANAGLYPH("options.anaglyph", false, true),
	ADVANCED_OPENGL("options.advancedOpengl", false, true),
	FRAMERATE_LIMIT("options.framerateLimit", false, false),
	DIFFICULTY("options.difficulty", false, false),
	GRAPHICS("options.graphics", false, false),
	AMBIENT_OCCLUSION("options.ao", false, true),
	GUI_SCALE("options.guiScale", false, false);

	private final boolean slider;
	private final boolean toggle;
	private final String key;

	public static Option getById(int id) {
		for (Option option : values()) {
			if (option.getId() == id) {
				return option;
			}
		}

		return null;
	}

	Option(String key, boolean slider, boolean toggle) {
		this.key = key;
		this.slider = (boolean)slider;
		this.toggle = (boolean)toggle;
	}

	public boolean isSlider() {
		return this.slider;
	}

	public boolean isToggle() {
		return this.toggle;
	}

	public int getId() {
		return this.ordinal();
	}

	public String getKey() {
		return this.key;
	}
}
