package com.periut.retroapi.gui.client;

import net.ornithemc.osl.core.api.util.NamespacedIdentifier;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Client registry of container-GUI handlers, keyed by the same identifier passed to
 * {@link com.periut.retroapi.gui.RetroGuis#openGUI}. Register from {@code client-init}:
 *
 * <pre>{@code
 * RetroGuiRegistry.register(id("freezer"), new RetroGuiHandler(
 *     (player, inv) -> new GuiFreezer(player.inventory, (BlockEntityFreezer) inv),
 *     BlockEntityFreezer::new));
 * }</pre>
 */
public final class RetroGuiRegistry {
	private static final Map<String, RetroGuiHandler> HANDLERS = new HashMap<>();

	private static final Set<String> TARGETED = new HashSet<>();

	private RetroGuiRegistry() {}

	public static void register(NamespacedIdentifier id, RetroGuiHandler handler) {
		HANDLERS.put(id.toString(), handler);
		TARGETED.remove(id.toString());
	}

	/**
	 * As {@link #register}, but on a server the screen is given the client's own block entity or entity that the
	 * server opened the container on, which automatic sync keeps current: for screens that read progress, fuel and
	 * the like from it. The handler's inventory factory is used only when there is none.
	 */
	public static void registerForTarget(NamespacedIdentifier id, RetroGuiHandler handler) {
		HANDLERS.put(id.toString(), handler);
		TARGETED.add(id.toString());
	}

	public static boolean usesTarget(String id) {
		return TARGETED.contains(id);
	}

	public static RetroGuiHandler get(String id) {
		return HANDLERS.get(id);
	}
}
