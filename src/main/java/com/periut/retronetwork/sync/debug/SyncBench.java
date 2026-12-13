package com.periut.retronetwork.sync.debug;

import com.periut.retroapi.movement.api.EntitySprinting;
import com.periut.retronetwork.sync.RetroSync;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.ConnectScreen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.input.Input;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.vehicle.BoatEntity;
import net.minecraft.entity.vehicle.MinecartEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.util.math.MathHelper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Scripted movement and inventory test, inert unless {@code -Dretronetwork.syncbench=move|inv|all} is given.
 * Joins {@code -Dretronetwork.syncbench.server=host:port} as an op, builds a course in the sky with commands,
 * then drives the player's input through each scenario and counts, per scenario:
 * <ul>
 * <li>{@code resets}: server position packets the client had to apply, split into {@code expected} (the bench
 *     asked for a teleport) and {@code snaps} (rubber-banding);</li>
 * <li>{@code clicks}, {@code denied} (transaction rejects) and {@code resends} (whole-window packets) for
 *     the inventory scenarios.</li>
 * </ul>
 * Each scenario ends with one {@code [SBENCH] step ...} line; the run ends with {@code [SBENCH] done}.
 */
public final class SyncBench {

	private SyncBench() {}

	public static final String MODE = System.getProperty("retronetwork.syncbench");
	public static final boolean ACTIVE = MODE != null;

	// ---- input ---------------------------------------------------------------------------------------------

	static float fwd, strafe;
	static boolean jump, sneak, sprint;

	static final class BenchInput extends Input {
		@Override
		public void update(PlayerEntity player) {
			this.movementForward = fwd;
			this.movementSideways = strafe;
			this.jumping = jump;
			this.sneaking = sneak;
			if (sneak) {
				this.movementForward *= 0.3F;
				this.movementSideways *= 0.3F;
			}
		}
	}

	// ---- script --------------------------------------------------------------------------------------------

	private record Step(String name, int ticks, Consumer<Minecraft> start, TickAction each) {}

	@FunctionalInterface
	private interface TickAction {
		void tick(Minecraft mc, int t);
	}

	private static final List<Step> steps = new ArrayList<>();
	private static int stage, wait, stepIndex = -1, stepTick;
	private static int bx, by, bz;

	/** Per step counters. */
	static final class Counts {
		int resets, expected, clicks, denied, resends, slotFixes, vehicleJerks;
		double maxSnap;
	}

	private static final Map<String, Counts> counts = new LinkedHashMap<>();
	private static Counts current = new Counts();
	private static String currentName = "join";
	private static final Map<Short, Counts> clickOwner = new HashMap<>();
	private static final List<double[]> expectTeleports = new ArrayList<>();

	private static void log(String message) {
		RetroSync.LOGGER.info("[SBENCH] " + message);
	}

	private static void cmd(Minecraft mc, String command) {
		mc.player.sendChatMessage(command);
	}

	/** A teleport the bench asked for: the reset it causes is expected, not a snap. */
	private static void teleport(Minecraft mc, double x, double y, double z) {
		expectTeleports.add(new double[] {x, y, z});
		cmd(mc, "/teleport " + mc.player.name + " " + x + " " + y + " " + z);
	}

	private static void hold(float f, float s, boolean j, boolean sn, boolean sp) {
		fwd = f; strafe = s; jump = j; sneak = sn; sprint = sp;
	}

	private static void release() {
		hold(0, 0, false, false, false);
	}

	public static void tick(Minecraft mc) {
		try {
			tick0(mc);
		} catch (Throwable t) {
			RetroSync.LOGGER.error("[SBENCH] step " + currentName + " threw", t);
		}
	}

	private static void tick0(Minecraft mc) {
		switch (stage) {
			case 0 -> {
				if (++wait > 40) {
					String[] a = System.getProperty("retronetwork.syncbench.server", "localhost:25565").split(":");
					mc.setScreen(new ConnectScreen(mc, a[0], Integer.parseInt(a[1])));
					stage = 1;
					wait = 0;
				}
			}
			case 1 -> {
				if (mc.world != null && mc.world.isRemote && mc.player != null) {
					if (++wait > 140) {
						bx = MathHelper.floor(mc.player.x) + 8;
						bz = MathHelper.floor(mc.player.z) + 4;
						by = 110;
						build();
						log("joined, base " + bx + " " + by + " " + bz + " steps=" + steps.size());
						stage = 2;
						wait = 0;
					}
				} else if (++wait > 20 * 180) {
					log("never got into the world");
					stage = 4;
				}
			}
			case 2 -> runSteps(mc);
			case 3 -> {
				if (++wait > 60) {
					summary();
					log("done");
					if (mc.world != null) mc.world.disconnect();
					mc.setWorld(null);
					// As vanilla's Quit does: a screen releases the mouse (so no frame turns a null player)
					// and replaces any death screen, which reads the player too.
					mc.setScreen(new TitleScreen());
					stage = 4;
					wait = 0;
				}
			}
			case 4 -> {
				if (++wait > 20) { stage = 5; mc.scheduleStop(); }
			}
			default -> { }
		}
	}

	private static void runSteps(Minecraft mc) {
		if (mc.world == null || mc.player == null) { log("lost the world in " + currentName); summary(); stage = 4; return; }
		if (!(mc.player.input instanceof BenchInput)) mc.player.input = new BenchInput();
		if (stepIndex >= 0 && stepIndex < steps.size()) {
			Step s = steps.get(stepIndex);
			if (s.each != null) s.each.tick(mc, stepTick);
			trackVehicle(mc);
			if (mc.player.health <= 0 && !died) { died = true; log("t" + stepTick + " " + currentName + " DIED at (" + (int) mc.player.x + " " + (int) mc.player.boundingBox.minY + " " + (int) mc.player.z + ")"); }
			if (sprint && fwd > 0) ((EntitySprinting) mc.player).setSprinting(true);
			else if (!sprint && ((EntitySprinting) mc.player).isSprinting()) ((EntitySprinting) mc.player).setSprinting(false);
			if (++stepTick < s.ticks) return;
			if (!s.name.startsWith("_")) log(String.format("%s moved %.1f blocks, now (%.2f %.2f %.2f)%s", s.name,
				Math.sqrt(Math.pow(mc.player.x - sx, 2) + Math.pow(mc.player.boundingBox.minY - sy, 2) + Math.pow(mc.player.z - sz, 2)),
				mc.player.x, mc.player.boundingBox.minY, mc.player.z, mc.player.vehicle != null ? " riding" : ""));
			finishStep();
		}
		stepIndex++;
		stepTick = 0;
		release();
		if (stepIndex >= steps.size()) {
			stage = 3;
			return;
		}
		Step s = steps.get(stepIndex);
		currentName = s.name;
		current = counts.computeIfAbsent(s.name, k -> new Counts());
		sx = mc.player.x; sy = mc.player.boundingBox.minY; sz = mc.player.z;
		if (s.start != null) s.start.accept(mc);
	}

	private static double sx, sy, sz;
	private static boolean died;

	private static final double[][] vhist = new double[3][];

	/** Rubber-banding of a ridden vehicle: a sudden change of its per-tick motion (second difference). */
	private static void trackVehicle(Minecraft mc) {
		Entity v = mc.player.vehicle;
		if (v == null) { vhist[0] = vhist[1] = vhist[2] = null; return; }
		vhist[0] = vhist[1]; vhist[1] = vhist[2]; vhist[2] = new double[] {v.x, v.y, v.z};
		if (vhist[0] == null) return;
		double j = 0;
		for (int k = 0; k < 3; k++) { double d = vhist[2][k] - 2 * vhist[1][k] + vhist[0][k]; j += d * d; }
		j = Math.sqrt(j);
		if (j > 0.2) {
			current.vehicleJerks++;
			log(String.format("t%d %s VEHICLE JERK %.3f at (%.2f %.2f %.2f)", stepTick, currentName, j, v.x, v.y, v.z));
		}
	}

	private static void finishStep() {
		release();
	}

	private static void summary() {
		Counts total = new Counts();
		for (Map.Entry<String, Counts> e : counts.entrySet()) {
			Counts c = e.getValue();
			if (e.getKey().startsWith("_")) continue;
			log(String.format("step %-14s resets=%d expected=%d snaps=%d maxSnap=%.2f clicks=%d denied=%d resends=%d slotFixes=%d vjerks=%d",
				e.getKey(), c.resets, c.expected, c.resets - c.expected, c.maxSnap, c.clicks, c.denied, c.resends, c.slotFixes, c.vehicleJerks));
			total.vehicleJerks += c.vehicleJerks;
			total.resets += c.resets; total.expected += c.expected; total.clicks += c.clicks;
			total.denied += c.denied; total.resends += c.resends; total.slotFixes += c.slotFixes;
		}
		log(String.format("TOTAL snaps=%d (resets=%d expected=%d) clicks=%d denied=%d resends=%d slotFixes=%d vjerks=%d",
			total.resets - total.expected, total.resets, total.expected, total.clicks, total.denied, total.resends, total.slotFixes, total.vehicleJerks));
	}

	// ---- hooks ---------------------------------------------------------------------------------------------

	/** A server position packet, before the client applies it. {@code feetY} is the server's feet height. */
	public static void onServerPosition(Minecraft mc, double x, double feetY, double z) {
		if (stage != 2 || mc.player == null) return;
		Counts c = current;
		c.resets++;
		double cx = mc.player.x, cy = mc.player.boundingBox.minY, cz = mc.player.z;
		double d = Math.sqrt((x - cx) * (x - cx) + (feetY - cy) * (feetY - cy) + (z - cz) * (z - cz));
		for (int i = 0; i < expectTeleports.size(); i++) {
			double[] t = expectTeleports.get(i);
			if (Math.abs(t[0] - x) < 1.5 && Math.abs(t[2] - z) < 1.5 && Math.abs(t[1] - feetY) < 3) {
				expectTeleports.remove(i);
				c.expected++;
				log(String.format("t%d %s reset (expected teleport) d=%.2f", stepTick, currentName, d));
				return;
			}
		}
		c.maxSnap = Math.max(c.maxSnap, d);
		log(String.format("t%d %s SNAP d=%.3f server=(%.3f %.3f %.3f) client=(%.3f %.3f %.3f) vehicle=%s",
			stepTick, currentName, d, x, feetY, z, cx, cy, cz, mc.player.vehicle == null ? "-" : mc.player.vehicle.getClass().getSimpleName()));
	}

	public static void onChat(String message) {
		if (stage == 2) log("chat (" + currentName + "): " + message);
		if (stage == 2 && message != null && message.contains(CHAT_PROBE)) chatEchoed = true;
	}

	// ---- vanilla server (-Dretronetwork.syncbench=vanilla) -------------------------------------------------

	private static double ux, uz;

	private static void unstick(Minecraft mc, int t) {
		if (t % 10 != 0) return;
		if (t % 20 == 0) log(String.format("t%d %s at (%.2f %.2f %.2f) v=(%.3f %.3f %.3f) ground=%s wet=%s yaw=%.0f", t, currentName,
			mc.player.x, mc.player.boundingBox.minY, mc.player.z, mc.player.velocityX, mc.player.velocityY, mc.player.velocityZ,
			mc.player.onGround, mc.player.isWet(), mc.player.yaw));
		if (t > 0 && Math.hypot(mc.player.x - ux, mc.player.z - uz) < 0.3) mc.player.yaw += 70;
		ux = mc.player.x;
		uz = mc.player.z;
	}

	private static final String CHAT_PROBE = "syncbench chat probe";
	private static boolean chatEchoed;
	private static int statsShown, listShown, f3Frames;

	/**
	 * Against a plain Beta 1.7.3 server: no commands, no course. Walks, sprints, jumps and sneaks over the natural
	 * terrain (snaps counted as usual), checks that chat comes back, that no RetroNetwork channel is ready, that
	 * the F3 network stats and the Tab list stay hidden, and how many chunks arrived around the player.
	 */
	private static void addVanillaSteps() {
		steps.add(new Step("_settle", 40, null, null));
		steps.add(new Step("channels", 2, mc -> {
			StringBuilder sb = new StringBuilder();
			for (net.ornithemc.osl.core.api.util.NamespacedIdentifier c : java.util.List.of(
					com.periut.retronetwork.predict.PredictChannels.PREDICT, com.periut.retronetwork.predict.PredictChannels.PREDICT_ACK,
					com.periut.retronetwork.stats.StatsChannels.PING, com.periut.retronetwork.sync.SyncChannels.CLICK,
					com.periut.retronetwork.chunk.ChunkChannels.ACK, com.periut.retronetwork.playerlist.PlayerListChannels.ECHO,
					com.periut.retronetwork.modsync.ModSyncNet.BATCH)) {
				if (net.ornithemc.osl.networking.api.client.ClientPlayNetworking.isPlayReady(c)) sb.append(' ').append(c);
			}
			log("vanilla: ready channels:" + (sb.length() == 0 ? " none" : sb.toString())
				+ " serverPredicts=" + com.periut.retronetwork.predict.client.PredictClient.serverPredicts()
				+ " retroapiServer=" + com.periut.retroapi.network.RetroWire.serverExtended());
		}, null));
		// natural terrain: turn away whenever 10 ticks got the player less than 0.3 blocks anywhere (water is ~0.7)
		steps.add(new Step("walk", 100, null, (mc, t) -> { unstick(mc, t); hold(1, 0, false, false, false); }));
		steps.add(new Step("sprintjump", 100, null, (mc, t) -> { unstick(mc, t); hold(1, 0, true, false, true); }));
		steps.add(new Step("strafe", 60, null, (mc, t) -> { unstick(mc, t); hold(1, (t / 10) % 2 == 0 ? 1 : -1, t % 7 == 0, false, true); }));
		steps.add(new Step("sneak", 40, null, (mc, t) -> { unstick(mc, t); hold(1, 0, false, true, false); }));
		steps.add(new Step("back", 100, mc -> mc.player.yaw += 180, (mc, t) -> { unstick(mc, t); hold(1, 0, t % 10 == 0, false, true); }));
		steps.add(new Step("chat", 60, mc -> { chatEchoed = false; cmd(mc, CHAT_PROBE); },
			(mc, t) -> { if (t == 59) log("vanilla: chat echo " + (chatEchoed ? "received" : "MISSING")); }));
		steps.add(new Step("f3", 100, mc -> { mc.options.debugHud = true; statsShown = listShown = f3Frames = 0; }, (mc, t) -> {
			// what the F3 overlay and the Tab list would draw this tick
			f3Frames++;
			if (com.periut.retronetwork.stats.client.StatsClient.poll()) statsShown++;
			if (com.periut.retronetwork.playerlist.client.PlayerListClient.hasList()) listShown++;
			if (t == 60) log("vanilla: screenshot " + net.minecraft.client.Screenshot.take(Minecraft.getRunDirectory(), mc.displayWidth, mc.displayHeight));
			if (t == 99) {
				mc.options.debugHud = false;
				log("vanilla: f3 stats shown " + statsShown + "/" + f3Frames + " ticks, player list available " + listShown + "/" + f3Frames);
			}
		}));
		steps.add(new Step("chunks", 2, mc -> {
			int cx = MathHelper.floor(mc.player.x) >> 4, cz = MathHelper.floor(mc.player.z) >> 4, have = 0, total = 0;
			for (int dx = -4; dx <= 4; dx++) for (int dz = -4; dz <= 4; dz++) {
				total++;
				if (!mc.world.getChunk(cx + dx, cz + dz).isEmpty()) have++;
			}
			log("vanilla: chunks loaded " + have + "/" + total + " within 4 of the player, health " + mc.player.health);
		}, null));
	}

	public static void onClick(short actionType, int syncId, int slot, int button, boolean shift) {
		if (stage != 2) return;
		current.clicks++;
		clickOwner.put(actionType, current);
	}

	public static void onAck(int syncId, short actionType, boolean accepted) {
		if (stage != 2 || accepted) return;
		Counts c = clickOwner.getOrDefault(actionType, current);
		c.denied++;
		log("t" + stepTick + " " + currentName + " DENIED action " + actionType + " window " + syncId);
	}

	public static void onWindowContents(int syncId) {
		if (stage != 2) return;
		current.resends++;
	}

	public static void onSlotFix(int syncId, int slot) {
		if (stage != 2) return;
		log("t" + stepTick + " " + currentName + " slot update window " + syncId + " slot " + slot);
		current.slotFixes++;
	}

	// ---- course --------------------------------------------------------------------------------------------

	private static String xyz(int x, int y, int z) {
		return x + " " + y + " " + z;
	}

	private static void build() {
		steps.clear();
		boolean move = MODE.equals("move") || MODE.equals("all");
		boolean inv = MODE.equals("inv") || MODE.equals("all");
		if (MODE.equals("vanilla")) {
			addVanillaSteps();
			return;
		}
		int floor = by - 1;
		List<String> setup = new ArrayList<>();
		setup.add("/gamerule sprinting true");
		setup.add("/gamerule swimming true");
		if (move) {
			setup.add("/fill " + xyz(bx - 2, floor, bz - 4) + " " + xyz(bx + 20, floor, bz + 44) + " stone");
			// the fly lane: "fly" covers about 57 blocks from bz, so it lands on floor, not 30 blocks down
			setup.add("/fill " + xyz(bx - 2, floor, bz + 45) + " " + xyz(bx + 3, floor, bz + 80) + " stone");
			// L1 stairs up toward +z, then a landing
			int l1 = bx + 3;
			for (int k = 0; k < 6; k++) {
				if (k > 0) setup.add("/fill " + xyz(l1, by, bz + 4 + k) + " " + xyz(l1, by + k - 1, bz + 4 + k) + " planks");
				setup.add("/setblock " + xyz(l1, by + k, bz + 4 + k) + " 53:2");
			}
			setup.add("/fill " + xyz(l1 - 1, by, bz + 10) + " " + xyz(l1 + 1, by + 5, bz + 16) + " planks");
			// L2 full-block steps, two deep (step assist)
			int l2 = bx + 6;
			for (int k = 0; k < 6; k++) {
				setup.add("/fill " + xyz(l2, by, bz + 4 + 2 * k) + " " + xyz(l2, by + k, bz + 5 + 2 * k) + " stone");
			}
			// L3 pool, surface level with the floor, with a low roof halfway
			setup.add("/fill " + xyz(bx + 8, by - 6, bz) + " " + xyz(bx + 12, floor, bz + 40) + " stone");
			setup.add("/fill " + xyz(bx + 9, by - 5, bz + 1) + " " + xyz(bx + 11, floor, bz + 39) + " water");
			setup.add("/fill " + xyz(bx + 9, by - 2, bz + 24) + " " + xyz(bx + 11, by - 2, bz + 28) + " glass");
			// L4 ladder column
			int l4 = bx + 14;
			setup.add("/fill " + xyz(l4, by, bz + 6) + " " + xyz(l4, by + 15, bz + 6) + " stone");
			setup.add("/fill " + xyz(l4, by, bz + 5) + " " + xyz(l4, by + 15, bz + 5) + " 65:2");
			// L5 powered rails with torches beside them, a block at the start to push off
			int l5 = bx + 17;
			setup.add("/setblock " + xyz(l5, by, bz - 1) + " stone");
			for (int z = 0; z <= 40; z += 7) setup.add("/setblock " + xyz(l5 + 1, by, bz + z) + " 76:5");
			setup.add("/fill " + xyz(l5, by, bz) + " " + xyz(l5, by, bz + 40) + " 27");
			setup.add("/setblock " + xyz(l5, by, bz + 41) + " stone");
		}
		steps.add(new Step("_setup", setup.size() * 3 + 60, mc -> { }, (mc, t) -> {
			if (t % 3 == 0 && t / 3 < setup.size()) cmd(mc, setup.get(t / 3));
		}));
		if (move) addMoveSteps();
		if (inv) addInvSteps();
		String only = System.getProperty("retronetwork.syncbench.only");
		if (only != null && only.isEmpty()) only = null;
		if (only != null) {
			List<String> keep = List.of(only.split(","));
			steps.removeIf(st -> {
				String n = st.name.replaceFirst("^_", "");
				if (n.equals("setup") || n.equals("give") || n.equals("open") || n.equals("close")) return false;
				for (String k : keep) if (n.startsWith(k)) return false;
				return true;
			});
		}
	}

	private static Consumer<Minecraft> goTo(double x, double y, double z, float yaw) {
		return mc -> {
			teleport(mc, x, y, z);
			mc.player.yaw = yaw;
			mc.player.pitch = 0;
		};
	}

	private static void settle(String name, double x, double y, double z) {
		steps.add(new Step("_" + name + "_tp", 40, goTo(x, y, z, 0), (mc, t) -> mc.player.yaw = 0));
	}

	private static void addMoveSteps() {
		double l0 = bx + 0.5;
		settle("walk", l0, by, bz + 0.5);
		steps.add(new Step("walk", 60, null, (mc, t) -> { mc.player.yaw = 0; hold(1, 0, false, false, false); }));
		settle("sprint", l0, by, bz + 0.5);
		steps.add(new Step("sprint", 50, null, (mc, t) -> { mc.player.yaw = 0; hold(1, 0, false, false, true); }));
		settle("sprintjump", l0, by, bz + 0.5);
		steps.add(new Step("sprintjump", 50, null, (mc, t) -> { mc.player.yaw = 0; hold(1, 0, true, false, true); }));
		settle("strafe", l0, by, bz + 0.5);
		steps.add(new Step("strafe", 40, null, (mc, t) -> { mc.player.yaw = 0; hold(1, (t / 10) % 2 == 0 ? 1 : -1, t % 7 == 0, false, true); }));

		double l1 = bx + 3.5;
		settle("stairs", l1, by, bz + 0.5);
		steps.add(new Step("stairs", 50, null, (mc, t) -> { mc.player.yaw = 0; hold(1, 0, false, false, true); }));
		settle("stairsjump", l1, by, bz + 0.5);
		steps.add(new Step("stairsjump", 50, null, (mc, t) -> { mc.player.yaw = 0; hold(1, 0, true, false, true); }));
		settle("stairsdown", l1, by + 6, bz + 12.5);
		steps.add(new Step("stairsdown", 50, null, (mc, t) -> { mc.player.yaw = 180; hold(1, 0, false, false, true); }));

		double l2 = bx + 6.5;
		settle("stepup", l2, by, bz + 0.5);
		steps.add(new Step("stepup", 70, null, (mc, t) -> { mc.player.yaw = 0; hold(1, 0, false, false, false); }));
		settle("stepupsprint", l2, by, bz + 0.5);
		steps.add(new Step("stepupsprint", 50, null, (mc, t) -> { mc.player.yaw = 0; hold(1, 0, false, false, true); }));

		double l3 = bx + 10.5;
		settle("swim", l3, by - 3, bz + 1.5);
		steps.add(new Step("swim", 120, null, (mc, t) -> { mc.player.yaw = 0; mc.player.pitch = t < 20 ? 30 : 0; hold(1, 0, false, false, true); }));
		settle("swimsurface", l3, by - 1, bz + 1.5);
		steps.add(new Step("swimsurface", 80, null, (mc, t) -> { mc.player.yaw = 0; hold(1, 0, true, false, false); }));
		settle("swimtp", l3, by - 3, bz + 1.5);
		steps.add(new Step("swimtp", 110, null, (mc, t) -> {
			// teleport mid-swim (swim pose, eye height 0.4), then swim on and teleport again
			mc.player.yaw = t < 40 ? 0 : 180;
			mc.player.pitch = 15;
			hold(1, 0, false, false, true);
			if (t == 40) teleport(mc, l3, by - 3, bz + 30.5);
			if (t == 39) log("swimtp: swimming=" + ((com.periut.retroapi.movement.api.EntitySwimming) mc.player).isVisuallySwimming());
			if (t == 80) { log("swimtp: swimming=" + ((com.periut.retroapi.movement.api.EntitySwimming) mc.player).isVisuallySwimming()); teleport(mc, l3, by - 3, bz + 4.5); }
		}));

		double l4 = bx + 14.5;
		settle("ladder", l4, by, bz + 3.5);
		steps.add(new Step("ladder", 110, null, (mc, t) -> { mc.player.yaw = 0; hold(1, 0, t > 80 && t < 90, t > 95, false); }));
		steps.add(new Step("ladderoff", 40, null, (mc, t) -> { mc.player.yaw = 0; hold(-1, 0, false, false, false); }));

		settle("fly", l0, by, bz + 0.5);
		steps.add(new Step("fly", 140, mc -> cmd(mc, "/fly " + mc.player.name + " true"), (mc, t) -> {
			mc.player.yaw = 0;
			// double-tap jump at t 20/23, climb, cruise, sprint-fly, descend, double-tap off at 120/123
			boolean j = t == 20 || t == 23 || (t > 26 && t < 40) || t == 120 || t == 123;
			hold(t > 30 && t < 110 ? 1 : 0, 0, j, t > 95 && t < 110, t > 60 && t < 95);
		}));
		steps.add(new Step("flyland", 40, mc -> cmd(mc, "/fly " + mc.player.name + " false"), null));

		double l5 = bx + 17.5;
		settle("minecart", l5 - 1, by, bz + 1.5);
		steps.add(new Step("minecart", 200, mc -> cmd(mc, "/summon Minecart " + l5 + " " + (by + 0.2) + " " + (bz + 0.5)), (mc, t) -> {
			if (t == 15 || t == 30) ride(mc, MinecartEntity.class);
			hold(t > 20 && t < 60 ? 1 : 0, 0, false, false, false);
		}));
		steps.add(new Step("minecartoff", 40, mc -> ride(mc, MinecartEntity.class), null));

		settle("boat", bx + 8.5, by, bz + 1.5);
		steps.add(new Step("boat", 160, mc -> cmd(mc, "/summon Boat " + l3 + " " + by + " " + (bz + 3.5)), (mc, t) -> {
			if (t == 15 || t == 30) ride(mc, BoatEntity.class);
			mc.player.yaw = 0;
			hold(t > 25 && t < 140 ? 1 : 0, 0, false, false, false);
		}));
		steps.add(new Step("boatoff", 40, mc -> ride(mc, BoatEntity.class), null));

		settle("teleport", l0, by, bz + 0.5);
		steps.add(new Step("teleport", 120, null, (mc, t) -> {
			mc.player.yaw = 0;
			hold(1, 0, false, false, t > 60);
			if (t == 10) teleport(mc, l0, by, bz + 20.5);
			if (t == 30) teleport(mc, l0, by, bz + 2.5);
			if (t == 31) teleport(mc, l0, by, bz + 12.5);
			if (t == 70) teleport(mc, l0 + 2, by, bz + 2.5);
			if (t == 90) teleport(mc, l0, by + 5, bz + 6.5);
		}));

		settle("lagspike", l0, by, bz + 0.5);
		steps.add(new Step("lagspike", 120, null, (mc, t) -> {
			mc.player.yaw = 0;
			hold(1, 0, t > 60 && t < 70, false, t > 40);
			if (t == 15) sleep(700);
			if (t == 50) sleep(2500);
		}));
	}

	private static void sleep(int ms) {
		try {
			Thread.sleep(ms);
		} catch (InterruptedException ignored) {
		}
	}

	private static void ride(Minecraft mc, Class<? extends Entity> type) {
		Entity best = null;
		double bestD = 6;
		for (Object o : mc.world.entities) {
			if (type.isInstance(o) && mc.player.getDistance((Entity) o) < bestD) {
				best = (Entity) o;
				bestD = mc.player.getDistance(best);
			}
		}
		if (best == null) {
			log(currentName + ": no " + type.getSimpleName() + " near");
			return;
		}
		boolean riding = mc.player.vehicle == best;
		if (riding != currentName.endsWith("off")) return;
		mc.interactionManager.interactEntity(mc.player, best);
		log(currentName + ": interact " + type.getSimpleName() + " " + best.id);
	}

	// ---- inventory -----------------------------------------------------------------------------------------

	private static ScreenHandler handler(Minecraft mc) {
		return mc.player.currentScreenHandler;
	}

	private static void click(Minecraft mc, int slot, int button, boolean shift) {
		ScreenHandler h = handler(mc);
		mc.interactionManager.clickSlot(h.syncId, slot, button, shift, mc.player);
	}

	/** First slot in [from, to) holding this item (any count), -1 if none. */
	private static int find(Minecraft mc, int itemId, int from, int to) {
		ScreenHandler h = handler(mc);
		for (int i = from; i < Math.min(to, h.slots.size()); i++) {
			ItemStack s = ((Slot) h.slots.get(i)).getStack();
			if (s != null && s.itemId == itemId) return i;
		}
		return -1;
	}

	private static int empty(Minecraft mc, int from, int to) {
		ScreenHandler h = handler(mc);
		for (int i = from; i < Math.min(to, h.slots.size()); i++) {
			if (((Slot) h.slots.get(i)).getStack() == null) return i;
		}
		return -1;
	}

	private static int blockId(String className) {
		for (Block b : Block.BLOCKS) {
			if (b != null && b.getClass().getSimpleName().equals(className)) return b.id;
		}
		return -1;
	}

	private static void addInvSteps() {
		List<String> gives = List.of("/clear", "/give SB1 cobblestone 64", "/give SB1 cobblestone 64", "/give SB1 cobblestone 40",
			"/give SB1 log 16", "/give SB1 iron_helmet", "/give SB1 iron_chestplate", "/give SB1 iron_leggings", "/give SB1 iron_boots",
			"/give SB1 torch 64", "/give SB1 dirt 33", "/give SB1 iron_ore 20", "/give SB1 chest 4", "/give SB1 simplebackpack:backpack",
			"/give SB1 sand 50", "/give SB1 gravel 50", "/give SB1 coal 16");
		steps.add(new Step("_give", gives.size() * 4 + 30, null, (mc, t) -> {
			if (t % 4 == 0 && t / 4 < gives.size()) cmd(mc, gives.get(t / 4));
		}));
		steps.add(new Step("_open", 20, mc -> mc.setScreen(new InventoryScreen(mc.player)), (mc, t) -> {
			if (t != 10) return;
			StringBuilder sb = new StringBuilder();
			for (int i = 0; i < mc.player.inventory.main.length; i++) {
				ItemStack st = mc.player.inventory.main[i];
				if (st != null) sb.append(' ').append(i).append('=').append(st.itemId).append('x').append(st.count);
			}
			log("inventory:" + sb);
		}));

		// shift-click: hotbar <-> main, one at a time then a burst
		steps.add(new Step("shiftclick", 60, null, (mc, t) -> {
			if (t == 0 || t == 10 || t == 20) shiftAny(mc, 36, 45);
			if (t == 30) for (int i = 0; i < 6; i++) shiftAny(mc, 9, 45);
		}));

		// right-drag: one item per crossed slot, then put the rest back
		steps.add(new Step("rightdrag", 40, null, (mc, t) -> {
			if (t != 0) return;
			int src = find(mc, 4, 9, 45);
			if (src < 0) return;
			click(mc, src, 0, false);
			for (int i = 0; i < 6; i++) {
				int e = empty(mc, 9, 45);
				if (e >= 0) click(mc, e, 1, false);
			}
			click(mc, src, 0, false);
		}));

		// left-drag on a server (RetroTweaks): pick a stack up, spread it evenly with right clicks
		steps.add(new Step("leftdrag", 40, null, (mc, t) -> {
			if (t != 0) return;
			int src = find(mc, 3, 9, 45);
			if (src < 0) return;
			click(mc, src, 0, false);
			List<Integer> targets = new ArrayList<>();
			for (int i = 9; i < 45 && targets.size() < 3; i++) if (((Slot) handler(mc).slots.get(i)).getStack() == null) targets.add(i);
			for (int k = 0; k < 10; k++) for (int e : targets) click(mc, e, 1, false);
			if (mc.player.inventory.getCursorStack() != null) click(mc, src, 0, false);
		}));

		// MouseTweaks-style drag pickup over stacks of the held kind
		steps.add(new Step("dragpickup", 40, null, (mc, t) -> {
			if (t == 0) {
				int src = -1, least = 65;
				for (int i = 9; i < 45; i++) { ItemStack st = ((Slot) handler(mc).slots.get(i)).getStack(); if (st != null && st.itemId == 4 && st.count < least) { least = st.count; src = i; } }
				if (src >= 0) click(mc, src, 1, false); // half of the smallest stack
			}
			if (t == 2 || t == 4 || t == 6) {
				ItemStack cursor = mc.player.inventory.getCursorStack();
				if (cursor == null) return;
				ScreenHandler h = handler(mc);
				for (int i = 9; i < 45; i++) {
					Slot s = (Slot) h.slots.get(i);
					if (s.getStack() != null && s.getStack().isItemEqual(cursor)) {
						com.periut.retrotweaks.feature.inventory.ModernClicks.dragPickUp(mc, h, s, cursor);
						break;
					}
				}
			}
			if (t == 1 || t == 3 || t == 5 || t == 7 || t == 19 || t == 24) logKind(mc, 4);
			if (t == 20) putDown(mc);
			if (t == 25) {
				// a click on every cobblestone slot: any slot the pickup left wrong is rejected here
				for (int i = 9; i < 45; i++) {
					Slot s = (Slot) handler(mc).slots.get(i);
					if (s.getStack() != null && s.getStack().itemId == 4) { click(mc, i, 0, false); click(mc, i, 0, false); }
				}
			}
		}));

		// crafting: 1 log -> planks by click, then 4 logs -> shift-craft, then sticks by shift-craft
		steps.add(new Step("crafting", 80, null, (mc, t) -> {
			if (t == 0) { int log = find(mc, 17, 9, 45); if (log < 0) return; click(mc, log, 0, false); click(mc, 1, 1, false); click(mc, log, 0, false); }
			if (t == 5) { click(mc, 0, 0, false); putDown(mc); }
			if (t == 10) { int log = find(mc, 17, 9, 45); if (log < 0) return; click(mc, log, 0, false); for (int i = 0; i < 4; i++) click(mc, 1, 1, false); click(mc, log, 0, false); }
			if (t == 15) click(mc, 0, 0, true);
			if (t == 30) { int pl = find(mc, 5, 9, 45); if (pl < 0) return; click(mc, pl, 0, false); for (int i = 0; i < 3; i++) { click(mc, 1, 1, false); click(mc, 3, 1, false); } click(mc, pl, 0, false); }
			if (t == 35) click(mc, 0, 0, true);
			if (t == 50) { for (int i = 1; i <= 4; i++) if (((Slot) handler(mc).slots.get(i)).getStack() != null) click(mc, i, 0, true); }
		}));

		// armor: click pieces on, shift them off, click on again
		steps.add(new Step("armor", 60, null, (mc, t) -> {
			int[] ids = {306, 307, 308, 309};
			if (t < 4) { int s = find(mc, ids[t], 9, 45); if (s >= 0) { click(mc, s, 0, false); click(mc, 5 + t, 0, false); if (mc.player.inventory.getCursorStack() != null) click(mc, s, 0, false); } }
			if (t == 20) for (int i = 5; i < 9; i++) click(mc, i, 0, true);
			if (t == 40) for (int k = 0; k < 4; k++) { int s = find(mc, ids[k], 9, 45); if (s >= 0) { click(mc, s, 0, false); click(mc, 5 + k, 0, false); } }
		}));

		// Simple Backpack: equip, close it with a chest, shift items into storage and back
		steps.add(new Step("backpack", 80, null, (mc, t) -> {
			ScreenHandler h = handler(mc);
			if (h.slots.size() <= 45) { if (t == 0) log("backpack: no backpack slots"); return; }
			int bp = -1;
			for (int i = 9; i < 45; i++) { ItemStack s = ((Slot) h.slots.get(i)).getStack(); if (s != null && s.getItem() != null && s.getItem().getClass().getSimpleName().contains("Backpack")) bp = i; }
			if (t == 0 && bp >= 0) { click(mc, bp, 0, false); click(mc, 45, 0, false); }
			if (t == 5) { int c = find(mc, 54, 9, 45); if (c >= 0) { click(mc, c, 0, false); click(mc, 45, 1, false); click(mc, c, 0, false); } }
			if (t == 20) { for (int k = 0; k < 4; k++) shiftAny(mc, 9, 36); }
			if (t == 40) { for (int i = 46; i < Math.min(h.slots.size(), 52); i++) if (((Slot) h.slots.get(i)).getStack() != null) click(mc, i, 0, true); }
			if (t == 55) { int s = find(mc, 12, 9, 45); int e = h.slots.size() > 47 ? 47 : -1; if (s >= 0 && e >= 0) { click(mc, s, 0, false); click(mc, e, 0, false); click(mc, e, 0, false); click(mc, s, 0, false); } }
		}));

		// Inventory Tweaks: sort the player's inventory
		steps.add(new Step("invtweaks", 60, null, (mc, t) -> {
			if (t == 0 || t == 30) invTweaksSort(mc, false);
		}));

		// NEI: put an item on the cursor through NEI, click it into the inventory, delete the next one
		steps.add(new Step("nei", 50, null, (mc, t) -> {
			if (t == 0) neiCursor(mc, new ItemStack(264, 7, 0));
			if (t == 5) { int e = empty(mc, 9, 45); if (e >= 0) click(mc, e, 0, false); }
			if (t == 10) neiCursor(mc, new ItemStack(265, 9, 0));
			if (t == 11) { int s = find(mc, 264, 9, 45); if (s >= 0) click(mc, s, 0, false); }
			if (t == 20) putDown(mc);
		}));
		steps.add(new Step("_close", 20, mc -> mc.setScreen(null), null));

		containerSteps("chest", "54", (ScreenHandler h) -> 27);
		containerSteps("ironchest", "ironchests:ironchest:0", null);
		containerSteps("macerator", "ic2:machine:3", null);
		containerSteps("furnace", "61:3", null);
		furnaceSteps();
		containerSteps("autoworkbench", "buildcraft:auto_workbench", null);
	}

	private static void containerSteps(String name, String block, java.util.function.ToIntFunction<ScreenHandler> unused) {
		int[] pos = new int[3];
		steps.add(new Step("_" + name + "_place", 30, mc -> {
			pos[0] = MathHelper.floor(mc.player.x) + 2;
			pos[1] = MathHelper.floor(mc.player.boundingBox.minY);
			pos[2] = MathHelper.floor(mc.player.z);
			cmd(mc, "/setblock " + xyz(pos[0], pos[1], pos[2]) + " " + block + " replace");
		}, (mc, t) -> {
			if (t == 20) mc.interactionManager.interactBlock(mc.player, mc.world, mc.player.inventory.getSelectedItem(), pos[0], pos[1], pos[2], 1);
		}));
		steps.add(new Step(name, 100, null, (mc, t) -> {
			ScreenHandler h = handler(mc);
			if (h == mc.player.playerScreenHandler) { if (t == 0) log(name + ": no window opened"); return; }
			int n = h.slots.size(), own = n - 36;
			if (t == 0) log(name + ": window " + h.getClass().getSimpleName() + " slots=" + n);
			if (t == 2) { int ore = find(mc, 15, own, n); if (ore >= 0) { click(mc, ore, 0, false); click(mc, 0, 1, false); click(mc, ore, 0, false); } }
			if (t == 5) for (int k = 0; k < 5; k++) shiftAny(mc, own, n);
			if (t == 25) for (int k = 0; k < 5; k++) shiftAny(mc, 0, own);
			if (t == 45) { for (int k = 0; k < 3; k++) shiftAny(mc, own, n); }
			if (t == 50) invTweaksSort(mc, true);
			if (t == 70) for (int i = 0; i < own; i++) if (((Slot) h.slots.get(i)).getStack() != null) click(mc, i, 0, true);
			if (t == 85) putDown(mc);
		}));
		steps.add(new Step("_" + name + "_close", 20, mc -> { mc.player.closeHandledScreen(); mc.setScreen(null); }, (mc, t) -> {
			if (t == 10) mc.setScreen(new InventoryScreen(mc.player));
			if (t == 18) mc.setScreen(null);
		}));
	}

	private static void logKind(Minecraft mc, int id) {
		StringBuilder sb = new StringBuilder();
		ScreenHandler h = handler(mc);
		for (int i = 0; i < h.slots.size(); i++) { ItemStack st = ((Slot) h.slots.get(i)).getStack(); if (st != null && st.itemId == id) sb.append(' ').append(i).append('=').append(st.count); }
		ItemStack c = mc.player.inventory.getCursorStack();
		log("t" + stepTick + " " + currentName + " item " + id + ":" + sb + " cursor=" + (c == null ? "-" : c.itemId + "x" + c.count));
	}

	/** A lit furnace: take the output while it is still smelting, as players do. */
	private static void furnaceSteps() {
		int[] pos = new int[3];
		steps.add(new Step("_smelt_place", 30, mc -> {
			pos[0] = MathHelper.floor(mc.player.x) - 2;
			pos[1] = MathHelper.floor(mc.player.boundingBox.minY);
			pos[2] = MathHelper.floor(mc.player.z);
			cmd(mc, "/setblock " + xyz(pos[0], pos[1], pos[2]) + " 61:3 replace");
		}, (mc, t) -> {
			if (t == 20) mc.interactionManager.interactBlock(mc.player, mc.world, mc.player.inventory.getSelectedItem(), pos[0], pos[1], pos[2], 1);
		}));
		steps.add(new Step("smelt", 400, null, (mc, t) -> {
			ScreenHandler h = handler(mc);
			if (h == mc.player.playerScreenHandler) { if (t == 0) log("smelt: no window opened"); return; }
			int n = h.slots.size();
			if (t == 1) { int ore = find(mc, 15, 3, n); if (ore >= 0) { click(mc, ore, 0, false); click(mc, 0, 0, false); putDown(mc); } }
			if (t == 3) { int coal = find(mc, 263, 3, n); if (coal >= 0) { click(mc, coal, 0, false); click(mc, 1, 0, false); putDown(mc); } }
			// grab whatever is in the output now and then, alternating plain and shift clicks
			if (t > 150 && t % 9 == 0) {
				if (((Slot) h.slots.get(2)).getStack() != null || t % 2 == 0) {
					if ((t / 9) % 2 == 0) click(mc, 2, 0, true);
					else { click(mc, 2, 0, false); putDown(mc); }
				}
			}
		}));
		steps.add(new Step("_smelt_close", 10, mc -> { mc.player.closeHandledScreen(); mc.setScreen(null); }, null));
	}

	private static void shiftAny(Minecraft mc, int from, int to) {
		ScreenHandler h = handler(mc);
		for (int i = from; i < Math.min(to, h.slots.size()); i++) {
			ItemStack s = ((Slot) h.slots.get(i)).getStack();
			if (s != null && !(h.slots.get(i) instanceof net.minecraft.screen.slot.CraftingResultSlot)) {
				click(mc, i, 0, true);
				return;
			}
		}
	}

	private static void putDown(Minecraft mc) {
		if (mc.player.inventory.getCursorStack() == null) return;
		int e = empty(mc, 9, 45);
		if (e < 0 && handler(mc) != mc.player.playerScreenHandler) e = empty(mc, handler(mc).slots.size() - 36, handler(mc).slots.size());
		if (e >= 0) click(mc, e, 0, false);
	}

	private static void invTweaksSort(Minecraft mc, boolean chest) {
		try {
			if (chest) {
				Class.forName("com.invtweaks.InvTweaks").getMethod("sortChestSection", int.class, int.class).invoke(null, 0, 9);
			} else {
				Class<?> inst = Class.forName("com.invtweaks.InvTweaks");
				Object it = inst.getMethod("getInstance").invoke(null);
				java.lang.reflect.Field cfgF = inst.getDeclaredField("cfgManager");
				cfgF.setAccessible(true);
				Object cfgManager = cfgF.get(it);
				Object cfg = cfgManager.getClass().getMethod("getConfig").invoke(cfgManager);
				Class<?> section = Class.forName("com.invtweaks.InvTweaksContainerSection");
				Object inventory = section.getField("INVENTORY").get(null);
				Class<?> sorting = Class.forName("com.invtweaks.InvTweaksHandlerSorting");
				Object handler = sorting.getConstructors()[0].newInstance(mc, cfg, inventory, 0, 9);
				sorting.getMethod("sort").invoke(handler);
			}
			log(currentName + ": invtweaks sort ran");
		} catch (Throwable e) {
			log(currentName + ": invtweaks sort failed: " + e);
		}
	}

	private static void neiCursor(Minecraft mc, ItemStack stack) {
		try {
			Class<?> c = Class.forName("codechicken.nei.client.NEIClient");
			for (java.lang.reflect.Method m : c.getMethods()) {
				if (m.getName().equals("setSlotContents") && m.getParameterCount() == 3) {
					m.invoke(null, -999, stack, false);
					log(currentName + ": nei cursor " + stack.itemId + "x" + stack.count);
					return;
				}
			}
			log(currentName + ": nei setSlotContents not found");
		} catch (Throwable e) {
			log(currentName + ": nei failed: " + e);
		}
	}
}
