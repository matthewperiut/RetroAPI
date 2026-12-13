package com.periut.retronetwork.predict.client;

import com.periut.retronetwork.predict.PredictChannels;
import com.periut.retronetwork.predict.PredictConfig;
import com.periut.retronetwork.predict.RetroPredict;

import net.minecraft.client.network.MultiplayerClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.ClientWorld;
import net.ornithemc.osl.networking.api.client.ClientPlayNetworking;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * Dropped items: thrown at once as a client-only "ghost", then handed over to the server's entity.
 *
 * <p>On a RetroNetwork server the DROP message replaces PlayerAction 4, carries the throw velocity the
 * ghost used, and is acked with the server entity's id before that entity's spawn packet arrives. Against
 * any other server the vanilla packet is sent and the first matching item spawn near the ghost is taken.
 * Either way the server entity inherits the ghost's position, motion, age and spin, so nothing jumps.
 */
public final class DropPredictions {

	private DropPredictions() {}

	/** A ghost nobody claimed after this many ticks is removed (the server's slot update restores the hotbar). */
	private static final int TIMEOUT = 60;
	private static final double MATCH_DISTANCE_SQ = 2.5 * 2.5;

	private static final class Ghost {
		int seq;
		boolean protocol;
		int entityId = Integer.MIN_VALUE;
		ItemEntity entity;
		int itemId, damage, count, slot;
		MultiplayerClientPlayerEntity player;
		double originX, originY, originZ;
		int born;
	}

	private static final List<Ghost> GHOSTS = new ArrayList<>();
	private static final Random RANDOM = new Random();

	static void clear() {
		GHOSTS.clear();
	}

	/** Head of MultiplayerClientPlayerEntity.dropSelectedItem. True when this took the drop over. */
	public static boolean predictDrop(MultiplayerClientPlayerEntity player) {
		if (!PredictConfig.on(PredictConfig.PREDICT.drops) || !(player.world instanceof ClientWorld world)) return false;
		if (player.inventory.getSelectedItem() == null) return false;
		final boolean protocol = PredictClient.serverPredicts();
		if (!protocol && !Boolean.TRUE.equals(PredictConfig.PREDICT.dropsOnVanillaServers)) return false;

		// The server drops from ITS idea of the selected slot; make sure it has ours first (vanilla's
		// interact paths do the same, its drop path forgets to).
		if (net.fabricmc.loader.api.FabricLoader.getInstance().getGameInstance() instanceof net.minecraft.client.Minecraft mc
			&& mc.interactionManager instanceof net.minecraft.client.MultiplayerInteractionManager) {
			((com.periut.retronetwork.predict.mixin.client.MultiplayerInteractionManagerInvoker) mc.interactionManager)
				.retronetwork$updateSelectedSlot();
		}
		ItemStack one = player.inventory.removeStack(player.inventory.selectedSlot, 1);
		if (one == null) return false;

		// Vanilla PlayerEntity.dropItem(stack, false), at the height the SERVER uses: its player's y is the
		// feet and its eye height 1.62, where the client's y already includes the eye and getEyeHeight is 0.12.
		final double x = player.x;
		final double y = player.boundingBox.minY + 1.62 - 0.3;
		final double z = player.z;
		final float yawR = player.yaw / 180.0F * (float) Math.PI;
		final float pitchR = player.pitch / 180.0F * (float) Math.PI;
		float f = 0.3F;
		double vx = -MathHelper.sin(yawR) * MathHelper.cos(pitchR) * f;
		double vz = MathHelper.cos(yawR) * MathHelper.cos(pitchR) * f;
		double vy = -MathHelper.sin(pitchR) * f + 0.1F;
		f = 0.02F;
		float angle = RANDOM.nextFloat() * (float) Math.PI * 2.0F;
		f *= RANDOM.nextFloat();
		vx += Math.cos(angle) * f;
		vy += (RANDOM.nextFloat() - RANDOM.nextFloat()) * 0.1F;
		vz += Math.sin(angle) * f;

		ItemEntity ghost = new ItemEntity(world, x, y, z, one);
		ghost.pickupDelay = 40;
		ghost.velocityX = vx;
		ghost.velocityY = vy;
		ghost.velocityZ = vz;
		world.spawnEntity(ghost);

		Ghost g = new Ghost();
		g.protocol = protocol;
		g.entity = ghost;
		g.itemId = one.itemId;
		g.damage = one.getDamage();
		g.count = one.count;
		g.slot = player.inventory.selectedSlot;
		g.player = player;
		g.originX = x;
		g.originY = y;
		g.originZ = z;
		g.born = PredictClient.tick;
		GHOSTS.add(g);

		if (protocol) {
			final int seq = g.seq = PredictClient.nextSeq();
			final float fx = (float) vx, fy = (float) vy, fz = (float) vz;
			ClientPlayNetworking.send(PredictChannels.PREDICT, buffer -> {
				buffer.writeVarInt(PredictChannels.DROP);
				buffer.writeVarInt(seq);
				buffer.writeFloat(fx);
				buffer.writeFloat(fy);
				buffer.writeFloat(fz);
			});
		} else {
			player.networkHandler.sendPacket(new PlayerActionC2SPacket(4, 0, 0, 0, 0));
		}
		RetroPredict.log("drop seq=" + g.seq + " ghost=" + ghost.id + " item=" + g.itemId + (protocol ? "" : " (heuristic)"));
		return true;
	}

	static void onAck(ClientWorld world, int seq, int entityId) {
		for (Iterator<Ghost> it = GHOSTS.iterator(); it.hasNext(); ) {
			Ghost g = it.next();
			if (!g.protocol || g.seq != seq) continue;
			if (entityId < 0) {
				it.remove();
				world.remove(g.entity);
				restore(g);
				RetroPredict.log("drop rejected seq=" + seq + " (item put back)");
				return;
			}
			g.entityId = entityId;
			Entity existing = world.getEntity(entityId);
			if (existing instanceof ItemEntity item) {
				it.remove();
				handOff(world, g, item);
			}
			return;
		}
	}

	/** The server refused the drop and its inventory never changed, so no slot update will come: undo ours. */
	private static void restore(Ghost g) {
		ItemStack back = g.entity.stack;
		if (back == null || g.player == null) return;
		ItemStack[] main = g.player.inventory.main;
		ItemStack there = main[g.slot];
		if (there == null) {
			main[g.slot] = back;
		} else if (there.itemId == back.itemId && there.getDamage() == back.getDamage() && there.count < there.getMaxCount()) {
			there.count += back.count;
		} else {
			g.player.inventory.addStack(back);
		}
	}

	/** Tail of ClientNetworkHandler.onItemEntitySpawn. */
	public static void onItemSpawn(ClientWorld world, ItemEntity item, int entityId, double packetX, double packetY, double packetZ) {
		if (com.periut.retronetwork.predict.debug.PredictBench.ACTIVE) {
			RetroPredict.LOGGER.info("[PBENCH] t" + PredictClient.tick + " item spawn packet e" + entityId);
		}
		if (GHOSTS.isEmpty()) return;
		Ghost match = null;
		for (Ghost g : GHOSTS) {
			if (g.protocol) {
				if (g.entityId == entityId) {
					match = g;
					break;
				}
			} else if (item.stack != null && item.stack.itemId == g.itemId && item.stack.getDamage() == g.damage
				&& item.stack.count == g.count) {
				double dx = packetX - g.originX, dy = packetY - g.originY, dz = packetZ - g.originZ;
				if (dx * dx + dy * dy + dz * dz <= MATCH_DISTANCE_SQ) {
					match = g;
					break;
				}
			}
		}
		if (match != null) {
			GHOSTS.remove(match);
			handOff(world, match, item);
		}
	}

	private static void handOff(ClientWorld world, Ghost g, ItemEntity item) {
		ItemEntity ghost = g.entity;
		double errX = item.x - ghost.x, errY = item.y - ghost.y, errZ = item.z - ghost.z;
		item.setPosition(ghost.x, ghost.y, ghost.z);
		item.prevX = ghost.prevX;
		item.prevY = ghost.prevY;
		item.prevZ = ghost.prevZ;
		item.lastTickX = ghost.lastTickX;
		item.lastTickY = ghost.lastTickY;
		item.lastTickZ = ghost.lastTickZ;
		item.velocityX = ghost.velocityX;
		item.velocityY = ghost.velocityY;
		item.velocityZ = ghost.velocityZ;
		item.onGround = ghost.onGround;
		item.yaw = ghost.yaw;
		item.itemAge = ghost.itemAge;
		item.initialRotationAngle = ghost.initialRotationAngle;
		world.remove(ghost);
		EntitySmoothing.setLead(item, Math.max(0, PredictClient.tick - g.born) + 1);
		RetroPredict.log("handoff seq=" + g.seq + " ghost=" + ghost.id + " -> entity " + item.id
			+ String.format(" spawn offset %.3f after %dt", Math.sqrt(errX * errX + errY * errY + errZ * errZ), PredictClient.tick - g.born)
			+ (g.protocol ? "" : " (heuristic)"));
	}

	static void tick(ClientWorld world) {
		if (GHOSTS.isEmpty()) return;
		for (Iterator<Ghost> it = GHOSTS.iterator(); it.hasNext(); ) {
			Ghost g = it.next();
			if (PredictClient.tick - g.born > TIMEOUT) {
				it.remove();
				world.remove(g.entity);
				RetroPredict.log("drop timeout seq=" + g.seq + " ghost=" + g.entity.id);
			}
		}
	}
}
