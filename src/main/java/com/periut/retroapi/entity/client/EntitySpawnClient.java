package com.periut.retroapi.entity.client;

import com.periut.retroapi.RetroAPI;
import com.periut.retroapi.entity.EntityRegistration;
import com.periut.retroapi.entity.spawn.RetroEntitySpawnData;
import com.periut.retroapi.entity.spawn.RetroHasOwner;
import com.periut.retroapi.entity.spawn.RetroMobSpawnData;
import com.periut.retroapi.mixin.entity.client.ClientNetworkHandlerAccessor;
import com.periut.retroapi.registry.RetroRegistry;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.world.ClientWorld;
import net.minecraft.world.World;
import net.ornithemc.osl.networking.api.PacketBuffer;
import net.ornithemc.osl.networking.api.client.ClientPacketListener;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.Map;

/**
 * Client-side spawn handlers for {@link com.periut.retroapi.network.RetroAPINetworking#ENTITY_SPAWN_CHANNEL}
 * and {@code ENTITY_SPAWN_MOB_CHANNEL}. Reconstructs the modded entity and registers it under the server's id
 * via {@link ClientWorld#forceEntity}, so subsequent vanilla position/velocity/despawn packets drive it.
 * Reads fields in the exact order {@link com.periut.retroapi.entity.EntitySpawnCodec} writes them. Mirrors
 * StationAPI's {@code EntityClientNetworkHandler}.
 */
public final class EntitySpawnClient {
	private EntitySpawnClient() {}

	/** Told about every modded entity the server spawns, once it is fully set up (owner, tracker, extra data). */
	@FunctionalInterface
	public interface SpawnListener {
		/** @param ownerId the owner's entity id from the packet, or 0 when it has none */
		void onSpawn(ClientWorld world, Entity entity, int ownerId);
	}

	/** Set by RetroNetwork's prediction (hands a locally predicted ghost over to the server's entity); null otherwise. */
	public static volatile SpawnListener spawnListener;

	public static void handleEntitySpawn(ClientPacketListener.Context ctx, PacketBuffer buf) throws IOException {
		ctx.ensureOnMainThread(); // reschedules onto the main thread, then re-runs here

		String handler = buf.readString();
		int id = buf.readVarInt();
		int tx = buf.readInt(), ty = buf.readInt(), tz = buf.readInt();
		int ownerId = buf.readVarInt();
		double vx = 0, vy = 0, vz = 0;
		if (ownerId > 0) {
			vx = buf.readShort() / 8000.0D;
			vy = buf.readShort() / 8000.0D;
			vz = buf.readShort() / 8000.0D;
		}
		boolean sync = buf.readBoolean();
		byte[] trackerBytes = sync ? buf.readByteArray() : null;

		EntityRegistration reg = RetroRegistry.getEntityByStringId(handler);
		if (reg == null) {
			RetroAPI.LOGGER.warn("No entity registered for spawn handler {}", handler);
			return;
		}
		ClientWorld world = (ClientWorld) ctx.minecraft().world;
		if (world == null) return;

		Entity e = create(reg, world, tx / 32.0D, ty / 32.0D, tz / 32.0D);
		if (e == null) return;
		e.trackedPosX = tx;
		e.trackedPosY = ty;
		e.trackedPosZ = tz;
		e.yaw = 0.0F;
		e.pitch = 0.0F;
		e.id = id;
		world.forceEntity(id, e);

		if (ownerId > 0) {
			if (e instanceof RetroHasOwner owned) {
				owned.setOwner(((ClientNetworkHandlerAccessor) ctx.networkHandler()).retroapi$getEntity(ownerId));
			}
			e.setVelocityClient(vx, vy, vz);
		}
		if (trackerBytes != null) {
			e.getDataTracker().writeUpdatedEntries(DataTracker.readEntries(toStream(trackerBytes)));
		}
		if (e instanceof RetroEntitySpawnData provider) {
			provider.readExtra(buf);
		}
		SpawnListener listener = spawnListener;
		if (listener != null) {
			listener.onSpawn(world, e, ownerId > 0 && ownerId != id ? ownerId : 0);
		}
	}

	public static void handleMobSpawn(ClientPacketListener.Context ctx, PacketBuffer buf) throws IOException {
		ctx.ensureOnMainThread();

		String handler = buf.readString();
		int id = buf.readVarInt();
		int tx = buf.readInt(), ty = buf.readInt(), tz = buf.readInt();
		float yaw = buf.readByte() * 360 / 256.0F;
		float pitch = buf.readByte() * 360 / 256.0F;
		byte[] trackerBytes = buf.readByteArray();

		EntityRegistration reg = RetroRegistry.getEntityByStringId(handler);
		if (reg == null) {
			RetroAPI.LOGGER.warn("No entity registered for spawn handler {}", handler);
			return;
		}
		ClientWorld world = (ClientWorld) ctx.minecraft().world;
		if (world == null) return;

		// Mobs without spawn data of their own were not sent before, so a mod may still send its own. Keep the
		// entity the mod made; one RetroAPI made under this id is replaced as usual.
		if (!RetroMobSpawnData.class.isAssignableFrom(reg.getEntityClass())) {
			Entity existing = world.getEntity(id);
			if (existing != null && !spawnedHere(existing, id)) {
				existing.trackedPosX = tx;
				existing.trackedPosY = ty;
				existing.trackedPosZ = tz;
				return;
			}
		}

		if (!(create(reg, world, tx / 32.0D, ty / 32.0D, tz / 32.0D) instanceof LivingEntity mob)) return;
		mob.trackedPosX = tx;
		mob.trackedPosY = ty;
		mob.trackedPosZ = tz;
		mob.id = id;
		mob.setPositionAndAngles(tx / 32.0D, ty / 32.0D, tz / 32.0D, yaw, pitch);
		mob.interpolateOnly = true;
		world.forceEntity(id, mob);
		SPAWNED.put(id, new WeakReference<>(mob));
		mob.getDataTracker().writeUpdatedEntries(DataTracker.readEntries(toStream(trackerBytes)));

		if (mob instanceof RetroMobSpawnData provider) {
			provider.readExtra(buf);
		}
	}

	/** The mobs this class put into the world, by network id. */
	private static final Map<Integer, WeakReference<Entity>> SPAWNED = new HashMap<>();

	private static boolean spawnedHere(Entity entity, int id) {
		WeakReference<Entity> made = SPAWNED.get(id);
		return made != null && made.get() == entity;
	}

	/**
	 * The registration's factory, or without one the class's {@code (World)} constructor, which anything vanilla can
	 * load from a save has.
	 */
	private static Entity create(EntityRegistration reg, World world, double x, double y, double z) {
		if (reg.getEntityFactory() != null) {
			return reg.getEntityFactory().create(world, x, y, z); // the constructor takes the coordinates
		}
		Entity e = null;
		if (reg.getMobFactory() != null) {
			e = reg.getMobFactory().create(world);
		} else if (reg.getSimpleEntityFactory() != null) {
			e = reg.getSimpleEntityFactory().create(world);
		} else {
			try {
				try {
					e = construct(reg.getEntityClass(), new Class<?>[] {World.class}, world);
				} catch (NoSuchMethodException positionOnly) {
					e = construct(reg.getEntityClass(),
						new Class<?>[] {World.class, double.class, double.class, double.class}, world, x, y, z);
				}
			} catch (ReflectiveOperationException | RuntimeException | LinkageError failed) {
				RetroAPI.LOGGER.warn("Cannot create {}; register a factory for it", reg.getId(), failed);
			}
		}
		if (e != null) e.setPositionAndAngles(x, y, z, 0.0F, 0.0F);
		return e;
	}

	private static Entity construct(Class<? extends Entity> type, Class<?>[] parameters, Object... arguments)
			throws ReflectiveOperationException {
		java.lang.reflect.Constructor<? extends Entity> constructor = type.getDeclaredConstructor(parameters);
		constructor.setAccessible(true);
		return constructor.newInstance(arguments);
	}

	private static DataInputStream toStream(byte[] bytes) {
		return new DataInputStream(new ByteArrayInputStream(bytes));
	}
}
