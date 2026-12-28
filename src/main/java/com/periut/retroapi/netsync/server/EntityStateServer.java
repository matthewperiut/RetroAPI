package com.periut.retroapi.netsync.server;

import com.periut.retroapi.entity.EntityRegistration;
import com.periut.retroapi.netsync.EntityState;
import com.periut.retroapi.netsync.GameValues;
import com.periut.retroapi.netsync.StateMessage;
import com.periut.retroapi.network.RetroAPINetworking;
import com.periut.retroapi.registry.RetroRegistry;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.ornithemc.osl.networking.api.server.ServerPlayNetworking;

import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Server half of the entity state sync: full state right after a spawn, then only what changed, to the players
 * the tracker has watching. A client without the channel (vanilla, older RetroAPI) is sent nothing.
 */
public final class EntityStateServer {
	private EntityStateServer() {}

	/** A custom payload holds less than 32767 bytes. */
	private static final int MAX = 32700;

	/** What the watchers of an entity were last told. */
	private static final Map<Entity, Map<String, byte[]>> SENT = new WeakHashMap<>();

	/** After an entity's spawn packet: everything, to that one player. */
	public static void onSpawn(ServerPlayerEntity player, Entity entity) {
		EntityRegistration reg = RetroRegistry.getEntityRegistration(entity.getClass());
		if (reg == null) return;
		Map<String, byte[]> now = EntityState.capture(entity, reg);
		Map<String, byte[]> before = SENT.get(entity);
		if (before == null) {
			SENT.put(entity, now);
		} else if (!StateMessage.delta(before, now).isEmpty()) {
			// This player has something newer than the others. Should it change back before the next check, a delta
			// would never say so to this player: tell everyone everything instead.
			SENT.remove(entity);
		}
		send(player, entity, now);
	}

	/** From the tracker, every tick. */
	public static void tick(Entity entity, int ticks, Set<ServerPlayerEntity> watchers) {
		if (watchers.isEmpty()) return;
		EntityRegistration reg = RetroRegistry.getEntityRegistration(entity.getClass());
		if (reg == null || entity.dead || ticks % reg.getSyncInterval() != 0) return;
		Map<String, byte[]> now = EntityState.capture(entity, reg);
		Map<String, byte[]> changed = StateMessage.delta(SENT.put(entity, now), now);
		for (ServerPlayerEntity player : watchers) {
			send(player, entity, changed);
		}
	}

	private static void send(ServerPlayerEntity player, Entity entity, Map<String, byte[]> state) {
		if (state.isEmpty() || !ServerPlayNetworking.isPlayReady(player, RetroAPINetworking.ENTITY_STATE_CHANNEL)) return;
		byte[] data = StateMessage.write(state);
		if (data.length > MAX) {
			GameValues.warnOnce(entity.getClass(), "Sending a state over the packet limit", new IllegalStateException(data.length + " bytes"));
			return;
		}
		ServerPlayNetworking.send(player, RetroAPINetworking.ENTITY_STATE_CHANNEL, buf -> {
			buf.writeVarInt(entity.id);
			buf.writeByteArray(data);
		});
	}
}
