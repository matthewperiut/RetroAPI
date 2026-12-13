package com.periut.retronetwork.predict.debug;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.passive.PigEntity;
import net.minecraft.util.math.MathHelper;

import java.util.Locale;

/**
 * Mob "feel" trace ({@code -Dretronetwork.predict.bench.suite=feel}), singleplayer
 * ({@code -Dretronetwork.predict.bench.sp=true}) or multiplayer. Puts four pigs next to the player, then logs
 * every frame, for each pig within 16 blocks, what the renderer draws: position, body and head yaw, limb swing
 * amplitude and phase ({@code [PBENCH] FP ...}). After 500 ticks it hits the nearest pig three times and logs its
 * drawn position for 1.3 s after each hit ({@code FK ...}) for the knockback arc. Inert otherwise.
 */
public final class PredictBenchFeel {

	private PredictBenchFeel() {}

	static final boolean SP = Boolean.getBoolean("retronetwork.predict.bench.sp");
	/** {@code -Dretronetwork.predict.bench.pigs=<n>}: pigs to place (default 4); traces are logged only for 4. */
	private static final int PIGS = Integer.getInteger("retronetwork.predict.bench.pigs", 4);
	private static int step, wait, hits, hitTick;
	private static double spawnX, spawnZ;
	private static final boolean KB_ONLY = Boolean.getBoolean("retronetwork.predict.bench.kbonly");
	/** {@code -Dretronetwork.predict.bench.hurt}: singleplayer hurt tilt from four sides (with kbonly). */
	private static final boolean HURT = Boolean.getBoolean("retronetwork.predict.bench.hurt");
	private static final int HITS = Integer.getInteger("retronetwork.predict.bench.hits", 3);

	/** {@code -Dretronetwork.predict.bench.sounds}: hit a chicken, pig, cow, zombie and skeleton until dead
	 *  (with kbonly), logging each click ({@code SC kind}); the sound mixin logs what plays ({@code SND id}). */
	private static final boolean SOUNDS = Boolean.getBoolean("retronetwork.predict.bench.sounds");
	private static final String[] KINDS = {"Chicken", "Pig", "Cow", "Zombie", "Skeleton"};
	private static int kind, clicks, phaseWait;
	private static LivingEntity mob;

	private static boolean sounds(Minecraft mc) {
		mc.player.health = 20;
		if (wait == 1) {
			if (SP) {
				mc.world.setTime(14000L);
			} else {
				mc.player.sendChatMessage("/time set 14000");
			}
			return false;
		}
		if (wait < 40) return false;
		if (kind >= KINDS.length * 2) return true;
		String k = KINDS[kind % KINDS.length];
		phaseWait++;
		if (mob == null) {
			if (phaseWait == 1) {
				double x = mc.player.x, z = mc.player.z + 2.0;
				if (SP) {
					LivingEntity e = switch (k) {
						case "Chicken" -> new net.minecraft.entity.passive.ChickenEntity(mc.world);
						case "Pig" -> new PigEntity(mc.world);
						case "Cow" -> new net.minecraft.entity.passive.CowEntity(mc.world);
						case "Zombie" -> new net.minecraft.entity.mob.ZombieEntity(mc.world);
						default -> new net.minecraft.entity.mob.SkeletonEntity(mc.world);
					};
					e.setPositionAndAngles(x, mc.player.boundingBox.minY, z, 0.0F, 0.0F);
					mc.world.spawnEntity(e);
				} else {
					mc.player.sendChatMessage(String.format(Locale.ROOT, "/summon %s %.1f %d %.1f", k, x, MathHelper.floor(mc.player.boundingBox.minY), z));
				}
			} else if (phaseWait == 20) {
				for (Object o : mc.world.entities) {
					if (o instanceof LivingEntity l && l != mc.player && net.minecraft.entity.EntityRegistry.getId(l) != null
							&& net.minecraft.entity.EntityRegistry.getId(l).equals(k) && mc.player.getDistance(l) < 4.0 && !l.dead) {
						mob = l;
					}
				}
				if (mob == null) { PredictBench.log("SC skip " + k); kind++; phaseWait = 0; }
				clicks = 0;
			}
			return false;
		}
		if (phaseWait % 12 == 6 && mc.player.getDistance(mob) > 2.5 && !mob.dead) {
			// knocked away: step up to it (the client owns its position; a short hop on flat ground passes)
			double dx = mc.player.x - mob.x, dz = mc.player.z - mob.z, d = Math.max(1.0E-3, Math.hypot(dx, dz));
			mc.player.setPosition(mob.x + dx / d * 2.0, mob.boundingBox.minY + mc.player.standingEyeHeight + 0.01, mob.z + dz / d * 2.0);
		}
		if (mob.dead || mob.health <= 0 || clicks >= 25 || mc.player.getDistance(mob) > 8.0) {
			if (phaseWait % 12 == 0) {
				PredictBench.log("SC done " + k + " dead=" + (mob.dead || mob.health <= 0));
				mob = null;
				kind++;
				phaseWait = 0;
			}
			return false;
		}
		if (phaseWait % 12 == 0) {
			clicks++;
			PredictBench.log("SC " + k + " click " + clicks);
			mc.player.swingHand();
			mc.interactionManager.attackEntity(mc.player, mob);
		}
		return false;
	}

	/** Top of the highest collision box in the column under the entity's centre, at or below its feet + 1. */
	private static double ground(Minecraft mc, LivingEntity e) {
		int x = MathHelper.floor(e.x), z = MathHelper.floor(e.z);
		for (int y = MathHelper.floor(e.boundingBox.minY) + 1; y > 0; y--) {
			int id = mc.world.getBlockId(x, y, z);
			if (id == 0 || net.minecraft.block.Block.BLOCKS[id] == null) continue;
			net.minecraft.util.math.Box b = net.minecraft.block.Block.BLOCKS[id].getCollisionShape(mc.world, x, y, z);
			if (b != null && b.maxY <= e.boundingBox.minY + 1.0) return b.maxY;
		}
		return 0;
	}
	private static LivingEntity hitTarget;
	private static long hitNanos;

	static boolean tick(Minecraft mc) {
		// singleplayer pauses behind any screen (the pause menu opens when the Xvfb window has no focus)
		if (SP && mc.currentScreen != null) mc.setScreen(null);
		wait++;
		switch (step) {
			case 0 -> {
				if (wait < 40) return false;
				int px = MathHelper.floor(mc.player.x), pz = MathHelper.floor(mc.player.z);
				int y = MathHelper.floor(mc.player.boundingBox.minY + 0.5);
				for (int i = 0; i < PIGS; i++) {
					// the first four beside the player; extras (cost runs) on a grid within about 12 blocks
					double x = i < 4 ? px + (i % 2 == 0 ? -2 : 2) + 0.5 : px - 12 + (i * 7) % 25 + 0.5;
					double z = i < 4 ? pz + 3 + i + 0.5 : pz - 12 + (i * 3) % 25 + 0.5;
					int top = 127;
					while (top > 1 && mc.world.getBlockId(MathHelper.floor(x), top, MathHelper.floor(z)) == 0) top--;
					y = top + 1;
					if (SP) {
						PigEntity pig = new PigEntity(mc.world);
						pig.setPositionAndAngles(x, y, z, 0.0F, 0.0F);
						mc.world.spawnEntity(pig);
					} else {
						mc.player.sendChatMessage(String.format(Locale.ROOT, "/summon Pig %.1f %d %.1f", x, y, z));
					}
				}
				PredictBench.log(String.format(Locale.ROOT, "feel: pigs placed, sp=%b player %.1f %.1f %.1f", SP, mc.player.x, mc.player.y, mc.player.z));
				step++;
				wait = 0;
			}
			case 1 -> {
				mc.player.pitch = 30.0F;
				if (PIGS <= 4) {
					// what the renderer interpolates between: fps-independent
					for (Object o : mc.world.entities) {
						if (!(o instanceof PigEntity p) || mc.player.getDistance(p) > 16) continue;
						PredictBench.log(String.format(Locale.ROOT, "FT %d %.4f %.4f %.4f %.2f %.2f %.4f %d",
							p.id, p.x, p.y, p.z, p.bodyYaw, p.yaw, p.walkAnimationSpeed,
							SP ? 0 : ((com.periut.retronetwork.predict.client.AdaptiveLerp.Tracked) p).retronetwork$lerpLast()[0]));
					}
				}
				if (wait == 5 || wait == 100) {
					for (Object o : mc.world.entities) {
						if (o instanceof PigEntity p) PredictBench.log(String.format(Locale.ROOT, "feel: pig e%d at %.2f %.2f %.2f dist %.1f", p.id, p.x, p.y, p.z, mc.player.getDistance(p)));
					}
				}
				if (wait >= 500 || KB_ONLY) { step++; wait = 0; }
			}
			case 2 -> {
				if (SOUNDS) return sounds(mc);
				if (HURT) {
					// singleplayer hurt tilt: a pig in front, left, behind, right of the player hits it
					mc.player.yaw = 180.0F;
					mc.player.health = 20;
					int c = wait % 40;
					if (hits >= HITS && c == 0) { step++; wait = 0; return false; }
					if (c == 0) {
						// front is yaw + 90 degrees in atan2(z, x); then a quarter turn per hit
						double a = Math.toRadians(mc.player.yaw + 90.0 + (hits % 4) * 90.0);
						PigEntity pig = new PigEntity(mc.world);
						pig.setPositionAndAngles(mc.player.x + 2.0 * Math.cos(a), mc.player.boundingBox.minY, mc.player.z + 2.0 * Math.sin(a), 0.0F, 0.0F);
						mc.world.spawnEntity(pig);
						hitTarget = pig;
					} else if (c == 5 && hitTarget != null) {
						hits++;
						PredictBench.log(String.format(Locale.ROOT, "TILT_START hurt=10 yaw=%.1f expectedDir=%.2f", mc.player.yaw,
							PredictBenchCombat.expectedDir(mc.player, hitTarget)));
						mc.player.damage(hitTarget, 1);
						hitTarget.markDead();
					}
					return false;
				}
				// knockback arcs: a fresh pig 2 blocks in front (+z), hit 30 ticks later, traced per tick
				int c = wait % 50;
				if (hits >= HITS && c == 0) { step++; wait = 0; return false; }
				if (c == 0) {
					double x = MathHelper.floor(mc.player.x) + 0.5 + (hits % 3 - 1) * 2, z = MathHelper.floor(mc.player.z) + 2.5;
					int top = 127;
					while (top > 1 && mc.world.getBlockId(MathHelper.floor(x), top, MathHelper.floor(z)) == 0) top--;
					spawnX = x;
					spawnZ = z;
					if (SP) {
						PigEntity pig = new PigEntity(mc.world);
						pig.setPositionAndAngles(x, top + 1, z, 0.0F, 0.0F);
						mc.world.spawnEntity(pig);
					} else {
						mc.player.sendChatMessage(String.format(Locale.ROOT, "/summon Pig %.1f %d %.1f", x, top + 1, z));
					}
				} else if (c == 30) {
					LivingEntity best = null;
					double bestD = 2.0;
					for (Object o : mc.world.entities) {
						if (!(o instanceof PigEntity p)) continue;
						double dd = Math.hypot(p.x - spawnX, p.z - spawnZ);
						if (dd < bestD && mc.player.getDistance(p) < 4.5) {
							best = p;
							bestD = dd;
						}
					}
					hits++;
					if (best == null) { PredictBench.log("feel: no pig in reach"); return false; }
					hitTarget = best;
					hitNanos = System.nanoTime();
					hitTick = 0;
					mc.player.swingHand();
					mc.interactionManager.attackEntity(mc.player, best);
					PredictBench.log(String.format(Locale.ROOT, "FH %d e%d px=%.3f pz=%.3f tx=%.3f ty=%.3f tz=%.3f ground=%.3f", hits, best.id,
						mc.player.x, mc.player.z, best.x, best.y, best.z, ground(mc, best)));
				} else if (hitTarget != null && c > 30 && c < 50) {
					LivingEntity p = hitTarget;
					PredictBench.log(String.format(Locale.ROOT, "FKT %d %d %.4f %.4f %.4f %.4f %.4f %d", hits, ++hitTick,
						p.x, p.y, p.z, p.trackedPosY / 32.0, ground(mc, p), p.hurtTime));
				}
			}
			default -> { return wait > 40; }
		}
		return false;
	}

	public static void afterFrame(Minecraft mc, float d) {
		if (mc.world == null || mc.player == null || step == 0) return;
		if (HURT) {
			PredictBenchCombat.tiltFrame(mc, d);
			return;
		}
		long now = System.nanoTime();
		if (step == 1 && PIGS <= 4) {
			for (Object o : mc.world.entities) {
				if (!(o instanceof PigEntity p) || mc.player.getDistance(p) > 16) continue;
				PredictBench.log(String.format(Locale.ROOT, "FP %d %d %.4f %.4f %.4f %.2f %.2f %.4f %.4f %d",
					p.id, now / 1000L,
					p.lastTickX + (p.x - p.lastTickX) * d, p.lastTickY + (p.y - p.lastTickY) * d, p.lastTickZ + (p.z - p.lastTickZ) * d,
					p.lastBodyYaw + (p.bodyYaw - p.lastBodyYaw) * d, p.prevYaw + (p.yaw - p.prevYaw) * d,
					p.lastWalkAnimationSpeed + (p.walkAnimationSpeed - p.lastWalkAnimationSpeed) * d,
					p.walkAnimationProgress - p.walkAnimationSpeed * (1.0F - d), p.hurtTime));
			}
		} else if (step == 2 && hitTarget != null && now - hitNanos < 1_300_000_000L) {
			LivingEntity p = hitTarget;
			PredictBench.log(String.format(Locale.ROOT, "FK %d %d %.4f %.4f %.4f %d", hits, (now - hitNanos) / 1000L,
				p.lastTickX + (p.x - p.lastTickX) * d, p.lastTickY + (p.y - p.lastTickY) * d, p.lastTickZ + (p.z - p.lastTickZ) * d, p.hurtTime));
		}
	}
}
