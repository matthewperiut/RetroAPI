package com.periut.retronetwork.warm.debug;

import com.periut.retroapi.event.ServerTick;
import com.periut.retronetwork.warm.RetroWarm;

import net.minecraft.block.Block;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.FurnaceBlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import java.util.Random;

/**
 * Server half of the warm inventory bench ({@code -Dretronetwork.warmbench.server=true}, with
 * {@code -Dretronetwork.warmbench.base=x,y,z}); inert otherwise. Builds the scene when a player comes near the base,
 * logs the test furnaces' true state every tick, and plays "another player / hopper": every 100 ticks one diamond
 * moves from the marker chest to the sink chest. Logs the total diamonds in the world's chests and every player's
 * inventory and cursor (must never change).
 */
public final class WarmBenchServer {

	private WarmBenchServer() {}

	public static final boolean ACTIVE = Boolean.getBoolean("retronetwork.warmbench.server");
	static final int[] BASE = WarmBenchScene.base();

	private static boolean built;
	private static final java.util.List<int[]> GRID = new java.util.ArrayList<>();
	private static final Random CHURN = new Random(7);
	private static int t;

	public static void install() {
		if (ACTIVE) ServerTick.EVENT.register(WarmBenchServer::tick);
	}

	private static void log(String s) {
		RetroWarm.LOGGER.info("[WBENCH] " + s);
	}

	static int[] at(int dx, int dy, int dz) {
		return new int[] {BASE[0] + dx, BASE[1] + dy, BASE[2] + dz};
	}

	private static void tick(World world) {
		if (world.dimension.id != 0) return;
		if (!built) {
			for (PlayerEntity p : world.players) {
				if (Math.abs(p.x - BASE[0]) < 8 && Math.abs(p.z - BASE[2]) < 8) {
					build(world);
					built = true;
				}
			}
			return;
		}
		t++;
		if (!awayBuilt && world.isPosLoaded(BASE[0] + 20, BASE[1], BASE[2])) {
			awayBuilt = true;
			buildAway(world);
			log("away platform built at t=" + t);
		}
		logFurnace(world, "F", WarmBenchScene.FURNACE);
		logFurnace(world, "F2", WarmBenchScene.FURNACE2);
		boolean churn = false;
		for (PlayerEntity p : world.players) churn |= p.inventory.selectedSlot == 8;
		if (churn) {
			for (int i = 0; i < 30 && !GRID.isEmpty(); i++) {
				Inventory inv = inv(world, GRID.get(CHURN.nextInt(GRID.size())));
				if (inv != null) inv.setStack(CHURN.nextInt(27), new ItemStack(Block.COBBLESTONE.id, 1 + CHURN.nextInt(64), 0));
			}
		}
		if (t % 100 == 0) {
			Inventory m = inv(world, WarmBenchScene.MARKER), s = inv(world, WarmBenchScene.SINK);
			if (m != null && s != null) {
				for (int i = 0; i < m.size(); i++) {
					ItemStack st = m.getStack(i);
					if (st != null && st.itemId == Item.DIAMOND.id) {
						ItemStack one = m.removeStack(i, 1);
						for (int j = 0; j < s.size(); j++) {
							ItemStack d = s.getStack(j);
							if (d == null) { s.setStack(j, one); break; }
							if (d.itemId == one.itemId && d.count < 64) { d.count++; break; }
						}
						m.markDirty();
						s.markDirty();
						break;
					}
				}
			}
		}
		if (t % 20 == 0) {
			int total = 0;
			for (Object o : world.blockEntities) {
				if (o instanceof Inventory inv) total += diamonds(inv);
			}
			for (PlayerEntity p : world.players) {
				total += diamonds(p.inventory);
				ItemStack cursor = p.inventory.getCursorStack();
				if (cursor != null && cursor.itemId == Item.DIAMOND.id) total += cursor.count;
			}
			StringBuilder who = new StringBuilder();
			for (PlayerEntity p : world.players) who.append(String.format(" %s@%.1f,%.1f,%.1f hp=%d", p.name, p.x, p.y, p.z, p.health));
			log("diamonds total=" + total + " marker=" + diamonds(inv(world, WarmBenchScene.MARKER)) + " sink=" + diamonds(inv(world, WarmBenchScene.SINK)) + who);
		}
	}

	private static int diamonds(Inventory inv) {
		if (inv == null) return 0;
		int n = 0;
		for (int i = 0; i < inv.size(); i++) {
			ItemStack s = inv.getStack(i);
			if (s != null && s.itemId == Item.DIAMOND.id) n += s.count;
		}
		return n;
	}

	private static Inventory inv(World world, int[] rel) {
		int[] p = at(rel[0], rel[1], rel[2]);
		BlockEntity be = world.getBlockEntity(p[0], p[1], p[2]);
		return be instanceof Inventory i ? i : null;
	}

	private static void logFurnace(World world, String name, int[] rel) {
		if (inv(world, rel) instanceof FurnaceBlockEntity f) {
			ItemStack out = f.getStack(2), in = f.getStack(0), fuel = f.getStack(1);
			log(String.format("S %s ms=%d cook=%d burn=%d in=%d fuel=%d out=%d", name, System.currentTimeMillis(), f.cookTime, f.burnTime,
				in == null ? 0 : in.count, fuel == null ? 0 : fuel.count, out == null ? 0 : out.count));
		}
	}

	private static void put(World world, int[] rel, int blockId) {
		int[] p = at(rel[0], rel[1], rel[2]);
		world.setBlock(p[0], p[1], p[2], blockId);
	}

	private static boolean awayBuilt;

	/** Where the client waits "away" (base + 20 x): something to stand on, or it falls (and dies). Its chunk may load after the scene is built. */
	private static void buildAway(World world) {
		for (int dx = 18; dx <= 22; dx++) {
			for (int dz = -2; dz <= 2; dz++) {
				world.setBlock(BASE[0] + dx, BASE[1] - 1, BASE[2] + dz, Block.STONE.id);
				for (int dy = 0; dy < 3; dy++) world.setBlock(BASE[0] + dx, BASE[1] + dy, BASE[2] + dz, 0);
			}
		}
	}

	private static void build(World world) {
		Random r = new Random(42);
		for (int dx = -9; dx <= 9; dx++) {
			for (int dz = -9; dz <= 9; dz++) {
				world.setBlock(BASE[0] + dx, BASE[1] - 1, BASE[2] + dz, Block.STONE.id);
				for (int dy = 0; dy < 4; dy++) world.setBlock(BASE[0] + dx, BASE[1] + dy, BASE[2] + dz, 0);
			}
		}
		int chests = 0;
		for (int dy : new int[] {0, 2}) {
			for (int dx = -6; dx <= 6; dx += 2) {
				for (int dz = -6; dz <= 6; dz += 2) {
					if (Math.abs(dx) <= 2 && Math.abs(dz) <= 2) continue; // room for the player and the test blocks
					int[] rel = {dx, dy, dz};
					put(world, rel, Block.CHEST.id);
					Inventory inv = inv(world, rel);
					if (inv == null) continue;
					int[] ids = {1, 3, 4, 5, 12, 13, 17, 20, 24, 35};
					for (int i = 0; i < 12; i++) inv.setStack(r.nextInt(27), new ItemStack(ids[r.nextInt(ids.length)], 1 + r.nextInt(64), 0));
					chests++;
					GRID.add(rel);
				}
			}
		}
		put(world, WarmBenchScene.DOUBLE_A, Block.CHEST.id);
		put(world, WarmBenchScene.DOUBLE_B, Block.CHEST.id);
		Inventory a = inv(world, WarmBenchScene.DOUBLE_A), b = inv(world, WarmBenchScene.DOUBLE_B);
		for (int i = 0; i < 27; i += 3) {
			a.setStack(i, new ItemStack(Item.COAL.id, i + 1, 0));
			b.setStack(i + 1, new ItemStack(Block.IRON_ORE.id, i + 2, 0));
		}
		put(world, WarmBenchScene.FURNACE, Block.FURNACE.id);
		Inventory f = inv(world, WarmBenchScene.FURNACE);
		f.setStack(0, new ItemStack(Block.IRON_ORE.id, 4, 0));
		f.setStack(1, new ItemStack(Item.COAL.id, 2, 0));
		put(world, WarmBenchScene.FURNACE2, Block.FURNACE.id);
		Inventory f2 = inv(world, WarmBenchScene.FURNACE2);
		f2.setStack(0, new ItemStack(Block.COBBLESTONE.id, 32, 0));
		f2.setStack(1, new ItemStack(Item.COAL.id, 8, 0));
		put(world, WarmBenchScene.DISPENSER, Block.DISPENSER.id);
		Inventory d = inv(world, WarmBenchScene.DISPENSER);
		d.setStack(4, new ItemStack(Item.ARROW.id, 33, 0));
		d.setStack(0, new ItemStack(Item.SNOWBALL.id, 7, 0));
		put(world, WarmBenchScene.MARKER, Block.CHEST.id);
		inv(world, WarmBenchScene.MARKER).setStack(0, new ItemStack(Item.DIAMOND.id, 64, 0));
		inv(world, WarmBenchScene.MARKER).setStack(5, new ItemStack(Item.DIAMOND.id, 64, 0));
		put(world, WarmBenchScene.SINK, Block.CHEST.id);
		String cc = "";
		int computerId = blockIdOf("dan200.computer.shared.BlockComputer");
		if (computerId > 0) {
			put(world, WarmBenchScene.COMPUTER, computerId);
			int[] p = at(WarmBenchScene.COMPUTER[0], WarmBenchScene.COMPUTER[1], WarmBenchScene.COMPUTER[2]);
			BlockEntity be = world.getBlockEntity(p[0], p[1], p[2]);
			cc = " computer=" + computerId + " be=" + (be == null ? "none" : be.getClass().getSimpleName());
		}
		log("built " + chests + " chests at " + BASE[0] + " " + BASE[1] + " " + BASE[2] + cc);
	}

	static int blockIdOf(String className) {
		for (Block b : Block.BLOCKS) {
			if (b != null && b.getClass().getName().equals(className)) return b.id;
		}
		return -1;
	}
}
