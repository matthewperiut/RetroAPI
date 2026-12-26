package com.periut.retronetwork.warm.client;

import com.periut.retronetwork.predict.RetroPrediction;
import com.periut.retronetwork.predict.client.BlockPredictions;
import com.periut.retronetwork.predict.client.ScreenPredictions;
import com.periut.retronetwork.warm.RetroWarm;
import com.periut.retronetwork.warm.WarmConfig;
import com.periut.retronetwork.warm.WarmWire;
import com.periut.retrotweaks.mixin.screen.SlotAccessor;

import net.minecraft.block.Block;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.DispenserBlock;
import net.minecraft.block.FurnaceBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.DispenserBlockEntity;
import net.minecraft.block.entity.FurnaceBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.DispenserScreen;
import net.minecraft.client.gui.screen.ingame.DoubleChestScreen;
import net.minecraft.client.gui.screen.ingame.FurnaceScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

/**
 * Opening a container from the warm cache (design 1.4) and ticking the open machine's model (design 2).
 * Client main thread.
 */
public final class WarmOpen {

	private WarmOpen() {}

	/** Bench hook: the last screen opened or filled from the cache, and the client time it happened. */
	public static volatile String lastOpened;
	public static volatile long lastOpenedNanos;

	private static void opened(String what) {
		lastOpened = what;
		lastOpenedNanos = System.nanoTime();
		if (WarmConfig.log()) RetroWarm.LOGGER.info("[RWARM] opened " + what + " from the cache");
	}

	private static Minecraft minecraft() {
		return net.fabricmc.loader.api.FabricLoader.getInstance().getGameInstance() instanceof Minecraft mc ? mc : null;
	}

	/** After the block's client {@code onUse} returned true on a multiplayer client. */
	public static void afterUse(World world, int x, int y, int z, PlayerEntity player) {
		if (!WarmConfig.on(WarmConfig.CLIENT.enabled) || !WarmConfig.on(WarmConfig.CLIENT.openFromCache)) return;
		Minecraft mc = minecraft();
		if (mc == null || mc.player != player) return;
		int id = world.getBlockId(x, y, z);
		Block block = id > 0 ? Block.BLOCKS[id] : null;
		if (block == null) return;
		try {
			if (mc.currentScreen instanceof DoubleChestScreen chest && ScreenPredictions.blocksInput(chest)
					&& block.getClass() == ChestBlock.class) {
				fillChest(world, x, y, z, id, ((HandledScreen) chest).handler);
				return;
			}
			if (mc.currentScreen != null) return;
			WarmCache.Entry e = WarmCache.get(x, y, z);
			// Same class, not same id: a furnace changes block id when it lights or goes out.
			Block cached = e == null || e.blockId <= 0 || e.blockId >= Block.BLOCKS.length ? null : Block.BLOCKS[e.blockId];
			if (cached == null || cached.getClass() != block.getClass()) {
				if (WarmConfig.log()) RetroWarm.LOGGER.info("[RWARM] no cache entry for " + x + " " + y + " " + z + (e == null ? "" : " (block " + e.blockId + " cached, " + id + " now)"));
				return;
			}
			if (block instanceof FurnaceBlock) {
				FurnaceBlockEntity f = new FurnaceBlockEntity();
				load(f, e);
				if (ScreenPredictions.openPrepared(player, new FurnaceScreen(player.inventory, f), "furnace")) opened("furnace");
			} else if (block instanceof DispenserBlock) {
				DispenserBlockEntity d = new DispenserBlockEntity();
				load(d, e);
				if (ScreenPredictions.openPrepared(player, new DispenserScreen(player.inventory, d), "dispenser")) opened("dispenser");
			} else if (!e.gui.isEmpty() && !player.isSneaking()
					&& !BlockPredictions.pending(x, y, z) // else the click just changed this block: a wrench, not an open
					&& RetroPrediction.openScreen(player, e.gui)) {
				ScreenPredictions.askServer();
				Screen screen = mc.currentScreen;
				if (screen instanceof HandledScreen hs) {
					Inventory inv = machineInventory(hs.handler, player);
					if (inv != null) load(inv, e);
				}
				BiConsumer<Object, int[]> hook = RetroWarm.openHook(e.gui);
				if (hook != null) hook.accept(screen, new int[] {x, y, z});
				opened(e.gui);
			}
		} catch (RuntimeException ex) {
			RetroWarm.LOGGER.warn("[RWARM] could not open " + x + " " + y + " " + z + " from the cache", ex);
		}
	}

	/** The container's own inventory: the first slot not backed by the player's inventory. */
	public static Inventory machineInventory(ScreenHandler handler, PlayerEntity player) {
		for (Slot slot : handler.slots) {
			Inventory inv = ((SlotAccessor) slot).retrotweaks$getInventory();
			if (inv != player.inventory) return inv;
		}
		return null;
	}

	/** Cached slots into a client copy, then (predictor classes) its state and the catch-up simulation. */
	private static void load(Inventory inv, WarmCache.Entry e) {
		ItemStack[] slots = WarmWire.slots(e.nbt);
		for (int i = 0; i < Math.min(inv.size(), slots.length); i++) inv.setStack(i, slots[i]);
		BiConsumer<Object, Boolean> predictor = RetroWarm.predictor(inv.getClass());
		if (predictor == null || !(inv instanceof BlockEntity be) || !e.nbt.contains("BE")) return;
		be.readNbt(e.nbt.getCompound("BE"));
		if (!WarmConfig.on(WarmConfig.CLIENT.simulate)) return;
		int ticks = Math.min(1200, Math.max(0, WarmClient.tick - e.received));
		for (int i = 0; i < ticks; i++) predictor.accept(inv, Boolean.TRUE);
	}

	/** Vanilla's order of the two halves (ChestBlock.onUse); both must be cached. */
	private static void fillChest(World world, int x, int y, int z, int chestId, ScreenHandler handler) {
		List<WarmCache.Entry> halves = new ArrayList<>(2);
		WarmCache.Entry self = WarmCache.get(x, y, z);
		if (self == null || self.blockId != chestId) return;
		halves.add(self);
		int[][] before = {{x - 1, y, z}, {x, y, z - 1}};
		int[][] after = {{x + 1, y, z}, {x, y, z + 1}};
		for (int i = 0; i < 2; i++) {
			int[] b = before[i], a = after[i];
			if (world.getBlockId(b[0], b[1], b[2]) == chestId) {
				WarmCache.Entry e = WarmCache.get(b[0], b[1], b[2]);
				if (e == null) return;
				halves.add(0, e);
			}
			if (world.getBlockId(a[0], a[1], a[2]) == chestId) {
				WarmCache.Entry e = WarmCache.get(a[0], a[1], a[2]);
				if (e == null) return;
				halves.add(e);
			}
		}
		int slot = 0;
		for (WarmCache.Entry e : halves) {
			ItemStack[] stacks = WarmWire.slots(e.nbt);
			for (int i = 0; i < 27; i++, slot++) {
				if (slot >= handler.slots.size()) return;
				handler.slots.get(slot).setStack(i < stacks.length ? stacks[i] : null);
			}
		}
		opened(halves.size() > 1 ? "large chest" : "chest");
	}

	/** Each client tick: the open machine's model advances between the server's property updates. */
	static void tickOpen(Minecraft mc) {
		if (!WarmConfig.on(WarmConfig.CLIENT.simulate) || mc.player == null || mc.world == null || !mc.world.isRemote) return;
		if (!(mc.currentScreen instanceof HandledScreen hs)) return;
		Inventory inv = machineInventory(hs.handler, mc.player);
		if (inv == null) return;
		BiConsumer<Object, Boolean> predictor = RetroWarm.predictor(inv.getClass());
		if (predictor == null) return;
		try {
			predictor.accept(inv, Boolean.FALSE);
		} catch (RuntimeException ex) {
			// A model that needs the world it does not have: leave the screen to the server's updates.
		}
	}

	/** Furnace cook time from the server: keep a local value at most Tolerance ticks ahead (latency). */
	public static boolean keepLocalCook(int local, int server) {
		Minecraft mc = minecraft();
		if (!WarmConfig.on(WarmConfig.CLIENT.simulate) || mc == null || mc.world == null || !mc.world.isRemote) return false;
		int ahead = local - server;
		return ahead > 0 && ahead <= WarmConfig.val(WarmConfig.CLIENT.toleranceTicks, 2);
	}
}
