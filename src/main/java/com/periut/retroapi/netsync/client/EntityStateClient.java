package com.periut.retroapi.netsync.client;

import com.periut.retroapi.entity.EntityRegistration;
import com.periut.retroapi.entity.RetroSyncedEntity;
import com.periut.retroapi.netsync.EntityState;
import com.periut.retroapi.netsync.GameValues;
import com.periut.retroapi.netsync.StateMessage;
import com.periut.retroapi.network.RetroAPINetworking;
import com.periut.retroapi.registry.RetroRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.entity.projectile.FireballEntity;
import net.minecraft.world.ClientWorld;
import net.ornithemc.osl.lifecycle.api.client.MinecraftClientEvents;
import net.ornithemc.osl.networking.api.client.ClientPlayNetworking;

import java.io.IOException;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

/** Client half of the entity state sync. References to entities that have not arrived are retried each tick. */
public final class EntityStateClient {
	private EntityStateClient() {}

	private static final Map<Entity, Map<String, byte[]>> WAITING = new IdentityHashMap<>();

	public static void register() {
		GameValues.setEntityLookup(EntityStateClient::entity);
		ClientPlayNetworking.registerListener(RetroAPINetworking.ENTITY_STATE_CHANNEL, (ctx, buffer) -> {
			int id = buffer.readVarInt();
			byte[] data = buffer.readByteArray();
			ctx.ensureOnMainThread();
			Entity entity = entity(id);
			if (entity == null || entity == ctx.minecraft().player) return;
			try {
				apply(ctx.minecraft(), entity, StateMessage.read(data));
			} catch (IOException e) {
				GameValues.warnOnce(entity.getClass(), "Reading a state packet", e);
			}
		});
		MinecraftClientEvents.TICK_END.register(EntityStateClient::tick);
	}

	private static Entity entity(int id) {
		Minecraft minecraft = (Minecraft) net.fabricmc.loader.api.FabricLoader.getInstance().getGameInstance();
		if (minecraft.player != null && minecraft.player.id == id) return minecraft.player;
		return minecraft.world instanceof ClientWorld world ? world.getEntity(id) : null;
	}

	private static void apply(Minecraft minecraft, Entity entity, Map<String, byte[]> state) {
		EntityRegistration reg = RetroRegistry.getEntityRegistration(entity.getClass());
		if (reg == null) return;
		Map<String, byte[]> later = new LinkedHashMap<>();
		OpenTarget.keepingSlots(minecraft, entity, () -> later.putAll(EntityState.apply(entity, reg, state)));
		references(minecraft, entity, state, later);
		if (entity instanceof RetroSyncedEntity synced && state.containsKey(StateMessage.NBT)) synced.onSynced();

		Map<String, byte[]> waiting = WAITING.get(entity);
		if (waiting != null) waiting.keySet().removeAll(state.keySet()); // superseded
		if (!later.isEmpty()) WAITING.computeIfAbsent(entity, e -> new LinkedHashMap<>()).putAll(later);
	}

	/** Riders and the vanilla owner field. The local player's riding arrives in vanilla's own packet. */
	private static void references(Minecraft minecraft, Entity entity, Map<String, byte[]> state,
			Map<String, byte[]> later) {
		byte[] value = state.get(StateMessage.VEHICLE);
		if (value != null) {
			int id = StateMessage.toInt(value);
			Entity vehicle = id < 0 ? null : entity(id);
			if (id >= 0 && vehicle == null) later.put(StateMessage.VEHICLE, value);
			else if (entity.vehicle != vehicle) entity.setVehicle(vehicle); // setVehicle(current) would dismount
		}
		value = state.get(StateMessage.PASSENGER);
		if (value != null) {
			int id = StateMessage.toInt(value);
			Entity passenger = id < 0 ? null : entity(id);
			if (id >= 0 && passenger == null) {
				later.put(StateMessage.PASSENGER, value);
			} else if (passenger == null) {
				if (entity.passenger != null && entity.passenger != minecraft.player) entity.passenger.setVehicle(null);
			} else if (passenger != minecraft.player && passenger.vehicle != entity) {
				passenger.setVehicle(entity);
			}
		}
		value = state.get(StateMessage.OWNER);
		if (value != null) {
			int id = StateMessage.toInt(value);
			Entity owner = id < 0 ? null : entity(id);
			if (id >= 0 && owner == null) later.put(StateMessage.OWNER, value);
			else if (owner == null || owner instanceof LivingEntity) {
				if (entity instanceof ArrowEntity arrow) arrow.owner = (LivingEntity) owner;
				else if (entity instanceof FireballEntity fireball) fireball.owner = (LivingEntity) owner;
			}
		}
	}

	private static void tick(Minecraft minecraft) {
		RiderInputClient.tick(minecraft);
		if (WAITING.isEmpty()) return;
		if (minecraft.world == null) {
			WAITING.clear();
			return;
		}
		// Copied: applying may add to the map.
		Iterator<Map.Entry<Entity, Map<String, byte[]>>> it = new java.util.ArrayList<>(WAITING.entrySet()).iterator();
		while (it.hasNext()) {
			Map.Entry<Entity, Map<String, byte[]>> entry = it.next();
			Entity entity = entry.getKey();
			WAITING.remove(entity);
			if (entity.dead || entity.world != minecraft.world) continue;
			EntityRegistration reg = RetroRegistry.getEntityRegistration(entity.getClass());
			if (reg == null) continue;
			Map<String, byte[]> state = entry.getValue();
			Map<String, byte[]> later = new LinkedHashMap<>(EntityState.apply(entity, reg, state));
			references(minecraft, entity, state, later);
			if (!later.isEmpty()) WAITING.put(entity, later);
		}
	}
}
