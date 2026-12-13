package com.periut.retronetwork.predict.debug;

import com.periut.retroapi.gamemode.GameModeNetworking;
import com.periut.retroapi.storage.RetroBlockData;
import com.periut.retroapi.storage.RetroBlockDataType;
import com.periut.retronetwork.predict.client.BlockPredictions;
import com.periut.retronetwork.predict.client.PredictClient;

import net.minecraft.block.Block;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtIo;
import net.minecraft.util.math.MathHelper;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;

/**
 * The mod half of {@link PredictBench} ({@code -Dretronetwork.predict.bench.suite=mods}): builds a stone strip
 * high above spawn and runs one mod action per 4-block cell (IC2 / MFFS / BuildCraft wrenches, a ComputerCraft
 * monitor, RedPower covers, Clad Blocks cladding, thrown and placed entities, chest and backpack screens, an EE2
 * destruction catalyst, mob lerp). Each action is logged with its tick, and every visible change at the watched
 * positions afterwards as {@code +Nt (+Mms)} from the action, so a run with prediction and one without compare
 * directly. Mod classes are found by name; a mod that is not installed is skipped.
 */
final class PredictBenchMods {

	private PredictBenchMods() {}

	private static final Deque<Object[]> STEPS = new ArrayDeque<>();
	private static boolean built;
	private static int wait;
	private static int x0, y0, z0, cell;

	// watch
	private static String watchLabel;
	private static int[][] watchPos;
	private static long[] watchSig;
	private static int watchLeft;
	private static Screen lastScreen;

	// dig
	private static int digX, digY, digZ, digLeft;
	private static long digSig;

	// lerp
	private static int lerpLeft, lerpMoving, lerpStalls, lerpSamples;
	private static final Map<Integer, double[]> LERP = new HashMap<>();

	private interface Step {
		void run(Minecraft mc);
	}

	private static void then(int delay, Step step) {
		STEPS.add(new Object[] {delay, step});
	}

	/** True when the script is done. */
	static boolean tick(Minecraft mc) {
		if (mc.world == null || mc.player == null) return true;
		if (!built) {
			build(mc);
			built = true;
		}
		watchTick(mc);
		digTick(mc);
		lerpTick(mc);
		quarryTick(mc);
		junctionTick(mc);
		chargeProbe(mc);
		if (mc.currentScreen != lastScreen) {
			if (watchLabel != null || lastScreen != null || mc.currentScreen != null) {
				PredictBench.event("screen now " + (mc.currentScreen == null ? "none" : mc.currentScreen.getClass().getSimpleName()));
			}
			lastScreen = mc.currentScreen;
		}
		if (wait > 0) {
			wait--;
			return false;
		}
		Object[] next = STEPS.poll();
		if (next == null) return true;
		wait = (Integer) next[0];
		try {
			((Step) next[1]).run(mc);
		} catch (RuntimeException e) {
			PredictBench.log("step failed: " + e);
		}
		return false;
	}

	// ------------------------------------------------------------------ script

	private static void build(Minecraft mc) {
		then(0, m -> {
			x0 = MathHelper.floor(m.player.x) + 6;
			z0 = MathHelper.floor(m.player.z) + 6;
			y0 = 92;
			PredictBench.log("mods suite at " + x0 + "," + y0 + "," + z0 + " protocol=" + PredictClient.serverPredicts());
			cmd(m, "fill " + (x0 - 3) + " " + y0 + " " + (z0 - 3) + " " + (x0 + 4 * 20) + " " + y0 + " " + (z0 + 7) + " 1");
		});
		then(10, m -> cmd(m, "fill " + (x0 - 3) + " " + (y0 + 1) + " " + (z0 - 3) + " " + (x0 + 4 * 20) + " " + (y0 + 5) + " " + (z0 + 7) + " 0"));
		then(10, m -> cmd(m, "gamemode survival"));
		then(10, m -> cmd(m, "give TP1 1 32"));

		if (want("ic2Wrench")) ic2Wrench();
		if (want("mffsWrench")) mffsWrench();
		if (want("bcEngine")) bcEngine();
		if (want("ccMonitor")) ccMonitor();
		if (want("redpowerCovers")) redpowerCovers();
		if (want("clad")) clad();
		if (want("snowball")) thrown("snowball", 332, -1);
		if (want("egg")) thrown("egg", 344, -1);
		if (want("bow")) thrown("bow", 261, 262);
		if (want("minecart")) minecart();
		if (want("boat")) boat();
		if (want("chest")) chest();
		if (want("backpack")) backpack();
		if (want("catalyst")) catalyst();
		if (want("ee2_hammer")) eeTool("ee2_hammer", "ee.ItemDarkHammer", 1, 1);
		if (want("ee2_shovel")) eeTool("ee2_shovel", "ee.ItemDarkSpade", 3, 1);
		if (want("ee2_pickaxe")) eeTool("ee2_pickaxe", "ee.ItemDarkPickaxe", 15, 1);
		if (want("ee2_hyper")) eeTool("ee2_hyper", "ee.ItemHyperCatalyst", 1, 0);
		if (want("lerp")) lerp();
		if (want("quarry")) quarry();
		if (want("junction")) junction();
		then(40, m -> PredictBench.log("mods suite done"));
	}

	/** {@code -Dretronetwork.predict.bench.only=a,b}: run only these scenarios (method or label names, e.g. junction). */
	private static final String ONLY = System.getProperty("retronetwork.predict.bench.only");

	private static boolean want(String name) {
		return ONLY == null || Arrays.asList(ONLY.split(",")).contains(name);
	}

	private static int nextCell(Minecraft mc) {
		int bx = x0 + 4 * cell++;
		tp(mc, bx, z0);
		// An empty inventory per cell, so what the cell gives lands in the hotbar (join kits fill it otherwise).
		cmd(mc, "clear");
		return bx;
	}

	private static void ic2Wrench() {
		int[] bx = new int[1];
		then(5, m -> {
			int box = blockByClass("ic2.common.BlockElectric", null);
			int wrench = itemByClass("ic2.common.ItemToolWrench");
			if (box < 0 || wrench < 0) { skip("ic2"); return; }
			bx[0] = nextCell(m);
			give(m, box, 0, 1);
			give(m, wrench, 0, 1);
		});
		then(30, m -> placeFrom(m, blockByClass("ic2.common.BlockElectric", null), bx[0], y0, z0 + 2, 1));
		then(40, m -> {
			if (!select(m, itemByClass("ic2.common.ItemToolWrench"))) { skip("ic2 wrench not held"); return; }
			act(m, "ic2_wrench", new int[][] {{bx[0], y0 + 1, z0 + 2}});
			use(m, bx[0], y0 + 1, z0 + 2, 5);
		});
		then(70, m -> { });
	}

	private static void mffsWrench() {
		int[] bx = new int[1];
		then(5, m -> {
			int machine = blockByClass("mffs.BlockMachine", null);
			int wrench = itemByClass("mffs.ItemMFD_wrench");
			if (machine < 0 || wrench < 0) { skip("mffs"); return; }
			bx[0] = nextCell(m);
			give(m, machine, 1, 1);
			give(m, wrench, 0, 1);
		});
		then(30, m -> placeFrom(m, blockByClass("mffs.BlockMachine", null), bx[0], y0, z0 + 2, 1));
		then(40, m -> {
			if (!select(m, itemByClass("mffs.ItemMFD_wrench"))) { skip("mffs wrench not held"); return; }
			act(m, "mffs_wrench", new int[][] {{bx[0], y0 + 1, z0 + 2}});
			use(m, bx[0], y0 + 1, z0 + 2, 5);
		});
		then(70, m -> { });
	}

	private static void bcEngine() {
		int[] bx = new int[1];
		then(5, m -> {
			int engine = blockByClass("buildcraft.energy.BlockEngine", null);
			int pipe = itemByKey("pipe_items_wood");
			int wrench = itemByKey("buildcraft", "wrench");
			if (engine < 0 || pipe < 0 || wrench < 0) { skip("buildcraft"); return; }
			bx[0] = nextCell(m);
			give(m, pipe, 0, 2);
			give(m, engine, 0, 1);
			give(m, wrench, 0, 1);
		});
		then(30, m -> { if (select(m, itemByKey("pipe_items_wood"))) use(m, bx[0] - 1, y0, z0 + 2, 1); });
		then(10, m -> { if (select(m, itemByKey("pipe_items_wood"))) use(m, bx[0] + 1, y0, z0 + 2, 1); });
		then(20, m -> placeFrom(m, blockByClass("buildcraft.energy.BlockEngine", null), bx[0], y0, z0 + 2, 1));
		then(40, m -> {
			if (!select(m, itemByKey("buildcraft", "wrench"))) { skip("bc wrench not held"); return; }
			act(m, "bc_engine", new int[][] {{bx[0], y0 + 1, z0 + 2}});
			use(m, bx[0], y0 + 1, z0 + 2, 1);
		});
		then(70, m -> { });
	}

	private static void ccMonitor() {
		int[] bx = new int[1];
		then(5, m -> {
			int monitor = blockByClass("dan200.computer.shared.BlockPeripheral", "monitor");
			if (monitor < 0) { skip("computercraft"); return; }
			bx[0] = nextCell(m);
			give(m, monitor, 0, 1);
		});
		then(30, m -> {
			int monitor = blockByClass("dan200.computer.shared.BlockPeripheral", "monitor");
			if (!select(m, monitor)) { skip("monitor not held"); return; }
			m.player.yaw = 90.0F; // looking west: the monitor turns to face east, not its default
			act(m, "cc_monitor", new int[][] {{bx[0], y0 + 1, z0 + 2}});
			use(m, bx[0], y0, z0 + 2, 1);
		});
		then(70, m -> m.player.yaw = 0.0F);
	}

	private static void redpowerCovers() {
		int[] bx = new int[1];
		then(5, m -> {
			int micro = itemByClass("eloraam.core.ItemMicro");
			if (micro < 0) { skip("redpower"); return; }
			bx[0] = nextCell(m);
			give(m, micro, 0, 8);
		});
		then(30, m -> {
			if (!select(m, itemByClass("eloraam.core.ItemMicro"))) { skip("cover not held"); return; }
			lookAt(m, bx[0] + 0.5, y0 + 1.0, z0 + 2.5);
		});
		then(5, m -> {
			act(m, "rp_cover_new", new int[][] {{bx[0], y0 + 1, z0 + 2}});
			use(m, bx[0], y0, z0 + 2, 1);
		});
		then(50, m -> {
			// Now aiming at the new cover: a second part into the same host block.
			lookAt(m, bx[0] + 0.5, y0 + 1.125, z0 + 2.5);
		});
		then(5, m -> {
			act(m, "rp_cover_add", new int[][] {{bx[0], y0 + 1, z0 + 2}, {bx[0], y0 + 2, z0 + 2}});
			Minecraft mc = m;
			if (mc.crosshairTarget != null) {
				use(m, mc.crosshairTarget.blockX, mc.crosshairTarget.blockY, mc.crosshairTarget.blockZ, mc.crosshairTarget.side);
			} else {
				use(m, bx[0], y0 + 1, z0 + 2, 1);
			}
		});
		then(50, m -> {
			act(m, "rp_part_remove", new int[][] {{bx[0], y0 + 1, z0 + 2}});
			if (m.crosshairTarget != null) {
				startDig(m, m.crosshairTarget.blockX, m.crosshairTarget.blockY, m.crosshairTarget.blockZ);
			}
		});
		then(70, m -> { m.player.pitch = 35.0F; m.player.yaw = 0.0F; });
	}

	private static void clad() {
		int[] bx = new int[1];
		then(5, m -> {
			int frame = itemByClass("com.periut.cladblocks.block.CladBlockItem");
			if (frame < 0) { skip("cladblocks"); return; }
			bx[0] = nextCell(m);
			give(m, frame, 0, 1);
			give(m, 1, 0, 8);
		});
		then(30, m -> { if (select(m, itemByClass("com.periut.cladblocks.block.CladBlockItem"))) use(m, bx[0], y0, z0 + 2, 1); });
		then(40, m -> {
			if (!select(m, 1)) { skip("stone not held"); return; }
			act(m, "clad", new int[][] {{bx[0], y0 + 1, z0 + 2}});
			use(m, bx[0], y0 + 1, z0 + 2, 1);
		});
		then(70, m -> { });
	}

	private static void thrown(String label, int item, int ammo) {
		then(5, m -> {
			nextCell(m);
			give(m, item, 0, item == 261 ? 1 : 8);
			if (ammo > 0) give(m, ammo, 0, 8);
		});
		then(30, m -> {
			if (!select(m, item)) { skip(label + " not held"); return; }
			m.player.pitch = -10.0F;
			act(m, label, null);
			m.interactionManager.interactItem(m.player, m.world, m.player.inventory.getSelectedItem());
		});
		then(60, m -> m.player.pitch = 35.0F);
	}

	private static void minecart() {
		int[] bx = new int[1];
		then(5, m -> {
			bx[0] = nextCell(m);
			cmd(m, "setblock " + bx[0] + " " + (y0 + 1) + " " + (z0 + 2) + " 66");
			give(m, 328, 0, 1);
		});
		then(30, m -> {
			if (!select(m, 328)) { skip("minecart not held"); return; }
			act(m, "minecart", null);
			use(m, bx[0], y0 + 1, z0 + 2, 1);
		});
		then(60, m -> { });
	}

	private static void boat() {
		int[] bx = new int[1];
		then(5, m -> {
			bx[0] = nextCell(m);
			give(m, 333, 0, 1);
		});
		then(30, m -> {
			if (!select(m, 333)) { skip("boat not held"); return; }
			lookAt(m, bx[0] + 0.5, y0 + 1.0, z0 + 2.5);
		});
		then(5, m -> {
			if (!select(m, 333)) return;
			act(m, "boat", null);
			m.interactionManager.interactItem(m.player, m.world, m.player.inventory.getSelectedItem());
		});
		then(60, m -> { m.player.pitch = 35.0F; m.player.yaw = 0.0F; });
	}

	private static void chest() {
		int[] bx = new int[1];
		then(5, m -> {
			bx[0] = nextCell(m);
			cmd(m, "setblock " + bx[0] + " " + (y0 + 1) + " " + (z0 + 2) + " 54");
		});
		then(30, m -> {
			selectEmpty(m);
			act(m, "chest", null);
			use(m, bx[0], y0 + 1, z0 + 2, 1);
		});
		then(40, m -> close(m));
		then(20, m -> { });
	}

	private static void backpack() {
		then(5, m -> {
			int pack = itemByClass("com.periut.simplebackpack.BackpackItem");
			if (pack < 0) { skip("simplebackpack"); return; }
			nextCell(m);
			cmd(m, "gamemode creative");
		});
		then(20, m -> {
			int pack = itemByClass("com.periut.simplebackpack.BackpackItem");
			if (pack < 0) return;
			ItemStack stack = new ItemStack(pack, 1, 0);
			try {
				Class.forName("com.periut.simplebackpack.BackpackData").getMethod("setChest", ItemStack.class, ItemStack.class)
					.invoke(null, stack, new ItemStack(Block.CHEST));
			} catch (ReflectiveOperationException e) {
				skip("backpack chest: " + e);
				return;
			}
			m.player.inventory.main[7] = stack;
			GameModeNetworking.setCreativeSlot(7, stack);
		});
		then(30, m -> {
			ItemStack held = m.player.inventory.main[7];
			if (held == null) { skip("backpack not in slot"); return; }
			m.player.inventory.selectedSlot = 7;
			act(m, "backpack", null);
			m.interactionManager.interactItem(m.player, m.world, held);
		});
		then(40, m -> close(m));
		then(20, m -> cmd(m, "gamemode survival"));
		then(20, m -> { });
	}

	private static void catalyst() {
		int[] bx = new int[1];
		then(5, m -> {
			int cat = itemByClass("ee.ItemCatalystStone");
			if (cat < 0) { skip("ee2"); return; }
			bx[0] = nextCell(m);
			give(m, cat, 0, 1);
			give(m, 331, 0, 8);
		});
		then(30, m -> {
			if (!select(m, itemByClass("ee.ItemCatalystStone"))) { skip("catalyst not held"); return; }
			int[][] area = new int[9][];
			int n = 0;
			for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) area[n++] = new int[] {bx[0] + a, y0, z0 + 2 + b};
			act(m, "ee2_catalyst", area);
			use(m, bx[0], y0, z0 + 2, 1);
		});
		then(70, m -> { });
	}

	/**
	 * An EE2 area tool on a 3x3 patch of {@code block} in the floor: charged to {@code charge} through EE2's own
	 * charge key packet (the server raises the level, the slot sync brings it back), then used on the patch's
	 * centre from above. Redstone in the inventory pays the fuel.
	 */
	private static void eeTool(String label, String itemClass, int block, int charge) {
		int[] bx = new int[1];
		then(5, m -> { });
		then(30, m -> {
			int tool = itemByClass(itemClass);
			if (tool < 0) { skip(label + ": no " + itemClass); return; }
			bx[0] = nextCell(m);
			probeClass = itemClass;
			give(m, tool, 0, 1);
			give(m, 331, 0, 32);
			if (block != 1) cmd(m, "fill " + (bx[0] - 1) + " " + y0 + " " + (z0 + 1) + " " + (bx[0] + 1) + " " + y0 + " " + (z0 + 3) + " " + block);
		});
		for (int c = 0; c < charge; c++) {
			then(30, m -> {
				if (!select(m, itemByClass(itemClass))) { skip(label + " charge: tool not held"); return; }
				try {
					Class.forName("ee.client.EEKeysClient").getMethod("send", Minecraft.class, int.class).invoke(null, m, 1);
				} catch (ReflectiveOperationException e) {
					skip(label + " charge: " + e);
				}
			});
		}
		then(15, m -> {
			if (!select(m, itemByClass(itemClass))) { skip(label + " not held"); return; }
			ItemStack held = m.player.inventory.getSelectedItem();
			try {
				int level = (Integer) held.getItem().getClass().getMethod("chargeLevel", ItemStack.class).invoke(held.getItem(), held);
				PredictBench.log(label + " charge level " + level);
			} catch (ReflectiveOperationException ignored) {
			}
			int[][] area = new int[9][];
			int n = 0;
			for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) area[n++] = new int[] {bx[0] + a, y0, z0 + 2 + b};
			act(m, label, area);
			use(m, bx[0], y0, z0 + 2, 1);
		});
		then(70, m -> { });
	}

	private static String probeClass, probeLast;

	/** Logs every change of the probed tool's damage and charge level as the client sees it. */
	private static void chargeProbe(Minecraft mc) {
		if (probeClass == null) return;
		StringBuilder sb = new StringBuilder();
		for (int slot = 0; slot < 9; slot++) {
			ItemStack s = mc.player.inventory.main[slot];
			if (s == null || !s.getItem().getClass().getName().equals(probeClass)) continue;
			sb.append(" slot ").append(slot).append(" id ").append(s.itemId).append(" damage ").append(s.getDamage());
			try {
				sb.append(" level ").append(s.getItem().getClass().getMethod("chargeLevel", ItemStack.class).invoke(s.getItem(), s));
			} catch (ReflectiveOperationException ignored) {
			}
		}
		String now = sb.toString() + " selected " + mc.player.inventory.selectedSlot;
		if (!now.equals(probeLast)) PredictBench.log("probe " + probeClass + now);
		probeLast = now;
	}

	// ------------------------------------------------------------------ BuildCraft quarry and pipe items

	/** Quarry under test (client block entity) and the sample state. */
	private static Object quarryBe;
	private static int quarryLeft, quarryX, quarryY, quarryZ;
	private static double[] armLast;
	private static final java.util.List<Double> ARM_STEPS = new java.util.ArrayList<>();
	private static final Map<Integer, double[]> PIPE_LAST = new HashMap<>();
	private static final java.util.List<Double> PIPE_STEPS = new java.util.ArrayList<>();
	/** Old client behaviour for a baseline: the arm only moves when a sync arrives. */
	private static final boolean QUARRY_NO_SPEED = Boolean.getBoolean("retronetwork.predict.bench.quarryNoSpeed");

	/**
	 * A quarry (meta 2: box x-5..x+5, z+1..z+11) on its own stone floor north of the strip, fed with energy by
	 * the server half ({@code -Dretronetwork.predict.bench.feed}), with a stone pipe line from its east side to a
	 * chest. Samples every client tick: the drill head's per-tick move, and every pipe item's drawn position
	 * (position plus glide offset).
	 */
	private static void quarry() {
		then(5, m -> {
			int q = blockByClass("buildcraft.factory.BlockQuarry", null);
			int pipe = itemByKey("pipe_items_stone");
			if (q < 0 || pipe < 0) { skip("buildcraft quarry"); return; }
			quarryX = x0 + 4 * cell + 6;
			quarryY = y0 + 1;
			quarryZ = z0 + 12;
			tp(m, quarryX + 4, quarryZ);
			cmd(m, "fill " + (quarryX - 7) + " " + y0 + " " + (quarryZ - 1) + " " + (quarryX + 12) + " " + y0 + " " + (quarryZ + 13) + " 1");
		});
		then(10, m -> cmd(m, "fill " + (quarryX - 7) + " " + (y0 + 1) + " " + (quarryZ - 1) + " " + (quarryX + 12) + " " + (y0 + 6) + " " + (quarryZ + 13) + " 0"));
		then(10, m -> {
			cmd(m, "clear");
			give(m, itemByKey("pipe_items_stone"), 0, 16);
		});
		then(20, m -> {
			if (!select(m, itemByKey("pipe_items_stone"))) { skip("stone pipe not held"); return; }
			for (int i = 1; i <= 8; i++) use(m, quarryX + i, y0, quarryZ, 1);
		});
		then(20, m -> {
			cmd(m, "setblock " + (quarryX + 9) + " " + quarryY + " " + quarryZ + " 54");
			cmd(m, "setblock " + quarryX + " " + quarryY + " " + quarryZ + " " + blockByClass("buildcraft.factory.BlockQuarry", null) + ":2");
		});
		then(20, m -> {
			quarryBe = m.world.getBlockEntity(quarryX, quarryY, quarryZ);
			if (quarryBe == null) { skip("quarry has no block entity"); return; }
			PredictBench.markAction();
			ARM_STEPS.clear();
			PIPE_STEPS.clear();
			PIPE_LAST.clear();
			armLast = null;
			quarryLeft = 1200;
			PredictBench.log("quarry: sampling arm and pipe items for 1200 ticks" + (QUARRY_NO_SPEED ? " (arm speed forced to 0)" : ""));
		});
		then(1220, m -> { });
	}

	private static void quarryTick(Minecraft mc) {
		if (quarryLeft <= 0) return;
		try {
			Object arm = quarryBe.getClass().getField("arm").get(quarryBe);
			if (arm != null) {
				Class<?> c = arm.getClass();
				if (QUARRY_NO_SPEED) c.getField("speed").setDouble(arm, 0.0);
				double[] h = {c.getField("headPosX").getDouble(arm), c.getField("headPosY").getDouble(arm), c.getField("headPosZ").getDouble(arm)};
				if (armLast != null) ARM_STEPS.add(dist(h, armLast));
				armLast = h;
			}
			Map<?, ?> all = (Map<?, ?>) Class.forName("buildcraft.api.EntityPassiveItem").getField("allEntities").get(null);
			java.util.Set<Integer> seen = new java.util.HashSet<>();
			for (Object item : all.values()) {
				Class<?> c = item.getClass();
				if (c.getField("container").get(item) == null || c.getField("worldObj").get(item) != mc.world) continue;
				int id = c.getField("entityId").getInt(item);
				double[] p = {
					c.getField("posX").getDouble(item) + c.getField("renderOffX").getDouble(item),
					c.getField("posY").getDouble(item) + c.getField("renderOffY").getDouble(item),
					c.getField("posZ").getDouble(item) + c.getField("renderOffZ").getDouble(item)};
				double[] last = PIPE_LAST.put(id, p);
				if (last != null) PIPE_STEPS.add(dist(p, last));
				seen.add(id);
			}
			PIPE_LAST.keySet().retainAll(seen);
		} catch (ReflectiveOperationException e) {
			PredictBench.log("quarry sample failed: " + e);
			quarryLeft = 0;
			return;
		}
		if (--quarryLeft == 0) {
			PredictBench.log("quarry result: arm " + stats(ARM_STEPS, 0.25) + "; pipe items " + stats(PIPE_STEPS, 0.25));
		}
	}

	// ------------------------------------------------------------------ BuildCraft pipe junctions

	private static int jx, jz, junctionLeft, junctionSeen, junctionTicks;
	private static final Map<Integer, double[]> JUNCTION_LAST = new HashMap<>();
	private static final java.util.List<Double> JUNCTION_STEPS = new java.util.ArrayList<>();
	/** Pipe cells relative to the source (dx, dz); (8, 0) is the diamond pipe. */
	private static final int[][] JUNCTION_PIPES = {{0, 0}, {1, 0}, {2, 0}, {3, 0}, {4, 0}, {4, 1}, {4, 2}, {4, -1}, {4, -2}, {3, -2},
		{5, -2}, {4, -3}, {5, 0}, {6, 0}, {7, 0}, {8, 0}, {9, 0}, {10, 0}, {8, -1}, {8, 1}};

	/**
	 * A stone pipe network west of the strip fed by the server half ({@code -Dretronetwork.predict.bench.pipes},
	 * {@link PredictBenchPipes}: items enter the pipe standing on the gold block). Layout at y0+1, S = source,
	 * J = 4-way junction, D = diamond pipe (east cobblestone, north dirt, south the rest), C = chest:
	 * <pre>
	 *           C
	 *           |
	 *       C - J2 - C      C
	 *           |           |
	 *  S - - - J1 - - - - D - - C
	 *           |           |
	 *           |           C
	 *           C
	 * </pre>
	 * Logs every travelling item each client tick as {@code [PJC] <epoch ms> <tick> <id> <drawn x y z> <x y z>
	 * <pipe x y z> <speed>}; {@code predict/pipes.py} pairs them with the server's {@code [PJS]} lines.
	 */
	private static void junction() {
		then(5, m -> {
			if (itemByKey("pipe_items_stone") < 0 || itemByKey("pipe_items_diamond") < 0) { skip("buildcraft pipes"); return; }
			jx = x0 + 4 * cell + 2;
			jz = z0 - 20;
			tp(m, jx + 6, jz + 2);
			cmd(m, "fill " + (jx - 2) + " " + y0 + " " + (jz - 6) + " " + (jx + 13) + " " + y0 + " " + (jz + 5) + " 1");
		});
		then(10, m -> cmd(m, "fill " + (jx - 2) + " " + (y0 + 1) + " " + (jz - 6) + " " + (jx + 13) + " " + (y0 + 5) + " " + (jz + 5) + " 0"));
		then(10, m -> {
			cmd(m, "clear");
			give(m, itemByKey("pipe_items_stone"), 0, 32);
			give(m, itemByKey("pipe_items_diamond"), 0, 2);
			cmd(m, "setblock " + jx + " " + y0 + " " + jz + " 41");
			int[][] chests = {{4, 3}, {2, -2}, {6, -2}, {4, -4}, {11, 0}, {8, -2}, {8, 2}};
			for (int[] c : chests) cmd(m, "setblock " + (jx + c[0]) + " " + (y0 + 1) + " " + (jz + c[1]) + " 54");
		});
		then(20, m -> {
			if (!select(m, itemByKey("pipe_items_stone"))) { skip("stone pipe not held"); return; }
			for (int[] c : JUNCTION_PIPES) {
				if (c[0] == 8 && c[1] == 0) continue;
				if (!use(m, jx + c[0], y0, jz + c[1], 1)) PredictBench.log("junction: pipe not placed at " + c[0] + "," + c[1]);
			}
		});
		then(10, m -> {
			if (!select(m, itemByKey("pipe_items_diamond"))) { skip("diamond pipe not held"); return; }
			use(m, jx + 8, y0, jz, 1);
		});
		then(40, m -> {
			StringBuilder missing = new StringBuilder();
			for (int[] c : JUNCTION_PIPES) {
				if (m.world.getBlockEntity(jx + c[0], y0 + 1, jz + c[1]) == null) missing.append(' ').append(c[0]).append(',').append(c[1]);
			}
			if (missing.length() > 0) PredictBench.log("junction: pipes missing at" + missing);
			PredictBench.markAction();
			JUNCTION_STEPS.clear();
			JUNCTION_LAST.clear();
			junctionSeen = 0;
			junctionTicks = 0;
			junctionLeft = Integer.getInteger("retronetwork.predict.bench.junctionTicks", 1200);
			PredictBench.log("junction: sampling pipe items for " + junctionLeft + " ticks at " + jx + "," + (y0 + 1) + "," + jz);
		});
		then(Integer.getInteger("retronetwork.predict.bench.junctionTicks", 1200) + 20, m -> { });
	}

	private static void junctionTick(Minecraft mc) {
		if (junctionLeft <= 0) return;
		junctionTicks++;
		long ms = System.currentTimeMillis();
		int live = 0, total = 0;
		try {
			Class<?> itemCls = Class.forName("buildcraft.api.EntityPassiveItem");
			Map<?, ?> all = (Map<?, ?>) itemCls.getField("allEntities").get(null);
			java.util.Set<Integer> seen = new java.util.HashSet<>();
			for (Object item : all.values()) {
				total++;
				Object container = itemCls.getField("container").get(item);
				if (!(container instanceof BlockEntity be) || be.world != mc.world) continue;
				Object pipe = be.getClass().getField("pipe").get(be);
				if (pipe == null) continue;
				Object transport = pipe.getClass().getField("transport").get(pipe);
				Map<?, ?> travelling = (Map<?, ?>) transport.getClass().getField("travelingEntities").get(transport);
				int id = itemCls.getField("entityId").getInt(item);
				if (!travelling.containsKey(id)) continue;
				live++;
				double x = itemCls.getField("posX").getDouble(item), y = itemCls.getField("posY").getDouble(item), z = itemCls.getField("posZ").getDouble(item);
				double[] p = {x + itemCls.getField("renderOffX").getDouble(item), y + itemCls.getField("renderOffY").getDouble(item),
					z + itemCls.getField("renderOffZ").getDouble(item)};
				double[] last = JUNCTION_LAST.put(id, p);
				if (last != null) JUNCTION_STEPS.add(dist(p, last));
				seen.add(id);
				System.out.println("[PJC] " + ms + " " + junctionTicks + " " + id + " " + PredictBenchPipes.fmt(p[0]) + " " + PredictBenchPipes.fmt(p[1])
					+ " " + PredictBenchPipes.fmt(p[2]) + " " + PredictBenchPipes.fmt(x) + " " + PredictBenchPipes.fmt(y) + " " + PredictBenchPipes.fmt(z)
					+ " " + be.x + " " + be.y + " " + be.z + " " + itemCls.getField("speed").getFloat(item));
			}
			JUNCTION_LAST.keySet().retainAll(seen);
		} catch (ReflectiveOperationException e) {
			PredictBench.log("junction sample failed: " + e);
			junctionLeft = 0;
			return;
		}
		junctionSeen = Math.max(junctionSeen, live);
		if (junctionTicks == 200 && junctionSeen == 0) {
			PredictBench.log("junction: no pipe items (server started without -Dretronetwork.predict.bench.pipes?)");
			junctionLeft = 1;
		}
		if (--junctionLeft == 0) {
			PredictBench.log("junction result: pipe items " + stats(JUNCTION_STEPS, 0.25) + "; client item map " + total
				+ " entries, " + live + " travelling");
		}
	}

	private static double dist(double[] a, double[] b) {
		double dx = a[0] - b[0], dy = a[1] - b[1], dz = a[2] - b[2];
		return Math.sqrt(dx * dx + dy * dy + dz * dz);
	}

	/** Per-tick move distribution: moving ticks, still ticks between moves, p50 / p99 / max, moves over {@code jump}. */
	private static String stats(java.util.List<Double> steps, double jump) {
		if (steps.isEmpty()) return "no samples";
		double[] moving = steps.stream().filter(d -> d > 1.0E-4).mapToDouble(Double::doubleValue).sorted().toArray();
		long jumps = steps.stream().filter(d -> d > jump).count();
		if (moving.length == 0) return steps.size() + " samples, never moved";
		return String.format("%d samples, %d moving, p50 %.3f p99 %.3f max %.3f, %d over %.2f",
			steps.size(), moving.length, moving[moving.length / 2], moving[Math.min(moving.length - 1, (int) (moving.length * 0.99))],
			moving[moving.length - 1], jumps, jump);
	}

	private static void lerp() {
		then(5, m -> {
			int bx = nextCell(m);
			for (int i = 0; i < 6; i++) cmd(m, "summon Pig " + (bx + i % 3) + ".5 " + (y0 + 1) + " " + (z0 + 3 + i / 3) + ".5");
		});
		then(60, m -> {
			PredictBench.markAction();
			LERP.clear();
			lerpMoving = lerpStalls = lerpSamples = 0;
			lerpLeft = 400;
			PredictBench.log("lerp: sampling mobs for 400 ticks");
		});
		then(420, m -> { });
	}

	// ------------------------------------------------------------------ actions

	private static void act(Minecraft mc, String label, int[][] positions) {
		PredictBench.markAction();
		PredictBench.capture(label);
		PredictBench.log("ACTION " + label);
		watchLabel = label;
		watchPos = positions;
		watchSig = positions == null ? null : sigs(mc, positions);
		watchLeft = 60;
	}

	private static void watchTick(Minecraft mc) {
		if (watchLabel == null) return;
		if (watchPos != null) {
			long[] now = sigs(mc, watchPos);
			for (int i = 0; i < now.length; i++) {
				if (now[i] != watchSig[i]) {
					int[] p = watchPos[i];
					PredictBench.event("watch " + watchLabel + " changed at " + p[0] + "," + p[1] + "," + p[2]
						+ " -> " + mc.world.getBlockId(p[0], p[1], p[2]) + ":" + mc.world.getBlockMeta(p[0], p[1], p[2])
						+ (BlockPredictions.pending(p[0], p[1], p[2]) ? " (predicted, awaiting server)" : ""));
				}
			}
			watchSig = now;
		}
		if (--watchLeft <= 0) watchLabel = null;
	}

	private static long[] sigs(Minecraft mc, int[][] positions) {
		long[] out = new long[positions.length];
		for (int i = 0; i < positions.length; i++) {
			int[] p = positions[i];
			long h = mc.world.getBlockId(p[0], p[1], p[2]) * 31L + mc.world.getBlockMeta(p[0], p[1], p[2]);
			BlockEntity be = mc.world.getBlockEntity(p[0], p[1], p[2]);
			if (be != null) {
				try {
					NbtCompound nbt = new NbtCompound();
					be.writeNbt(nbt);
					ByteArrayOutputStream bytes = new ByteArrayOutputStream();
					NbtIo.write(nbt, new DataOutputStream(bytes));
					h = h * 31L + Arrays.hashCode(bytes.toByteArray());
				} catch (Exception ignored) {
				}
			}
			for (RetroBlockDataType type : RetroBlockData.types()) {
				h = h * 31L + RetroBlockData.get(mc.world, p[0], p[1], p[2], type);
			}
			out[i] = h;
		}
		return out;
	}

	private static void startDig(Minecraft mc, int x, int y, int z) {
		digX = x;
		digY = y;
		digZ = z;
		digLeft = 100;
		digSig = sigs(mc, new int[][] {{x, y, z}})[0];
		PredictBench.externalDig = true;
		mc.interactionManager.attackBlock(x, y, z, 1);
	}

	private static void digTick(Minecraft mc) {
		if (digLeft <= 0) return;
		if (--digLeft == 0 || sigs(mc, new int[][] {{digX, digY, digZ}})[0] != digSig) {
			digLeft = 0;
			PredictBench.externalDig = false;
			mc.interactionManager.cancelBlockBreaking();
			return;
		}
		mc.interactionManager.processBlockBreakingAction(digX, digY, digZ, 1);
	}

	/**
	 * Remote mobs: a "stall" is a tick in which a mob that moved the tick before and moves the tick after stands
	 * still (its lerp ran out before the next position packet arrived).
	 */
	private static void lerpTick(Minecraft mc) {
		if (lerpLeft <= 0) return;
		for (Object o : mc.world.entities) {
			if (!(o instanceof LivingEntity e) || o instanceof PlayerEntity) continue;
			double[] h = LERP.computeIfAbsent(e.id, k -> new double[] {e.x, e.y, e.z, -1, -1});
			double d = Math.sqrt((e.x - h[0]) * (e.x - h[0]) + (e.y - h[1]) * (e.y - h[1]) + (e.z - h[2]) * (e.z - h[2]));
			// h[3]: displacement two ticks ago, h[4]: one tick ago
			if (h[3] >= 0) {
				lerpSamples++;
				if (h[3] > 0.01 && d > 0.01) {
					lerpMoving++;
					if (h[4] < 0.001) lerpStalls++;
				}
			}
			h[3] = h[4];
			h[4] = d;
			h[0] = e.x;
			h[1] = e.y;
			h[2] = e.z;
		}
		if (--lerpLeft == 0) {
			PredictBench.log(String.format("lerp result: %d mob-ticks sampled, %d moving spans, %d stalls (%.1f%% of moving spans)",
				lerpSamples, lerpMoving, lerpStalls, lerpMoving == 0 ? 0.0 : 100.0 * lerpStalls / lerpMoving));
		}
	}

	// ------------------------------------------------------------------ helpers

	private static void skip(String what) {
		PredictBench.log("skipped: " + what);
	}

	private static void cmd(Minecraft mc, String command) {
		mc.player.sendChatMessage("/" + command);
	}

	private static void tp(Minecraft mc, int bx, int bz) {
		cmd(mc, "teleport " + bx + ".5 " + (y0 + 1) + " " + bz + ".5");
		mc.player.yaw = 0.0F;
		mc.player.pitch = 35.0F;
	}

	private static void give(Minecraft mc, int id, int meta, int count) {
		cmd(mc, "give TP1 " + id + (meta != 0 ? ":" + meta : "") + " " + count);
	}

	private static boolean select(Minecraft mc, int id) {
		if (id < 0) return false;
		for (int slot = 0; slot < 9; slot++) {
			ItemStack s = mc.player.inventory.main[slot];
			if (s != null && s.itemId == id) {
				mc.player.inventory.selectedSlot = slot;
				return true;
			}
		}
		return false;
	}

	private static void selectEmpty(Minecraft mc) {
		for (int slot = 8; slot >= 0; slot--) {
			if (mc.player.inventory.main[slot] == null) {
				mc.player.inventory.selectedSlot = slot;
				return;
			}
		}
	}

	private static void placeFrom(Minecraft mc, int blockId, int x, int y, int z, int side) {
		if (select(mc, blockId)) use(mc, x, y, z, side);
	}

	private static boolean use(Minecraft mc, int x, int y, int z, int side) {
		return mc.interactionManager.interactBlock(mc.player, mc.world, mc.player.inventory.getSelectedItem(), x, y, z, side);
	}

	private static void close(Minecraft mc) {
		if (mc.currentScreen != null) mc.player.closeHandledScreen();
	}

	private static void lookAt(Minecraft mc, double x, double y, double z) {
		double dx = x - mc.player.x, dy = y - (mc.player.boundingBox.minY + 1.62), dz = z - mc.player.z;
		double h = Math.sqrt(dx * dx + dz * dz);
		mc.player.yaw = (float) (Math.atan2(dz, dx) * 180.0 / Math.PI) - 90.0F;
		mc.player.pitch = (float) -(Math.atan2(dy, h) * 180.0 / Math.PI);
	}

	private static int itemByClass(String name) {
		for (Item item : Item.ITEMS) {
			if (item != null && item.getClass().getName().equals(name)) return item.id;
		}
		return -1;
	}

	/** An item whose translation key contains every part. */
	private static int itemByKey(String... parts) {
		for (Item item : Item.ITEMS) {
			if (item == null) continue;
			String key = item.getTranslationKey();
			if (key == null) continue;
			boolean all = true;
			for (String p : parts) all &= key.contains(p);
			if (all) return item.id;
		}
		return -1;
	}

	private static int blockByClass(String name, String keyPart) {
		for (Block block : Block.BLOCKS) {
			if (block != null && block.getClass().getName().equals(name)
				&& (keyPart == null || (block.getTranslationKey() != null && block.getTranslationKey().contains(keyPart)))) {
				return block.id;
			}
		}
		return -1;
	}
}
