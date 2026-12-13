package com.periut.retroapi.gamemode.debug;

import com.periut.retroapi.RetroAPI;
import com.periut.retroapi.gamemode.RetroGameModes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.ConnectScreen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.input.Input;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;

import java.util.ArrayList;
import java.util.List;

/**
 * Scripted creative-flight toggle test, inert unless {@code -Dretroapi.flightbench=<host:port>} is set.
 *
 * <p>Joins the server (the player must be an op), switches to creative, builds a stone pad in the sky and
 * double-taps jump in each way a player does: quick taps, tap-then-hold, to start and to stop, and a
 * landing. Each step logs one {@code [FBENCH] step} line with the expected and actual client flight state,
 * how often it flipped, and every server position correction; then it sends {@code /say fbench-<step>} so
 * the server log shows, in packet order, which flight state the server held at the same point (the server
 * logs its changes with {@code -Dretroapi.flightbench.log=true}).
 */
public final class FlightBench {
	private FlightBench() {
	}

	public static final String SERVER = System.getProperty("retroapi.flightbench");
	public static final boolean ACTIVE = SERVER != null;

	private static boolean jump, sneak;

	static final class BenchInput extends Input {
		@Override
		public void update(PlayerEntity player) {
			this.movementForward = 0;
			this.movementSideways = 0;
			this.jumping = jump;
			this.sneaking = sneak;
		}
	}

	/** One scripted step: input by tick, then a settle period, then the check. */
	private record Step(String name, int ticks, boolean expect, Script script) {
	}

	@FunctionalInterface
	private interface Script {
		void tick(int t);
	}

	private static final List<Step> steps = new ArrayList<>();
	private static int stage, wait, index = -1, tick;
	private static int bx, by, bz;
	private static boolean lastFlying;
	private static int flips, snaps, fails;
	private static double maxSnap, minY;

	private static void log(String message) {
		RetroAPI.LOGGER.info("[FBENCH] " + message);
	}

	/** Quick double-tap: 2 ticks down, 2 up, 2 down, release. */
	private static void quick(int t) {
		jump = t == 0 || t == 1 || t == 4 || t == 5;
	}

	/** Tap, then hold the second press for {@code hold} ticks. */
	private static Script tapHold(int hold) {
		return t -> jump = t == 0 || t == 1 || (t >= 4 && t < 4 + hold);
	}

	private static void build() {
		// Settle long enough for any reply to come back at 1000 ms (20 ticks) and the server's view to follow.
		int settle = 80;
		steps.add(new Step("quick_start", settle, true, FlightBench::quick));
		steps.add(new Step("quick_stop", settle, false, FlightBench::quick));
		steps.add(new Step("hold_start", settle, true, tapHold(12)));
		steps.add(new Step("hold_stop", settle, false, tapHold(12)));
		steps.add(new Step("quick_start2", settle, true, FlightBench::quick));
		// Descend by sneaking until the pad stops it: touching down ends flight, as in modern.
		steps.add(new Step("land", settle + 40, false, t -> sneak = t < 60));
		steps.add(new Step("tap_hold_long", settle, true, tapHold(30)));
		steps.add(new Step("quick_stop2", settle, false, FlightBench::quick));
		// Land on momentum: sneak down, let go just above the pad and drift onto it. The server's replay has no
		// downward speed left by then, so only the client sees the touch-down. Then take off again.
		for (int i = 0; i < 3; i++) {
			steps.add(new Step("rise" + i, settle, true, t -> jump = t < 2 || (t >= 4 && t < 14)));
			steps.add(new Step("drift_land" + i, settle + 40, false, t -> sneak = t < 100 && !reachedPad()));
			steps.add(new Step("after_drift_start" + i, settle, true, FlightBench::quick));
			steps.add(new Step("after_drift_stop" + i, settle, false, FlightBench::quick));
		}
		// Human timing: the second press lands later in the jump (falling, close to the ground), then is let go.
		for (int second = 3; second <= 7; second++) {
			for (int len = 1; len <= 3; len++) {
				if (second <= len) {
					continue;   // no release between the presses: one long press, not a double-tap
				}
				final int s2 = second, l = len;
				steps.add(new Step("late" + s2 + "_len" + l, settle, true, t -> jump = t < l || (t >= s2 && t < s2 + l)));
				steps.add(new Step("stop" + s2 + "_len" + l, settle, false, t -> jump = t < l || (t >= s2 && t < s2 + l)));
			}
		}
	}

	private static Minecraft game;

	/** Close enough above the pad that the flight's remaining momentum carries the player onto it. */
	private static boolean reachedPad() {
		return game.player.boundingBox.minY < by + 0.3;
	}

	public static void tick(Minecraft mc) {
		game = mc;
		try {
			tick0(mc);
		} catch (Throwable t) {
			RetroAPI.LOGGER.error("[FBENCH] threw", t);
		}
	}

	private static void cmd(Minecraft mc, String command) {
		mc.player.sendChatMessage(command);
	}

	private static void tick0(Minecraft mc) {
		switch (stage) {
			case 0 -> {
				if (++wait > 40) {
					String[] a = SERVER.split(":");
					mc.setScreen(new ConnectScreen(mc, a[0], Integer.parseInt(a[1])));
					stage = 1;
					wait = 0;
				}
			}
			case 1 -> {
				if (mc.world != null && mc.world.isRemote && mc.player != null) {
					wait++;
					if (wait == 100) {
						bx = MathHelper.floor(mc.player.x);
						bz = MathHelper.floor(mc.player.z);
						by = 110;
						cmd(mc, "/gamemode creative");
					} else if (wait == 105) {
						cmd(mc, "/fill " + (bx - 4) + " " + (by - 1) + " " + (bz - 4) + " " + (bx + 4) + " " + (by - 1) + " " + (bz + 4) + " stone");
					} else if (wait == 110) {
						cmd(mc, "/teleport " + mc.player.name + " " + (bx + 0.5) + " " + by + " " + (bz + 0.5));
					} else if (wait > 120 && wait % 40 == 0 && !RetroGameModes.mayFly(mc.player.name)) {
						cmd(mc, "/gamemode creative");   // the first one can arrive before the server lets us use commands
					} else if (wait > 200 && RetroGameModes.mayFly(mc.player.name)) {
						build();
						mc.player.input = new BenchInput();
						lastFlying = RetroGameModes.isFlying(mc.player.name);
						log("joined, pad " + bx + " " + by + " " + bz + " flying=" + lastFlying + " ping="
							+ System.getProperty("retroapi.flightbench.ping", "?"));
						stage = 2;
					}
				} else if (++wait > 20 * 180) {
					log("never got into the world");
					stage = 4;
				}
			}
			case 2 -> run(mc);
			case 3 -> {
				if (++wait > 60) {
					log("done fails=" + fails);
					if (mc.world != null) {
						mc.world.disconnect();
					}
					mc.setWorld(null);
					mc.setScreen(new TitleScreen());
					stage = 4;
					wait = 0;
				}
			}
			case 4 -> {
				if (++wait > 20) {
					stage = 5;
					mc.scheduleStop();
				}
			}
			default -> {
			}
		}
	}

	private static void run(Minecraft mc) {
		if (mc.world == null || mc.player == null) {
			log("lost the world");
			stage = 4;
			return;
		}
		if (!(mc.player.input instanceof BenchInput)) {
			mc.player.input = new BenchInput();
		}
		boolean flying = RetroGameModes.isFlying(mc.player.name);
		if (flying != lastFlying) {
			flips++;
			log("t" + tick + " flying " + lastFlying + " -> " + flying + " y=" + String.format("%.2f", mc.player.boundingBox.minY));
			lastFlying = flying;
		}
		minY = Math.min(minY, mc.player.boundingBox.minY);

		if (index >= 0 && index < steps.size()) {
			Step s = steps.get(index);
			s.script.tick(tick);
			if (++tick < s.ticks) {
				return;
			}
			boolean ok = flying == s.expect && flips == 1 && snaps == 0;
			if (!ok) {
				fails++;
			}
			log(String.format("step %s %s expect=%s client=%s flips=%d snaps=%d maxSnap=%.2f y=%.2f minY=%.2f onGround=%s",
				s.name, ok ? "PASS" : "FAIL", s.expect, flying, flips, snaps, maxSnap,
				mc.player.boundingBox.minY, minY, mc.player.onGround));
			// Packet order puts this after everything the step sent; the server log shows its state here.
			cmd(mc, "/say fbench-" + s.name + "-client-" + flying);
		}
		index++;
		tick = 0;
		jump = false;
		sneak = false;
		flips = 0;
		snaps = 0;
		maxSnap = 0;
		minY = mc.player.boundingBox.minY;
		if (index >= steps.size()) {
			stage = 3;
			wait = 0;
		}
	}

	/** A server position packet, before the client applies it. */
	public static void onServerPosition(Minecraft mc, double x, double feetY, double z) {
		if (stage != 2 || mc.player == null) {
			return;
		}
		double d = Math.sqrt(Math.pow(x - mc.player.x, 2) + Math.pow(feetY - mc.player.boundingBox.minY, 2)
			+ Math.pow(z - mc.player.z, 2));
		snaps++;
		maxSnap = Math.max(maxSnap, d);
		log(String.format("t%d SNAP d=%.3f server=(%.2f %.2f %.2f)", tick, d, x, feetY, z));
	}
}
