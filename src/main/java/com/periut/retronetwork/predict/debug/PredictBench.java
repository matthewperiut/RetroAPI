package com.periut.retronetwork.predict.debug;

import com.periut.retronetwork.predict.RetroPredict;
import com.periut.retronetwork.predict.client.PredictClient;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.ConnectScreen;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.ByteBuffer;

/**
 * Scripted prediction test, inert unless {@code -Dretronetwork.predict.bench=<dir>} is given (frames are
 * written there). Joins {@code -Dretronetwork.predict.bench.server=host:port}, then: summons a pig, drops
 * three items, digs two blocks, hits the pig three times, deops itself (spawn protection then refuses digs)
 * and digs two more. Each event is logged as {@code [PBENCH]} with its client tick, and the frames after it
 * are saved as {@code <event>_<frame>_<ms>ms.png} so the visible result can be compared run to run.
 */
public final class PredictBench {

	private PredictBench() {}

	public static final String DIR = System.getProperty("retronetwork.predict.bench");
	public static final boolean ACTIVE = DIR != null;

	private static int stage, wait, step;
	private static int digX, digY, digZ, digTicks, digIndex;
	private static String digLabel;

	private static String captureLabel;
	private static int captureLeft, captureIndex;
	private static long captureStart;

	/** Set by {@link PredictBenchMods} while it holds a dig of its own. */
	static boolean externalDig;

	/** Which script: the vanilla actions (default) or {@code mods} ({@code -Dretronetwork.predict.bench.suite}). */
	static final String SUITE = System.getProperty("retronetwork.predict.bench.suite", "vanilla");

	/** The mods suite's own script has finished; the mod ghosts ({@link PredictBenchGhosts}) run after it. */
	private static boolean modsDone;

	/** Client tick and time of the last scripted action, for {@link #event} offsets. */
	static int actionTick;
	static long actionNanos;

	public static boolean digging() {
		return digTicks > 0 || externalDig;
	}

	static void markAction() {
		actionTick = PredictClient.tickNow();
		actionNanos = System.nanoTime();
	}

	/** Logs something visible happening, with its offset from the last scripted action. */
	public static void event(String message) {
		log(String.format("+%dt (+%dms) %s", PredictClient.tickNow() - actionTick, (System.nanoTime() - actionNanos) / 1_000_000L, message));
	}

	public static void log(String message) {
		RetroPredict.LOGGER.info("[PBENCH] t" + PredictClient.tickNow() + " " + message);
	}

	public static void tick(Minecraft mc) {
		switch (stage) {
			case 0 -> {
				if (++wait > 40 && PredictBenchFeel.SP) {
					mc.interactionManager = new net.minecraft.client.SingleplayerInteractionManager(mc);
					mc.startGame("pbenchfeel", "pbenchfeel", 4242L);
					stage = 1;
					wait = 0;
				} else if (wait > 40) {
					String[] a = System.getProperty("retronetwork.predict.bench.server", "localhost:25565").split(":");
					mc.setScreen(new ConnectScreen(mc, a[0], Integer.parseInt(a[1])));
					stage = 1;
					wait = 0;
				}
			}
			case 1 -> {
				if (mc.world != null && (mc.world.isRemote || PredictBenchFeel.SP) && mc.player != null) {
					if (++wait > 140) {
						log("joined, protocol=" + PredictClient.serverPredicts());
						stage = 2;
						wait = 0;
					}
				} else if (++wait > 20 * 180) {
					log("never got into the world");
					stage = 4;
				}
			}
			case 2 -> {
				if (mc.world == null || mc.player == null) { stage = 4; return; }
				if ("feel".equals(SUITE)) {
					if (PredictBenchFeel.tick(mc)) stage = 3;
					return;
				}
				if ("combat".equals(SUITE)) {
					if (PredictBenchCombat.tick(mc)) stage = 3;
					return;
				}
				if ("mods".equals(SUITE)) {
					if (modsDone || (modsDone = PredictBenchMods.tick(mc))) {
						if (PredictBenchGhosts.tick(mc)) stage = 3;
					}
					return;
				}
				if ("items".equals(SUITE)) {
					if (PredictBenchItems.tick(mc)) stage = 3;
					return;
				}
				if ("arrows".equals(SUITE)) {
					if (PredictBenchArrows.tick(mc)) stage = 3;
					return;
				}
				if ("ghosts".equals(SUITE)) {
					if (PredictBenchGhosts.tick(mc)) stage = 3;
					return;
				}
				mc.player.yaw = 0.0F;
				mc.player.pitch = 35.0F;
				if (digTicks > 0) { continueDig(mc); return; }
				if (++wait < (step >= 8 && step <= 10 ? 15 : 40)) return;
				wait = 0;
				switch (step++) {
					case 0 -> { log("start"); if (PredictClient.serverPredicts()) findLand(mc); else collectGiven(mc); }
					case 1, 2, 3 -> drop(mc, "drop" + step);
					case 4 -> startDig(mc, "digok1");
					case 5 -> startDig(mc, "digok2");
					case 6 -> {
						String cmd = "/summon Pig " + MathHelper.floor(mc.player.x) + ".5 " + MathHelper.floor(mc.player.boundingBox.minY + 0.5)
							+ " " + (MathHelper.floor(mc.player.z) + 3) + ".5";
						log("summon: " + cmd);
						mc.player.sendChatMessage(cmd);
					}
					case 7 -> capture("summoned");
					case 8, 9, 10 -> hit(mc, "hit" + (step - 8));
					case 11 -> { mc.player.sendChatMessage("/deop " + mc.player.name); log("deop"); }
					case 12 -> startDig(mc, "digrej1");
					case 13 -> startDig(mc, "digrej2");
					default -> stage = 3;
				}
			}
			case 3 -> {
				if (++wait > 80) {
					log("done");
					if (mc.world != null && mc.world.isRemote) mc.world.disconnect();
					mc.setWorld(null);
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

	/** Vanilla /give drops the stack at the player; step onto the nearest item so it is picked up. */
	private static void collectGiven(Minecraft mc) {
		Entity best = null;
		double bestD = 8.0;
		for (Object o : mc.world.entities) {
			if (o instanceof net.minecraft.entity.ItemEntity e && mc.player.getDistance(e) < bestD) {
				best = e;
				bestD = mc.player.getDistance(e);
			}
		}
		if (best != null) {
			mc.player.setPosition(best.x, mc.player.y, best.z);
			log("stepped onto given item " + best.id);
		}
	}

	/** Moves to a dry, flat 5x6 patch near spawn (still inside spawn protection, for the refused digs). */
	static void findLand(Minecraft mc) {
		int px = MathHelper.floor(mc.player.x), pz = MathHelper.floor(mc.player.z);
		for (int r = 0; r <= 10; r++) {
			for (int dx = -r; dx <= r; dx++) {
				for (int dz = -r; dz <= r; dz++) {
					if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
					int x = px + dx, z = pz + dz;
					int top = top(mc, x, z);
					if (top < 0) continue;
					boolean flat = true;
					for (int ox = -2; ox <= 2 && flat; ox++) {
						for (int oz = 0; oz <= 5 && flat; oz++) {
							flat = top(mc, x + ox, z + oz) == top;
						}
					}
					if (flat) {
						String cmd = "/teleport " + x + ".5 " + (top + 1) + " " + z + ".5";
						log("land: " + cmd);
						mc.player.sendChatMessage(cmd);
						return;
					}
				}
			}
		}
		log("no flat land found, staying");
	}

	/** Height of the solid ground block in this column, or -1 if it is not dirt, grass, sand or stone. */
	private static int top(Minecraft mc, int x, int z) {
		for (int y = 120; y > 1; y--) {
			int id = mc.world.getBlockId(x, y, z);
			if (id == 0) continue;
			return id == 1 || id == 2 || id == 3 || id == 12 ? y : -1;
		}
		return -1;
	}

	static void capture(String label) {
		captureLabel = label;
		captureLeft = 24;
		captureIndex = 0;
		captureStart = System.nanoTime();
	}

	private static void drop(Minecraft mc, String label) {
		for (int slot = 0; slot < 9; slot++) {
			if (mc.player.inventory.main[slot] != null) {
				mc.player.inventory.selectedSlot = slot;
				int before = mc.player.inventory.main[slot].count;
				capture(label);
				mc.player.dropSelectedItem();
				int after = mc.player.inventory.main[slot] == null ? 0 : mc.player.inventory.main[slot].count;
				log(label + " slot=" + slot + " count " + before + "->" + after + " (same tick)");
				return;
			}
		}
		log(label + " skipped: empty hotbar");
	}

	private static void startDig(Minecraft mc, String label) {
		int px = MathHelper.floor(mc.player.x), pz = MathHelper.floor(mc.player.z);
		int y = MathHelper.floor(mc.player.boundingBox.minY) - 1;
		int x = px - 1 + digIndex++, z = pz + 2;
		int id = mc.world.getBlockId(x, y, z);
		if (id == 0) {
			log(label + " skipped: air at " + x + "," + y + "," + z);
			return;
		}
		digX = x; digY = y; digZ = z;
		digTicks = 1;
		digLabel = label;
		log(label + " start @" + x + "," + y + "," + z + " id=" + id);
		mc.interactionManager.attackBlock(x, y, z, 1);
		checkDigDone(mc);
	}

	private static void continueDig(Minecraft mc) {
		if (++digTicks > 200) {
			log(digLabel + " gave up");
			digTicks = 0;
			return;
		}
		mc.interactionManager.processBlockBreakingAction(digX, digY, digZ, 1);
		checkDigDone(mc);
	}

	private static void checkDigDone(Minecraft mc) {
		if (mc.world.getBlockId(digX, digY, digZ) == 0) {
			log(digLabel + " broken locally after " + digTicks + "t");
			capture(digLabel);
			digTicks = 0;
		}
	}

	private static void hit(Minecraft mc, String label) {
		Entity best = null;
		double bestD = 6.0;
		for (Object o : mc.world.entities) {
			if (o instanceof LivingEntity e && !(o instanceof PlayerEntity) && mc.player.getDistance(e) < bestD) {
				best = e;
				bestD = mc.player.getDistance(e);
			}
		}
		if (best == null) {
			StringBuilder sb = new StringBuilder();
			for (Object o : mc.world.entities) {
				if (o instanceof Entity e && e != mc.player) {
					sb.append(' ').append(e.getClass().getSimpleName()).append('@').append(String.format("%.1f", mc.player.getDistance(e)));
				}
			}
			log(label + " skipped: no mob in reach;" + sb);
			return;
		}
		LivingEntity target = (LivingEntity) best;
		capture(label);
		mc.interactionManager.attackEntity(mc.player, target);
		log(label + " on " + target.id + " hurtTime=" + target.hurtTime + " (same tick)");
	}

	/** After a frame is drawn. */
	public static void afterFrame(Minecraft mc) {
		if (captureLeft <= 0) return;
		captureLeft--;
		int w = mc.displayWidth, h = mc.displayHeight;
		ByteBuffer buf = BufferUtils.createByteBuffer(w * h * 3);
		GL11.glPixelStorei(GL11.GL_PACK_ALIGNMENT, 1);
		GL11.glReadPixels(0, 0, w, h, GL11.GL_RGB, GL11.GL_UNSIGNED_BYTE, buf);
		BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
		for (int y = 0; y < h; y++) {
			for (int x = 0; x < w; x++) {
				int i = (x + (h - 1 - y) * w) * 3;
				img.setRGB(x, y, (buf.get(i) & 255) << 16 | (buf.get(i + 1) & 255) << 8 | (buf.get(i + 2) & 255));
			}
		}
		long ms = (System.nanoTime() - captureStart) / 1_000_000L;
		try {
			File dir = new File(DIR);
			dir.mkdirs();
			ImageIO.write(img, "png", new File(dir, String.format("%s_%02d_%04dms.png", captureLabel, captureIndex++, ms)));
		} catch (Exception e) {
			RetroPredict.LOGGER.warn("[PBENCH] frame write failed", e);
			captureLeft = 0;
		}
	}
}
