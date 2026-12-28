package com.periut.retroapi.netsync;

import com.periut.retroapi.entity.EntityRegistration;
import com.periut.retroapi.entity.RetroSyncedEntity;
import com.periut.retroapi.mixin.netsync.EntityNbtInvoker;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.entity.projectile.FireballEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Collects a registered entity's state on the server and applies it on the client. */
public final class EntityState {
	private EntityState() {}

	/** Animation timers: the client runs its own from the status packets, so they are neither sent nor touched. */
	private static final Set<String> CLIENT_TIMERS = Set.of("HurtTime", "DeathTime", "AttackTime");

	private static final Map<Class<?>, FieldSync> FIELDS = new ConcurrentHashMap<>();

	private static FieldSync fields(Entity entity, EntityRegistration reg) {
		return FIELDS.computeIfAbsent(entity.getClass(), c -> GameValues.fields(c, reg.getExcludedFields()));
	}

	/** Everything to be synced right now; empty when there is nothing. */
	public static Map<String, byte[]> capture(Entity entity, EntityRegistration reg) {
		Map<String, byte[]> state = new LinkedHashMap<>();
		if (reg.syncsRiders()) {
			state.put(StateMessage.VEHICLE, StateMessage.ofInt(entity.vehicle == null ? -1 : entity.vehicle.id));
			state.put(StateMessage.PASSENGER, StateMessage.ofInt(entity.passenger == null ? -1 : entity.passenger.id));
		}
		if (reg.syncsNbt() && !GameValues.failed(entity.getClass(), "Writing sync NBT")) {
			try {
				NbtCompound nbt = new NbtCompound();
				if (entity instanceof RetroSyncedEntity synced) {
					synced.writeSyncNbt(nbt);
				} else {
					((EntityNbtInvoker) entity).retroapi$writeNbt(nbt);
					nbt = without(nbt, CLIENT_TIMERS);
				}
				state.put(StateMessage.NBT, GameValues.bytes(nbt));
			} catch (IOException | RuntimeException e) {
				GameValues.warnOnce(entity.getClass(), "Writing sync NBT", e);
			}
		}
		if (reg.syncsFields()) {
			fields(entity, reg).write(entity, state);
		}
		if ((reg.syncsNbt() || reg.syncsFields()) && (entity instanceof ArrowEntity || entity instanceof FireballEntity)) {
			LivingEntity owner = entity instanceof ArrowEntity arrow ? arrow.owner : ((FireballEntity) entity).owner;
			state.put(StateMessage.OWNER, StateMessage.ofInt(owner == null ? -1 : owner.id));
		}
		return state;
	}

	private static NbtCompound without(NbtCompound nbt, Set<String> keys) {
		NbtCompound out = new NbtCompound();
		for (Object value : nbt.values()) {
			NbtElement element = (NbtElement) value;
			if (!keys.contains(element.getKey())) out.put(element.getKey(), element);
		}
		return out;
	}

	/**
	 * Client: applies the NBT and field entries. Returns the entity references that could not be resolved yet.
	 * Rider and owner entries are the caller's.
	 */
	public static Map<String, byte[]> apply(Entity entity, EntityRegistration reg, Map<String, byte[]> state) {
		FieldSync fields = reg.syncsFields() ? fields(entity, reg) : null;
		byte[] data = state.get(StateMessage.NBT);
		if (data != null && reg.syncsNbt() && !GameValues.failed(entity.getClass(), "Reading sync NBT")) {
			// The read method resets whatever it does not find; fields only the client changes must survive it.
			Object[] local = fields == null ? null : fields.save(entity);
			LivingEntity living = entity instanceof LivingEntity l ? l : null;
			int hurt = living == null ? 0 : living.hurtTime;
			int death = living == null ? 0 : living.deathTime;
			int attack = living == null ? 0 : living.attackCooldown;
			try {
				NbtCompound nbt = GameValues.nbt(data);
				if (entity instanceof RetroSyncedEntity synced) {
					synced.readSyncNbt(nbt);
				} else {
					((EntityNbtInvoker) entity).retroapi$readNbt(nbt);
				}
			} catch (IOException | RuntimeException e) {
				GameValues.warnOnce(entity.getClass(), "Reading sync NBT", e);
			}
			if (living != null) {
				living.hurtTime = hurt;
				living.deathTime = death;
				living.attackCooldown = attack;
			}
			if (local != null) fields.restore(entity, local);
		}
		return fields == null ? Map.of() : fields.read(entity, state);
	}
}
