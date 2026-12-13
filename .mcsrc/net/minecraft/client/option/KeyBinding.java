package net.minecraft.client.option;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.ornithemc.osl.keybinds.impl.keybind.KeyBindingExtensionImpl;

@Environment(EnvType.CLIENT)
public class KeyBinding implements KeyBindingExtensionImpl {
	public String translationKey;
	public int code;

	public KeyBinding(String translationKey, int code) {
		this.translationKey = translationKey;
		this.code = code;
	}
}
