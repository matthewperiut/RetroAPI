package com.periut.retrotweaks.feature.options;

import com.periut.retrotweaks.compat.Mods;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.option.KeyBinding;

import org.lwjgl.input.Keyboard;

import java.util.ArrayList;
import java.util.List;

/**
 * RetroTweaks' own client keybindings. From GameplayEssentials.
 *
 * <p>Held here rather than inline in a mixin so both {@code KeyBindingRegistryMixin} (which registers it into
 * {@code GameOptions.allKeys}) and the client interaction mixin that reads it see the same instance.
 */
@Environment(EnvType.CLIENT)
public final class ModKeyBindings {

	private ModKeyBindings() {}

	/**
	 * Dedicated key for "Disable Block Interactions With Keybind", independent of the sneak key.
	 * Defaults to Left Shift.
	 */
	public static final KeyBinding DISABLE_BLOCK_INTERACTIONS = new KeyBinding("No Interactions", Keyboard.KEY_LSHIFT);

	/** Hold to zoom the camera in. From UniTweaks' FOV slider feature. Defaults to H: C, its default there, is EE2's Extra Function. */
	public static final KeyBinding ZOOM = new KeyBinding("Zoom", Keyboard.KEY_H);

	/**
	 * Toggles the debug profiler graph on its own when "Debug Graph Needs Shift+F3" is off.
	 * From MojangFix. Defaults to Left Control.
	 */
	public static final KeyBinding DEBUG_GRAPH = new KeyBinding("Debug Graph", Keyboard.KEY_LCONTROL);

	/**
	 * The keys this install should actually put in {@code GameOptions.allKeys}, in order.
	 *
	 * <p>{@link #ZOOM} only drives the FOV-slider feature, which stands down wholesale when UniTweaks
	 * is installed, so it is left out there rather than sitting inert beside UniTweaks' own "Zoom".
	 * Keyed on mod PRESENCE rather than the config flag it forces off: the key list is built once
	 * when {@code GameOptions} is constructed, and the flag can change mid-session.
	 */
	public static List<KeyBinding> registered() {
		List<KeyBinding> keys = new ArrayList<>(3);
		keys.add(DISABLE_BLOCK_INTERACTIONS);
		if (!Mods.HAS_UNITWEAKS) keys.add(ZOOM);
		keys.add(DEBUG_GRAPH);
		return keys;
	}
}
