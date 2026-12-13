package com.periut.retronetwork.predict.server;

import com.periut.retroapi.entrypoint.RetroServerModInitializer;
import com.periut.retronetwork.predict.PredictChannels;
import com.periut.retronetwork.predict.RetroPredict;
import com.periut.retronetwork.predict.mixin.server.ServerPlayerInteractionManagerAccessor;

import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.ornithemc.osl.networking.api.server.ServerPlayNetworking;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Server half of prediction. It never trusts the client: a BREAK only asks "did my break happen?", a DROP
 * runs the server's own {@code dropSelectedItem} (the client's velocity is adopted only when it is within
 * vanilla's random spread of what the server computes), and a USE is just a barrier.
 *
 * <p>Every answer is queued and sent at the end of {@code PlayerManager.updateAllChunks}, once the ChunkMap
 * has flushed, so all block changes the action caused reach the client before its ack. That ordering is
 * what lets the client treat "no server write for this position before the ack" as a rejection.
 */
public final class PredictServer implements RetroServerModInitializer {

	/** A break the server has not settled yet is answered after at most this many ticks. */
	private static final int BREAK_TIMEOUT = 40;
	/** How long a successful tryBreakBlock is remembered, in ticks. */
	private static final int BROKEN_MEMORY = 60;

	private static final Map<ServerPlayerEntity, PlayerState> STATES = new IdentityHashMap<>();
	private static int tick;

	private static final class Pending {
		int type, seq, x, y, z, brokenId, entityId, age;
		boolean ready;
	}

	private static final class PlayerState {
		final List<Pending> pending = new ArrayList<>();
		/** Packed position -> tick of a successful break by this player. */
		final Map<Long, Integer> broken = new java.util.HashMap<>();
	}

	@Override
	public void initRetroServer() {
		// Every-tick updates for near mobs, through the tracking module's near-tier seam (per-player bases keep the
		// relative moves exact; mid and far watchers keep their tiers).
		java.util.function.ToIntBiFunction<net.minecraft.entity.Entity, Integer> base =
			com.periut.retronetwork.tracking.server.PerPlayerTracking.nearInterval;
		com.periut.retronetwork.tracking.server.PerPlayerTracking.nearInterval = (e, vanilla) ->
			e instanceof net.minecraft.entity.LivingEntity && Boolean.TRUE.equals(com.periut.retronetwork.NetConfig.SERVER.nearMobsEveryTick)
				? 1 : base.applyAsInt(e, vanilla);
		// with every-tick updates a turn rides on the move packet anyway (2 more bytes), so report every 1/256 turn like modern
		// (only applies while the near tier is faster than vanilla)
		com.periut.retronetwork.tracking.server.PerPlayerTracking.nearTurn = 1;
		ServerPlayNetworking.registerListener(PredictChannels.PREDICT, (context, buffer) -> {
			final int type = buffer.readVarInt();
			final int seq = buffer.readVarInt();
			final Pending p = new Pending();
			p.type = type;
			p.seq = seq;
			float vx = 0, vy = 0, vz = 0;
			if (type == PredictChannels.BREAK) {
				p.x = buffer.readInt();
				p.y = buffer.readInt();
				p.z = buffer.readInt();
				p.brokenId = buffer.readVarInt();
			} else if (type == PredictChannels.DROP) {
				vx = buffer.readFloat();
				vy = buffer.readFloat();
				vz = buffer.readFloat();
			} else if (type == PredictChannels.INFO) {
				context.ensureOnMainThread();
				final ServerPlayerEntity player = context.player();
				final boolean pvp = player.server != null && player.server.pvpEnabled;
				if (ServerPlayNetworking.isPlayReady(player, PredictChannels.PREDICT_ACK)) {
					ServerPlayNetworking.send(player, PredictChannels.PREDICT_ACK, out -> {
						out.writeVarInt(PredictChannels.INFO);
						out.writeVarInt(seq);
						out.writeBoolean(pvp);
					});
				}
				return;
			} else if (type != PredictChannels.USE) {
				return;
			}
			context.ensureOnMainThread();
			final ServerPlayerEntity player = context.player();
			if (type == PredictChannels.DROP) {
				p.entityId = drop(player, vx, vy, vz);
				p.ready = true;
			} else if (type == PredictChannels.USE) {
				p.ready = true;
			}
			state(player).pending.add(p);
		});
	}

	private static PlayerState state(ServerPlayerEntity player) {
		return STATES.computeIfAbsent(player, k -> new PlayerState());
	}

	private static long pack(int x, int y, int z) {
		return ((long) x & 0x3FFFFFFL) << 38 | ((long) z & 0x3FFFFFFL) << 12 | (y & 0xFFFL);
	}

	/** From ServerPlayerInteractionManager.tryBreakBlock, when it returned true. */
	public static void onBroken(ServerPlayerEntity player, int x, int y, int z) {
		state(player).broken.put(pack(x, y, z), tick);
	}

	/** Runs the server's own drop and returns the item entity it spawned, or -1. */
	private static int drop(ServerPlayerEntity player, float vx, float vy, float vz) {
		if (player.inventory.getSelectedItem() == null || player.health <= 0) return -1;
		ItemEntity item;
		DropCapture.begin(player);
		try {
			player.dropSelectedItem();
		} finally {
			item = DropCapture.end();
		}
		if (item == null) return -1;

		// What vanilla's dropItem computes before its random spread, from the server's view of the look.
		final float f = 0.3F;
		final double bx = -MathHelper.sin(player.yaw / 180.0F * (float) Math.PI) * MathHelper.cos(player.pitch / 180.0F * (float) Math.PI) * f;
		final double bz = MathHelper.cos(player.yaw / 180.0F * (float) Math.PI) * MathHelper.cos(player.pitch / 180.0F * (float) Math.PI) * f;
		final double by = -MathHelper.sin(player.pitch / 180.0F * (float) Math.PI) * f + 0.1F;
		// Spread is at most 0.02 sideways and 0.1 up or down; 0.06 more absorbs a look packet still in flight.
		if (Math.abs(vx - bx) <= 0.08 && Math.abs(vz - bz) <= 0.08 && Math.abs(vy - by) <= 0.16) {
			item.velocityX = vx;
			item.velocityY = vy;
			item.velocityZ = vz;
		}
		return item.id;
	}

	/** End of PlayerManager.updateAllChunks: answer every settled action. */
	public static void flush() {
		tick++;
		if (STATES.isEmpty()) return;
		Iterator<Map.Entry<ServerPlayerEntity, PlayerState>> players = STATES.entrySet().iterator();
		while (players.hasNext()) {
			Map.Entry<ServerPlayerEntity, PlayerState> entry = players.next();
			ServerPlayerEntity player = entry.getKey();
			PlayerState s = entry.getValue();
			if (player.networkHandler == null || player.networkHandler.disconnected || player.dead) {
				players.remove();
				continue;
			}
			s.broken.values().removeIf(t -> tick - t > BROKEN_MEMORY);
			Iterator<Pending> it = s.pending.iterator();
			while (it.hasNext()) {
				Pending p = it.next();
				boolean broken = false;
				if (p.type == PredictChannels.BREAK) {
					broken = s.broken.containsKey(pack(p.x, p.y, p.z))
						|| player.world.getBlockId(p.x, p.y, p.z) != p.brokenId;
					if (!broken && p.age++ < BREAK_TIMEOUT && stillMining(player, p)) {
						continue;
					}
				} else if (!p.ready) {
					continue;
				} else if (p.type == PredictChannels.USE
					&& ((ServerPlayerInteractionManagerAccessor) player.interactionManager).retronetwork$isMining()
					&& p.age++ < BREAK_TIMEOUT) {
					// A mod action that rides on a dig (a RedPower part coming off) happens when the deferred dig
					// finishes, not when its packet arrives: answer after that.
					continue;
				}
				// Block changes (and chunk columns) wait in the world-packet queue; the ack is a custom payload
				// on the normal queue and would overtake them. Answer once everything before it is out.
				if (player.networkHandler.getBlockDataSendQueueSize() > 0 && p.age++ < BREAK_TIMEOUT) {
					continue;
				}
				it.remove();
				send(player, p, broken);
			}
			if (s.pending.isEmpty() && s.broken.isEmpty()) {
				players.remove();
			}
		}
	}

	/** The server accepted the start of this dig but has not finished it yet (vanilla defers short digs). */
	private static boolean stillMining(ServerPlayerEntity player, Pending p) {
		ServerPlayerInteractionManagerAccessor im = (ServerPlayerInteractionManagerAccessor) player.interactionManager;
		return im.retronetwork$isMining()
			&& im.retronetwork$getMiningX() == p.x && im.retronetwork$getMiningY() == p.y && im.retronetwork$getMiningZ() == p.z;
	}

	private static void send(ServerPlayerEntity player, Pending p, boolean broken) {
		if (!ServerPlayNetworking.isPlayReady(player, PredictChannels.PREDICT_ACK)) return;
		ServerPlayNetworking.send(player, PredictChannels.PREDICT_ACK, buffer -> {
			buffer.writeVarInt(p.type);
			buffer.writeVarInt(p.seq);
			if (p.type == PredictChannels.BREAK) {
				buffer.writeBoolean(broken);
			} else if (p.type == PredictChannels.DROP) {
				buffer.writeInt(p.entityId);
			}
		});
		RetroPredict.log("ack " + player.name + " type=" + p.type + " seq=" + p.seq
			+ (p.type == PredictChannels.BREAK ? " broken=" + broken + " waited=" + p.age : "")
			+ (p.type == PredictChannels.DROP ? " entity=" + p.entityId : ""));
	}
}
