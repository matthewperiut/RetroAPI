package com.periut.retronetwork.predict.debug;

import com.periut.retroapi.gamemode.GameModeNetworking;
import com.periut.retronetwork.predict.client.GhostEntities;
import com.periut.retronetwork.predict.client.PredictClient;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.TreeMap;

/**
 * Mod projectile and cart ghosts ({@code -Dretronetwork.predict.bench.suite=ghosts}, and the tail of the
 * {@code mods} suite): every IC2 mining laser mode, EE2 essences and ring shots, Balkon's weapons, Railcraft
 * carts and the fishing rod, each from its own cell, plus a refused use for each kind (no charge, no ammo, no
 * rail). Each action logs its ghosts ({@code ghost type=... visible (local)}, logged inside the click), the
 * server's spawns, the handoffs and any timeout through {@link GhostEntities}; 30 ticks later a summary line
 * counts the ghosts still pending and the entities of each kind near the player, so a double (ghost and server
 * copy both alive) shows up as a pending ghost or an extra entity. Mod classes are found by name; a mod that is
 * not installed is skipped.
 */
final class PredictBenchGhosts {

	private PredictBenchGhosts() {}

	private static final Deque<Object[]> STEPS = new ArrayDeque<>();
	private static boolean built;
	private static int wait;
	private static int x0, y0, z0, cell;
	private static String current;

	private interface Step {
		void run(Minecraft mc) throws ReflectiveOperationException;
	}

	private static void then(int delay, Step step) {
		STEPS.add(new Object[] {delay, step});
	}

	static boolean tick(Minecraft mc) {
		if (mc.world == null || mc.player == null) return true;
		if (!built) {
			build();
			built = true;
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
		} catch (ReflectiveOperationException | RuntimeException e) {
			PredictBench.log("ghosts step failed: " + e);
		}
		return false;
	}

	private static void build() {
		then(0, m -> {
			x0 = MathHelper.floor(m.player.x) - 40;
			z0 = MathHelper.floor(m.player.z) - 40;
			y0 = 92;
			PredictBench.log("ghosts suite at " + x0 + "," + y0 + "," + z0 + " protocol=" + PredictClient.serverPredicts());
			cmd(m, "fill " + (x0 - 3) + " " + y0 + " " + (z0 - 3) + " " + (x0 + 4 * 40) + " " + y0 + " " + (z0 + 7) + " 1");
		});
		then(10, m -> cmd(m, "fill " + (x0 - 3) + " " + (y0 + 1) + " " + (z0 - 3) + " " + (x0 + 4 * 40) + " " + (y0 + 5) + " " + (z0 + 7) + " 0"));
		then(10, m -> cmd(m, "gamemode survival"));

		// IC2 mining laser: every firing mode, the horizontal block shot, and an empty laser (refused).
		for (int mode : new int[] {0, 1, 2, 4, 5, 6}) laser("ic2_laser_mode" + mode, mode, 200000, false);
		laser("ic2_laser_horizontal", 3, 200000, true);
		laser("ic2_laser_empty", 0, 0, false);

		// EE2: release (R), left click and right click shots.
		eeKey("ee2_evertide_R", "ee.ItemEvertide", 3);
		eeKey("ee2_volcanite_R", "ee.ItemVolcanite", 3);
		eeKey("ee2_philstone_R", "ee.ItemPhilosopherStone", 3);
		eeKey("ee2_lens_R", "ee.ItemHyperkineticLens", 3);
		eeKey("ee2_lens_left", "ee.ItemHyperkineticLens", 4);
		eeUse("ee2_lens_use", "ee.ItemHyperkineticLens", 0);
		eeKey("ee2_hypercatalyst_R", "ee.ItemHyperCatalyst", 3);
		eeKey("ee2_swrg_R", "ee.ItemSwiftWolfRing", 3);
		eeUse("ee2_swrg_use", "ee.ItemSwiftWolfRing", 0);
		eeUse("ee2_arcana_use", "ee.ItemArcaneRing", 0);
		eeKey("ee2_ignition_left", "ee.ItemIgnitionRing", 4);
		eeKey("ee2_zero_left", "ee.ItemZeroRing", 4);
		eeUse("ee2_smite_use", "ee.ItemGrimarchRing", 8);
		eeKeyAmmo("ee2_smite_volley", "ee.ItemGrimarchRing", 4, 5);
		eeUse("ee2_smite_noammo", "ee.ItemGrimarchRing", 0);

		// Balkon's Weapon Mod: right clicks until the shot (guns reload one click at a time).
		weapon("wm_javelin", "javelin", null, 1);
		weapon("wm_spear", "spearSteel", null, 1);
		weapon("wm_knife", "knifeSteel", null, 1);
		weapon("wm_crossbow", "crossbow", "bolt", 3);
		weapon("wm_musket", "musket", "musketBullet", 4);
		weapon("wm_blowgun", "blowgun", "dart", 3);
		weapon("wm_blunderbuss", "blunderbuss", "blunderShot", 3);
		weapon("wm_dynamite", "dynamite", null, 2);
		weapon("wm_crossbow_noammo", "crossbow", null, 3);

		// Railcraft carts on a rail, and one on bare stone (refused).
		cart("rc_cart_tnt", "cartTNT", true);
		cart("rc_cart_work", "cartWork", true);
		cart("rc_cart_norail", "cartWork", false);

		fishing();
		then(40, m -> PredictBench.log("ghosts suite done"));
	}

	// ------------------------------------------------------------------ cases

	private static void laser(String label, int mode, int charge, boolean horizontal) {
		int[] bx = new int[1];
		then(5, m -> {
			ItemStack proto = (ItemStack) Class.forName("ic2.common.Ic2Items").getField("miningLaser").get(null);
			if (proto == null) { skip("ic2"); return; }
			bx[0] = nextCell(m);
			cmd(m, "gamemode creative");
		});
		then(20, m -> {
			ItemStack proto = (ItemStack) Class.forName("ic2.common.Ic2Items").getField("miningLaser").get(null);
			ItemStack stack = new ItemStack(proto.itemId, 1, 0);
			Class<?> ei = Class.forName("ic2.common.ElectricItem");
			ei.getMethod("charge", ItemStack.class, int.class, int.class, boolean.class, boolean.class).invoke(null, stack, charge, Integer.MAX_VALUE, true, false);
			Class<?> gear = Class.forName("ic2.common.GearNbt");
			net.minecraft.nbt.NbtCompound nbt = (net.minecraft.nbt.NbtCompound) gear.getMethod("get", ItemStack.class).invoke(null, stack);
			nbt.putInt("laserSetting", mode);
			gear.getMethod("save", ItemStack.class, net.minecraft.nbt.NbtCompound.class).invoke(null, stack, nbt);
			m.player.inventory.main[0] = stack;
			GameModeNetworking.setCreativeSlot(0, stack);
			m.player.inventory.selectedSlot = 0;
			// The server's height test: |eyeY - 0.1 - (y + 0.5)| < 1.5 with its eyeY at feet + 3.24.
			if (horizontal) cmd(m, "setblock " + bx[0] + " " + (y0 + 3) + " " + (z0 + 2) + " 1");
		});
		then(20, m -> cmd(m, "gamemode survival"));
		then(20, m -> {
			ItemStack held = m.player.inventory.getSelectedItem();
			if (held == null) { skip(label + ": laser not held"); return; }
			m.player.yaw = 0.0F;
			m.player.pitch = horizontal ? 0.0F : -30.0F;
			act(m, label);
			if (horizontal) {
				use(m, bx[0], y0 + 3, z0 + 2, 2);
				m.interactionManager.interactItem(m.player, m.world, m.player.inventory.getSelectedItem());
			} else {
				m.interactionManager.interactItem(m.player, m.world, held);
			}
		});
		summary(60);
	}

	private static void eeKey(String label, String itemClass, int key) {
		eeKeyAmmo(label, itemClass, key, 0);
	}

	private static void eeKeyAmmo(String label, String itemClass, int key, int arrows) {
		then(5, m -> {
			int id = itemByClass(itemClass);
			if (id < 0) { skip(label + ": no " + itemClass); return; }
			nextCell(m);
			give(m, id, 0, 1);
			if (arrows > 0) give(m, 262, 0, arrows);
		});
		then(30, m -> {
			if (!select(m, itemByClass(itemClass))) { skip(label + " not held"); return; }
			m.player.yaw = 0.0F;
			m.player.pitch = -20.0F;
			act(m, label);
			Class.forName("ee.client.EEKeysClient").getMethod("send", Minecraft.class, int.class).invoke(null, m, key);
		});
		summary(60);
	}

	private static void eeUse(String label, String itemClass, int arrows) {
		then(5, m -> {
			int id = itemByClass(itemClass);
			if (id < 0) { skip(label + ": no " + itemClass); return; }
			nextCell(m);
			give(m, id, 0, 1);
			if (arrows > 0) give(m, 262, 0, arrows);
		});
		then(30, m -> {
			if (!select(m, itemByClass(itemClass))) { skip(label + " not held"); return; }
			m.player.yaw = 0.0F;
			m.player.pitch = -20.0F;
			act(m, label);
			m.interactionManager.interactItem(m.player, m.world, m.player.inventory.getSelectedItem());
		});
		summary(60);
	}

	/**
	 * {@code clicks} right clicks 21 ticks apart (a gun ignores a click under 20 ticks after a reload step); the action
	 * is marked on the last one (the shot).
	 */
	private static void weapon(String label, String field, String ammoField, int clicks) {
		then(5, m -> {
			Item w = weaponItem(field);
			if (w == null) { skip(label + ": no " + field); return; }
			nextCell(m);
			give(m, w.id, 0, field.equals("dynamite") || field.equals("javelin") ? 4 : 1);
			Item ammo = ammoField == null ? null : weaponItem(ammoField);
			if (ammo != null) give(m, ammo.id, 0, 8);
		});
		for (int c = 1; c <= clicks; c++) {
			boolean last = c == clicks;
			then(last ? 30 : 21, m -> {
				Item w = weaponItem(field);
				if (w == null || !select(m, w.id)) { if (last) skip(label + " not held"); return; }
				m.player.yaw = 0.0F;
				m.player.pitch = -10.0F;
				if (last) act(m, label);
				m.interactionManager.interactItem(m.player, m.world, m.player.inventory.getSelectedItem());
			});
		}
		summary(60);
	}

	private static void cart(String label, String field, boolean rail) {
		int[] bx = new int[1];
		then(5, m -> {
			Item item = (Item) Class.forName("railcraft.common.Railcraft").getField(field).get(null);
			if (item == null) { skip(label + ": no " + field); return; }
			bx[0] = nextCell(m);
			if (rail) cmd(m, "setblock " + bx[0] + " " + (y0 + 1) + " " + (z0 + 2) + " 66");
			give(m, item.id, 0, 1);
		});
		then(30, m -> {
			Item item = (Item) Class.forName("railcraft.common.Railcraft").getField(field).get(null);
			if (!select(m, item.id)) { skip(label + " not held"); return; }
			act(m, label);
			if (rail) use(m, bx[0], y0 + 1, z0 + 2, 1);
			else use(m, bx[0], y0, z0 + 2, 1);
		});
		summary(60);
	}

	/** Cast, let the bobber land, reel in; then a cast reeled in before the server's bobber arrives. */
	private static void fishing() {
		then(5, m -> {
			int bx = nextCell(m);
			cmd(m, "fill " + (bx - 1) + " " + y0 + " " + (z0 + 4) + " " + (bx + 1) + " " + y0 + " " + (z0 + 6) + " 9");
			give(m, 346, 0, 1);
		});
		then(30, m -> {
			if (!select(m, 346)) { skip("fishing rod not held"); return; }
			m.player.yaw = 0.0F;
			m.player.pitch = 10.0F;
			act(m, "fish_cast");
			m.interactionManager.interactItem(m.player, m.world, m.player.inventory.getSelectedItem());
		});
		then(40, m -> PredictBench.log("fish: hook " + hook(m)));
		then(1, m -> {
			act(m, "fish_reel");
			m.interactionManager.interactItem(m.player, m.world, m.player.inventory.getSelectedItem());
			PredictBench.log("fish: after reel, hook " + hook(m));
		});
		summary(40);
		then(1, m -> {
			act(m, "fish_cast_quick_reel");
			m.interactionManager.interactItem(m.player, m.world, m.player.inventory.getSelectedItem());
			m.interactionManager.interactItem(m.player, m.world, m.player.inventory.getSelectedItem());
		});
		summary(40);
		then(1, m -> {
			act(m, "fish_cast2");
			m.interactionManager.interactItem(m.player, m.world, m.player.inventory.getSelectedItem());
		});
		then(30, m -> PredictBench.log("fish: hook " + hook(m)));
		then(1, m -> m.interactionManager.interactItem(m.player, m.world, m.player.inventory.getSelectedItem()));
		summary(40);
	}

	private static String hook(Minecraft m) {
		Entity h = m.player.fishHook;
		return h == null ? "none" : "e" + h.id + (h.dead ? " (dead)" : "") + " in world " + m.world.entities.contains(h);
	}

	// ------------------------------------------------------------------ helpers

	private static void act(Minecraft mc, String label) {
		current = label;
		PredictBench.markAction();
		PredictBench.log("ACTION " + label);
	}

	/** After {@code delay} ticks: ghosts still pending, and the projectile / vehicle entities near the player. */
	private static void summary(int delay) {
		then(delay, m -> {
			Map<String, Integer> counts = new TreeMap<>();
			for (Object o : m.world.entities) {
				if (!(o instanceof Entity e) || e == m.player || e.dead || e instanceof net.minecraft.entity.LivingEntity
					|| e instanceof net.minecraft.entity.ItemEntity || e.getSquaredDistance(m.player) > 64 * 64) continue;
				counts.merge(e.getClass().getSimpleName(), 1, Integer::sum);
			}
			PredictBench.log("SUMMARY " + current + ": pending ghosts " + GhostEntities.pending() + ", entities " + counts);
		});
	}

	private static Item weaponItem(String field) {
		try {
			return (Item) Class.forName("com.balkonsweaponmod.WeaponMod").getField(field).get(null);
		} catch (ReflectiveOperationException e) {
			return null;
		}
	}

	private static int nextCell(Minecraft mc) {
		int bx = x0 + 4 * cell++;
		cmd(mc, "teleport " + bx + ".5 " + (y0 + 1) + " " + z0 + ".5");
		mc.player.yaw = 0.0F;
		mc.player.pitch = 35.0F;
		cmd(mc, "clear");
		return bx;
	}

	private static void skip(String what) {
		PredictBench.log("skipped: " + what);
	}

	private static void cmd(Minecraft mc, String command) {
		mc.player.sendChatMessage("/" + command);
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

	private static void use(Minecraft mc, int x, int y, int z, int side) {
		mc.interactionManager.interactBlock(mc.player, mc.world, mc.player.inventory.getSelectedItem(), x, y, z, side);
	}

	private static int itemByClass(String name) {
		for (Item item : Item.ITEMS) {
			if (item != null && item.getClass().getName().equals(name)) return item.id;
		}
		return -1;
	}
}
