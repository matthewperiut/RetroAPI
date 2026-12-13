package com.periut.retronetwork.predict.debug;

import com.periut.retronetwork.predict.client.PredictClient;

import net.minecraft.client.Minecraft;
import net.minecraft.client.input.Input;
import net.minecraft.client.network.OtherPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;

/**
 * Two-client combat script ({@code -Dretronetwork.predict.bench.suite=combat}), inert otherwise. One client runs
 * with {@code -Dretronetwork.predict.bench.role=attacker}, the other with {@code victim}; they coordinate through
 * the file named by {@code -Dretronetwork.predict.bench.sync} (the attacker writes {@code phase seq x y z}).
 *
 * <p>Attacker phases: hit a pig 6 times, hit the standing victim 6 times, watch the victim walk a pattern, then
 * aim at and hit the strafing victim every 16 ticks. Every hit logs, from the frames after the click, when the
 * target first shows its hurt flash and when it first visibly moves away ({@code [PBENCH] HIT ...}). Positions
 * are logged with wall-clock ms ({@code AP} on the attacker per frame, {@code VP} on the victim per tick) so a
 * script can compare what the attacker draws with where the victim really is.
 */
public final class PredictBenchCombat {

	private PredictBenchCombat() {}

	static final String ROLE = System.getProperty("retronetwork.predict.bench.role", "attacker");
	private static final String SYNC = System.getProperty("retronetwork.predict.bench.sync");

	private static int step, wait, phaseTick, hitIndex;
	private static double baseX, baseY, baseZ;

	// ---- per hit measurement (attacker) ----
	private static LivingEntity measured;
	private static String measuredLabel;
	private static long clickNanos;
	private static double startX, startZ, dirX, dirZ, maxDisp, maxBack, lastFrameX = Double.NaN, lastFrameZ, maxFrameStep;
	private static long flashMs = -1, moveMs = -1, statusMs = -1;
	private static int measureFrames;

	// ---- victim ----
	private static String lastPhase = "";
	private static int lastSeq = -1, prevHurt;
	private static float fwd, strafe;
	private static boolean jump;
	public static long velocityNanos;
	private static double velStartX, velStartY, velStartZ;

	static final class BenchInput extends Input {
		@Override
		public void update(PlayerEntity player) {
			this.movementForward = fwd;
			this.movementSideways = strafe;
			this.jumping = jump;
			this.sneaking = false;
		}
	}

	static void log(String m) {
		PredictBench.log(m);
	}

	private static void write(String phase, int seq) {
		if (SYNC == null) return;
		try {
			Path tmp = Paths.get(SYNC + ".tmp");
			Files.write(tmp, String.format(Locale.ROOT, "%s %d %.3f %.3f %.3f", phase, seq, baseX, baseY, baseZ).getBytes(StandardCharsets.UTF_8));
			Files.move(tmp, Paths.get(SYNC), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
		} catch (IOException e) {
			log("sync write failed " + e);
		}
	}

	private static String[] read() {
		if (SYNC == null) return null;
		try {
			return new String(Files.readAllBytes(Paths.get(SYNC)), StandardCharsets.UTF_8).trim().split(" ");
		} catch (IOException e) {
			return null;
		}
	}

	/** True when the script is finished. */
	static boolean tick(Minecraft mc) {
		return "victim".equals(ROLE) ? victim(mc) : attacker(mc);
	}

	// ============================================================================================ attacker

	private static OtherPlayerEntity victimEntity(Minecraft mc) {
		for (Object o : mc.world.entities) {
			if (o instanceof OtherPlayerEntity p && p.name != null && p.name.equals(System.getProperty("retronetwork.predict.bench.victim", "TP2"))) return p;
		}
		return null;
	}

	private static LivingEntity nearestMob(Minecraft mc) {
		LivingEntity best = null;
		double bestD = 4.5;
		for (Object o : mc.world.entities) {
			if (o instanceof LivingEntity e && !(o instanceof PlayerEntity) && mc.player.getDistance(e) < bestD) {
				best = e;
				bestD = mc.player.getDistance(e);
			}
		}
		return best;
	}

	private static boolean attacker(Minecraft mc) {
		mc.player.pitch = 20.0F;
		wait++;
		switch (step) {
			case 0 -> {
				if (wait < 40) return false;
				if (victimEntity(mc) == null && wait < 20 * 120) return false;
				log("victim seen=" + (victimEntity(mc) != null));
				mc.player.yaw = 0.0F;
				PredictBench.findLand(mc);
				next();
			}
			case 1 -> {
				if (wait < 40) return false;
				baseX = MathHelper.floor(mc.player.x) + 0.5;
				baseY = mc.player.boundingBox.minY;
				baseZ = MathHelper.floor(mc.player.z) + 0.5;
				mc.player.sendChatMessage(String.format(Locale.ROOT, "/teleport %.1f %.1f %.1f", baseX, baseY, baseZ));
				write("place", 0);
				mc.player.sendChatMessage(String.format(Locale.ROOT, "/summon Pig %.1f %d %.1f", baseX - 1.5, (int) Math.round(baseY), baseZ + 2.0));
				log(String.format(Locale.ROOT, "base %.2f %.2f %.2f", baseX, baseY, baseZ));
				next();
			}
			case 2 -> {
				// pig hits
				if (wait < 50) return false;
				if (hitIndex >= 6) { hitIndex = 0; next(); return false; }
				LivingEntity pig = nearestMob(mc);
				if (pig == null) {
					StringBuilder sb = new StringBuilder();
					for (Object o : mc.world.entities) {
						if (o instanceof LivingEntity e && e != mc.player) sb.append(' ').append(e.getClass().getSimpleName()).append('@').append(String.format(Locale.ROOT, "%.1f", mc.player.getDistance(e)));
					}
					log("mob skipped: none in reach;" + sb);
					mc.player.sendChatMessage("/summon Pig " + MathHelper.floor(mc.player.x) + ".5 " + MathHelper.floor(mc.player.boundingBox.minY + 0.5) + " " + (MathHelper.floor(mc.player.z) + 2) + ".5");
					hitIndex++;
					wait = 0;
					return false;
				}
				click(mc, pig, "mob" + hitIndex++);
				wait = 20;
			}
			case 3 -> {
				// player hits, victim standing; it is put back on its spot 20 ticks before each hit
				if (wait == 30 || (hitIndex == 0 && wait == 1)) write("reset", hitIndex);
				if (wait < 40) return false;
				if (hitIndex >= 6) { hitIndex = 0; write("move", 0); next(); return false; }
				OtherPlayerEntity v = victimEntity(mc);
				if (v == null || mc.player.getDistance(v) > 4.0) { log("pvp skipped: victim " + (v == null ? "missing" : "at " + mc.player.getDistance(v))); hitIndex++; wait = 0; return false; }
				click(mc, v, "pvp" + hitIndex++);
				wait = 0;
			}
			case 4 -> {
				// victim walks its pattern; positions are logged per frame
				if (wait < 340) return false;
				write("strafe", 0);
				next();
			}
			case 5 -> {
				OtherPlayerEntity v = victimEntity(mc);
				if (v != null) aim(mc, v);
				if (wait < 20) return false;
				if (hitIndex >= 30 || wait > 20 * 60) { write("done", 0); log("strafe hits " + hitIndex); next(); return false; }
				if (v != null && wait % 16 == 0) {
					double d = Math.hypot(v.x - mc.player.x, v.z - mc.player.z);
					if (d < 3.0) click(mc, v, "mov" + hitIndex++);
					else log("mov out of reach " + String.format(Locale.ROOT, "%.2f", d));
				}
			}
			case 6 -> { if (wait > 60) return true; }
			default -> { return true; }
		}
		return false;
	}

	private static void next() {
		step++;
		wait = 0;
	}

	private static void aim(Minecraft mc, Entity e) {
		double dx = e.x - mc.player.x, dz = e.z - mc.player.z;
		mc.player.yaw = (float) (Math.atan2(dz, dx) * 180.0 / Math.PI) - 90.0F;
	}

	private static void click(Minecraft mc, LivingEntity target, String label) {
		finishMeasure();
		aim(mc, target);
		measured = target;
		measuredLabel = label;
		clickNanos = System.nanoTime();
		startX = target.x;
		startZ = target.z;
		double dx = target.x - mc.player.x, dz = target.z - mc.player.z, l = Math.sqrt(dx * dx + dz * dz);
		dirX = dx / l;
		dirZ = dz / l;
		maxDisp = 0;
		maxBack = 0;
		maxFrameStep = 0;
		lastFrameX = Double.NaN;
		flashMs = moveMs = statusMs = -1;
		measureFrames = 0;
		int hurtBefore = target.hurtTime;
		mc.player.swingHand();
		mc.interactionManager.attackEntity(mc.player, target);
		log(String.format(Locale.ROOT, "CLICK %s e%d wall=%d hurtBefore=%d hurtAfter=%d dist=%.2f", label, target.id,
			System.currentTimeMillis(), hurtBefore, target.hurtTime, Math.sqrt(target.getSquaredDistance(mc.player.x, mc.player.y, mc.player.z))));
	}

	/** Server status 2 arrived for an entity. */
	public static void onStatus(LivingEntity e) {
		if (e == measured && statusMs < 0) statusMs = (System.nanoTime() - clickNanos) / 1_000_000L;
	}

	private static void finishMeasure() {
		if (measured == null) return;
		log(String.format(Locale.ROOT, "HIT %s flash=%d status=%d move=%d maxDisp=%.3f back=%.3f maxFrameStep=%.3f frames=%d",
			measuredLabel, flashMs, statusMs, moveMs, maxDisp, maxBack, maxFrameStep, measureFrames));
		measured = null;
	}

	/** After each frame (attacker): flash, knockback and drawn position. */
	public static void afterFrame(Minecraft mc, float tickDelta) {
		if (mc.world == null || mc.player == null) return;
		if ("victim".equals(ROLE)) {
			tiltFrame(mc, tickDelta);
			return;
		}
		long now = System.nanoTime();
		if (measured != null) {
			long ms = (now - clickNanos) / 1_000_000L;
			LivingEntity t = measured;
			double x = t.lastTickX + (t.x - t.lastTickX) * tickDelta, z = t.lastTickZ + (t.z - t.lastTickZ) * tickDelta;
			if (flashMs < 0 && t.hurtTime > 0) flashMs = ms;
			double along = (x - startX) * dirX + (z - startZ) * dirZ;
			if (moveMs < 0 && along > 0.1) moveMs = ms;
			maxDisp = Math.max(maxDisp, along);
			maxBack = Math.max(maxBack, maxDisp - along);
			if (Boolean.getBoolean("retronetwork.predict.bench.trace")) log(String.format(Locale.ROOT, "KB %s %d %.3f", measuredLabel, ms, along));
			if (!Double.isNaN(lastFrameX)) maxFrameStep = Math.max(maxFrameStep, Math.hypot(x - lastFrameX, z - lastFrameZ));
			lastFrameX = x;
			lastFrameZ = z;
			measureFrames++;
			if (ms > 1300) finishMeasure();
		}
		if (step == 4 || step == 5) {
			OtherPlayerEntity v = victimEntity(mc);
			if (v != null) {
				double x = v.lastTickX + (v.x - v.lastTickX) * tickDelta, z = v.lastTickZ + (v.z - v.lastTickZ) * tickDelta;
				PredictBench.log(String.format(Locale.ROOT, (step == 4 ? "AP" : "AQ") + " %d %.4f %.4f", System.currentTimeMillis(), x, z));
			}
		}
	}

	// ============================================================================================ victim

	private static boolean tilting;

	/** Per frame while the camera hurt tilt runs: GameRenderer.applyDamageTiltEffect's own numbers. */
	static void tiltFrame(Minecraft mc, float d) {
		LivingEntity p = mc.player;
		float f = p.hurtTime - d;
		if (f < 0.0F || p.hurtTime == 0) {
			if (tilting) PredictBench.log("VT end");
			tilting = false;
			return;
		}
		tilting = true;
		float g = f / p.damagedTime;
		float tilt = (float) Math.sin(g * g * g * g * Math.PI) * 14.0F;
		PredictBench.log(String.format(Locale.ROOT, "VT %d %d %d %.2f %.3f %.3f", System.nanoTime() / 1000L, p.hurtTime, p.damagedTime,
			p.damagedSwingDir, d, tilt));
	}

	/** The direction singleplayer's damage() gives for a hit from {@code a}. */
	static float expectedDir(LivingEntity me, net.minecraft.entity.Entity a) {
		float e = (float) (Math.atan2(a.z - me.z, a.x - me.x) * 180.0 / Math.PI) - me.yaw;
		return e;
	}

	private static boolean victim(Minecraft mc) {
		if (!(mc.player.input instanceof BenchInput)) mc.player.input = new BenchInput();
		int hurt = mc.player.hurtTime;
		if (hurt > 0 && prevHurt == 0) {
			OtherPlayerEntity a = null;
			for (Object o : mc.world.entities) if (o instanceof OtherPlayerEntity op) a = op;
			log(String.format(Locale.ROOT, "TILT_START hurt=%d yaw=%.1f expectedDir=%.2f", hurt, mc.player.yaw, a == null ? Float.NaN : expectedDir(mc.player, a)));
		}
		else if (hurt > prevHurt && prevHurt > 0) log("TILT_RESTART " + prevHurt + "->" + hurt);
		prevHurt = hurt;
		if (velocityNanos != 0) {
			double moved = Math.sqrt(sq(mc.player.x - velStartX) + sq(mc.player.y - velStartY) + sq(mc.player.z - velStartZ));
			if (moved > 0.05) {
				log(String.format(Locale.ROOT, "VEL_APPLIED after %dms moved=%.3f", (System.nanoTime() - velocityNanos) / 1_000_000L, moved));
				velocityNanos = 0;
			}
		}
		for (Object o : mc.world.entities) {
			if (o instanceof OtherPlayerEntity p && p.handSwinging && p.handSwingTicks == 0) {
				log("SWING_SEEN e" + p.id + " wall=" + System.currentTimeMillis());
			}
		}
		String[] s = read();
		if (s == null || s.length < 5) return false;
		String phase = s[0];
		int seq = Integer.parseInt(s[1]);
		double bx = Double.parseDouble(s[2]), by = Double.parseDouble(s[3]), bz = Double.parseDouble(s[4]);
		boolean fresh = !phase.equals(lastPhase) || seq != lastSeq;
		if (fresh) {
			lastPhase = phase;
			lastSeq = seq;
			phaseTick = 0;
			log("phase " + phase + " " + seq + " me=e" + mc.player.id);
		}
		phaseTick++;
		// the reset before each pvp hit turns the victim a quarter, so hits come from front, side, back, side
		mc.player.yaw = "reset".equals(phase) ? 180.0F + (seq % 4) * 90.0F : 180.0F;
		fwd = strafe = 0;
		jump = false;
		switch (phase) {
			case "place", "reset" -> {
				if (fresh) mc.player.sendChatMessage(String.format(Locale.ROOT, "/teleport %.1f %.1f %.1f", bx + 1.5, by, bz + 2.0));
			}
			case "move" -> {
				int t = phaseTick % 40;
				if (t < 12) strafe = 1;
				else if (t < 16) { }
				else if (t < 28) strafe = -1;
				else if (t < 34) fwd = -1;
				else fwd = 1;
				jump = phaseTick % 80 == 20;
				logPos(mc, "VP");
			}
			case "strafe" -> {
				// strafe across the attacker's view, and walk back to the spot after a knockback (yaw 180: strafe +1 is -x)
				double cx = bx + 0.5, cz = bz + 2.0;
				strafe = (phaseTick / 10) % 2 == 0 ? 1 : -1;
				if (mc.player.x > cx + 1.5) strafe = 1;
				else if (mc.player.x < cx - 1.5) strafe = -1;
				if (mc.player.z > cz + 0.4) fwd = 1;
				else if (mc.player.z < cz - 0.4) fwd = -1;
				logPos(mc, "VQ");
			}
			case "done" -> {
				if (phaseTick > 60) return true;
			}
			default -> { }
		}
		return false;
	}

	private static void logPos(Minecraft mc, String tag) {
		PredictBench.log(String.format(Locale.ROOT, tag + " %d %.4f %.4f", System.currentTimeMillis(), mc.player.x, mc.player.z));
	}

	private static double sq(double v) {
		return v * v;
	}

	/** Victim: a velocity packet for the local player arrived (bench hook). */
	public static void onOwnVelocity(Minecraft mc) {
		velocityNanos = System.nanoTime();
		velStartX = mc.player.x;
		velStartY = mc.player.y;
		velStartZ = mc.player.z;
		log("VEL_PACKET t" + PredictClient.tickNow());
	}
}
