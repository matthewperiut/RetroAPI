package com.periut.retronetwork.predict.client;

import com.periut.retroapi.gui.client.RetroGuiHandler;
import com.periut.retroapi.gui.client.RetroGuiRegistry;
import com.periut.retronetwork.predict.PredictConfig;
import com.periut.retronetwork.predict.RetroPredict;
import com.periut.retronetwork.predict.debug.PredictBench;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.world.ClientWorld;
import net.minecraft.world.World;

/**
 * Container screens opened before the server's answer.
 *
 * <p>The client opens the same screen the server's open packet would (RetroAPI's {@code open_gui}, or vanilla's
 * chest window) at once. When the server's open arrives it builds a second screen of the same class; that
 * {@code setScreen} is skipped and the open screen keeps going, so the packet's window id lands on the screen
 * the player already sees ({@code currentScreenHandler} is still its handler). Until then the screen takes no
 * clicks or keys (a click carries the window id, and an early close would close the server's container before
 * it opened). If the server never opens one, the screen is closed again after {@link #TIMEOUT} ticks.
 */
public final class ScreenPredictions {

	private ScreenPredictions() {}

	private static final int TIMEOUT = 60;

	private static Screen pending;
	private static ScreenHandler pendingHandler;
	private static int born;
	private static String label;

	static void clear() {
		pending = null;
		pendingHandler = null;
	}

	private static Minecraft minecraft() {
		return FabricLoader.getInstance().getGameInstance() instanceof Minecraft mc ? mc : null;
	}

	private static boolean usable(Minecraft mc, PlayerEntity player) {
		return mc != null && PredictConfig.on(PredictConfig.PREDICT.localScreens) && player != null && player == mc.player
			&& player.world instanceof ClientWorld && mc.currentScreen == null && pending == null;
	}

	/** {@link com.periut.retronetwork.predict.RetroPrediction#openScreen}. */
	static boolean openRetroGui(PlayerEntity player, String guiId) {
		Minecraft mc = minecraft();
		if (!usable(mc, player)) return false;
		RetroGuiHandler handler = RetroGuiRegistry.get(guiId);
		if (handler == null) return false;
		Screen screen = handler.screenFactory().create(player, handler.inventoryFactory().create());
		mc.setScreen(screen);
		return track(mc, screen, guiId);
	}

	/**
	 * A vanilla chest on the multiplayer client, past the checks that let the server open it: the window the
	 * server's OpenScreen packet would create (its title and size) shown now.
	 */
	public static void openChest(World world, int x, int y, int z, PlayerEntity player, int chestId) {
		Minecraft mc = minecraft();
		if (!usable(mc, player)) return;
		boolean large = world.getBlockId(x - 1, y, z) == chestId || world.getBlockId(x + 1, y, z) == chestId
			|| world.getBlockId(x, y, z - 1) == chestId || world.getBlockId(x, y, z + 1) == chestId;
		String title;
		if (large) {
			title = "Large chest";
		} else {
			BlockEntity be = world.getBlockEntity(x, y, z);
			title = be instanceof Inventory inv ? inv.getName() : "Chest";
		}
		player.openChestScreen(new SimpleInventory(title, large ? 54 : 27));
		track(mc, mc.currentScreen, "chest");
	}

	/**
	 * A container screen built by the caller (warm inventories: a furnace or dispenser filled from the cache),
	 * shown now and handled like {@link #openChest}: the server's open of the same screen class is adopted.
	 */
	public static boolean openPrepared(PlayerEntity player, Screen screen, String what) {
		Minecraft mc = minecraft();
		if (!usable(mc, player)) return false;
		mc.setScreen(screen);
		return track(mc, screen, what);
	}

	private static boolean track(Minecraft mc, Screen screen, String what) {
		if (screen == null || mc.currentScreen != screen) return false;
		pending = screen;
		pendingHandler = mc.player.currentScreenHandler;
		born = PredictClient.tick;
		label = what;
		RetroPredict.log("screen " + what + " opened locally");
		if (PredictBench.ACTIVE) PredictBench.event("screen " + what + " visible (local)");
		return true;
	}

	/** Head of Minecraft.setScreen. True: skip this setScreen (the server's copy of the screen already shown). */
	public static boolean onSetScreen(Minecraft mc, Screen next) {
		if (pending == null) return false;
		Screen open = pending;
		if (mc.currentScreen != open) {
			clear();
			return false;
		}
		if (next != null && next.getClass() == open.getClass()) {
			// The server's open: keep ours, whose handler is the one the packet now numbers.
			mc.player.currentScreenHandler = pendingHandler;
			RetroPredict.log("screen " + label + " adopted the server's window after " + (PredictClient.tick - born) + "t");
			if (PredictBench.ACTIVE) PredictBench.event("screen " + label + " server open arrived (adopted)");
			clear();
			return true;
		}
		clear();
		return false;
	}

	/** Input to a screen still waiting for the server's window id is dropped. */
	public static boolean blocksInput(Screen screen) {
		return screen != null && screen == pending;
	}

	static void tick() {
		if (pending == null || PredictClient.tick - born <= TIMEOUT) return;
		Minecraft mc = minecraft();
		Screen open = pending;
		clear();
		if (mc != null && mc.currentScreen == open && mc.player != null) {
			mc.player.currentScreenHandler = mc.player.playerScreenHandler;
			mc.setScreen(null);
			RetroPredict.log("screen " + label + " timed out: the server never opened it");
		}
	}
}
