package com.periut.retronetwork.predict.debug;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.util.math.MathHelper;

import java.util.Locale;

/**
 * Bench suite {@code arrows} ({@code -Dretronetwork.predict.bench.suite=arrows}, singleplayer with
 * {@code -Dretronetwork.predict.bench.sp=true}): a sky platform, a skeleton shooting at the player, then an
 * enderman teleporting in the rain. Logs per tick ({@code AT}/{@code ET}: position, velocity, tracked position)
 * and per frame ({@code AF}/{@code EF}: the drawn, interpolated position) for arrows and endermen.
 */
public final class PredictBenchArrows {

	private PredictBenchArrows() {}

	private static int step, wait;
	private static int px, pz, enderId;
	private static final int TP_COUNT = 10;
	private static final int Y = 100;
	private static final int SKELETON_TICKS = Integer.getInteger("retronetwork.predict.bench.arrowTicks", 500);
	private static final int ENDER_TICKS = Integer.getInteger("retronetwork.predict.bench.enderTicks", 400);

	private static void cmd(Minecraft mc, String c) {
		PredictBench.log("ARW cmd " + c);
		mc.player.sendChatMessage(c);
	}

	private static boolean enderman(Entity e) {
		return e.getClass().getSimpleName().contains("Enderman");
	}

	static boolean tick(Minecraft mc) {
		if (PredictBenchFeel.SP && mc.currentScreen != null) mc.setScreen(null);
		wait++;
		mc.player.yaw = 0.0F;
		mc.player.pitch = 0.0F;
		switch (step) {
			case 0 -> {
				if (wait < 40) return false;
				px = MathHelper.floor(mc.player.x);
				pz = MathHelper.floor(mc.player.z);
				cmd(mc, "/god true");
				cmd(mc, "/time set 14000");
				cmd(mc, "/weather clear");
				if (PredictBenchFeel.SP) {
					// the fill command does not reach the singleplayer world the player stands in
					for (int x = px - 12; x <= px + 12; x++) {
						for (int z = pz - 4; z <= pz + 14; z++) mc.world.setBlock(x, Y - 1, z, 1);
					}
				} else {
					cmd(mc, String.format(Locale.ROOT, "/fill %d %d %d %d %d %d stone", px - 12, Y - 1, pz - 4, px + 12, Y - 1, pz + 14));
				}
				step++;
				wait = 0;
			}
			case 1 -> {
				if (wait == 10 && PredictBenchFeel.SP) {
					// singleplayer: /tp reports success but does not move the player
					mc.player.setPosition(px + 0.5, Y + mc.player.standingEyeHeight + 0.01, pz + 0.5);
				} else if (wait == 10) {
					cmd(mc, String.format(Locale.ROOT, "/tp %.1f %d %.1f", px + 0.5, Y, pz + 0.5));
				}
				if (wait == 40) cmd(mc, String.format(Locale.ROOT, "/summon Skeleton %.1f %d %.1f", px + 0.5, Y, pz + 9.5));
				if (wait > 40) logArrows(mc);
				if (wait == 120) PredictBench.capture("arw_skel");
				if (wait % 40 == 0) {
					StringBuilder sb = new StringBuilder();
					for (Object o : mc.world.entities) {
						Entity e = (Entity) o;
						if (Math.abs(e.x - px) < 20 && Math.abs(e.z - pz) < 20) sb.append(' ').append(e.getClass().getSimpleName()).append('@').append(MathHelper.floor(e.x)).append(',').append(MathHelper.floor(e.y)).append(',').append(MathHelper.floor(e.z));
					}
					PredictBench.log(String.format(Locale.ROOT, "ARW player %.2f %.2f %.2f ents%s", mc.player.x, mc.player.y, mc.player.z, sb));
				}
				if (wait >= 40 + SKELETON_TICKS) {
					cmd(mc, "/killall");
					step++;
					wait = 0;
				}
			}
			case 2 -> {
				if (wait == 20) cmd(mc, String.format(Locale.ROOT, "/summon releasebackport:enderman %.1f %d %.1f", px + 0.5, Y, pz + 6.5));
				if (wait > 20) logArrows(mc);
				if (wait == 50) {
					double best = 4.0;
					for (Object o : mc.world.entities) {
						Entity e = (Entity) o;
						double dd = Math.hypot(e.x - (px + 0.5), e.z - (pz + 6.5));
						if (enderman(e) && dd < best) {
							best = dd;
							enderId = e.id;
						}
					}
					PredictBench.log("ARW enderman id " + enderId);
				}
				// command teleports, 16 blocks apart, every 30 ticks
				if (enderId != 0 && wait >= 60 && wait <= 60 + 30 * TP_COUNT && (wait - 60) % 30 == 0) {
					int k = (wait - 60) / 30;
					if (k == 1) PredictBench.capture("arw_tp");
					double tx = px + (k % 2 == 0 ? -7.5 : 8.5), tz = pz + 6.5;
					Entity ender = null;
					if (PredictBenchFeel.SP) {
						for (Object o : mc.world.entities) if (((Entity) o).id == enderId) ender = (Entity) o;
					}
					if (ender != null) {
						PredictBench.log("ARW sp teleport " + enderId);
						ender.setPosition(tx, Y, tz);
					} else {
						cmd(mc, String.format(Locale.ROOT, "/tp @e[type=releasebackport:enderman,sort=nearest,limit=1] %.1f %d %.1f", tx, Y, tz));
					}
				}
				// then the enderman's own teleports in the rain
				int rain = 80 + 30 * TP_COUNT;
				if (wait == rain) cmd(mc, "/weather rain");
				if (wait == rain + ENDER_TICKS) cmd(mc, "/weather clear");
				if (wait >= rain + ENDER_TICKS + 20) {
					step++;
					wait = 0;
				}
			}
			default -> { return wait > 20; }
		}
		return false;
	}

	private static void logArrows(Minecraft mc) {
		for (Object o : mc.world.entities) {
			Entity e = (Entity) o;
			if (e instanceof ArrowEntity a) {
				PredictBench.log(String.format(Locale.ROOT, "AT %d %.4f %.4f %.4f %.4f %.4f %.4f %d %d %d %d", a.id, a.x, a.y, a.z,
					a.velocityX, a.velocityY, a.velocityZ, a.trackedPosX, a.trackedPosY, a.trackedPosZ, a.owner == null ? 0 : a.owner.id));
			} else if (enderman(e)) {
				PredictBench.log(String.format(Locale.ROOT, "ET %d %.4f %.4f %.4f %d %d %d", e.id, e.x, e.y, e.z, e.trackedPosX, e.trackedPosY, e.trackedPosZ));
			}
		}
	}

	public static void afterFrame(Minecraft mc, float d) {
		if (!"arrows".equals(PredictBench.SUITE) || mc.world == null || mc.player == null || step == 0) return;
		long now = System.nanoTime() / 1000L;
		for (Object o : mc.world.entities) {
			Entity e = (Entity) o;
			boolean arrow = e instanceof ArrowEntity;
			if (!arrow && !enderman(e)) continue;
			PredictBench.log(String.format(Locale.ROOT, "%s %d %d %.4f %.4f %.4f", arrow ? "AF" : "EF", e.id, now,
				e.lastTickX + (e.x - e.lastTickX) * d, e.lastTickY + (e.y - e.lastTickY) * d, e.lastTickZ + (e.z - e.lastTickZ) * d));
		}
	}
}
