package com.periut.retroapi.entity;

import com.periut.retroapi.entity.client.EntityFactory;
import com.periut.retroapi.entity.client.MobFactory;
import com.periut.retroapi.entity.client.SimpleEntityFactory;
import com.periut.retroapi.entity.spawn.RetroEntitySpawnData;
import com.periut.retroapi.entity.spawn.RetroMobSpawnData;
import com.periut.retroapi.netsync.SyncOptions;
import com.periut.retroapi.netsync.TrackingDefaults;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.ornithemc.osl.core.api.util.NamespacedIdentifier;

import java.util.HashSet;
import java.util.Set;

/**
 * One modded entity registration: its namespaced id, class, tracking params, living-ness, and the
 * client factory, in one object the tracker mixin reads.
 *
 * <p>The entity id is stored as a {@link NamespacedIdentifier}; the string written into vanilla's
 * {@code EntityRegistry} (and therefore the saved {@code Entities} NBT {@code id} tag) is
 * {@code id.toString()} - byte-identical to what StationAPI writes (the entity-id flattening contract).
 */
public class EntityRegistration {
	/** sendVelocity tri-state: let the tracker decide (vanilla default). */
	public static final int SEND_VELOCITY_UNSET = -1;
	public static final int SEND_VELOCITY_FALSE = 0;
	public static final int SEND_VELOCITY_TRUE = 1;

	private final NamespacedIdentifier id;
	private final Class<? extends Entity> entityClass;
	private boolean networkOnly;
	private boolean trackingSet;
	private TrackingDefaults defaults;

	private Boolean autoSync;
	private Boolean syncNbt;
	private Boolean syncFields;
	private boolean syncRiders = true;
	private Boolean riderInput;
	private int syncInterval = SyncOptions.DEFAULT_INTERVAL;
	private final Set<String> excludedFields = new HashSet<>();

	private int trackingDistance = 80;
	private int updatePeriod = 3;
	private int sendVelocity = SEND_VELOCITY_UNSET;
	private boolean living = false;
	private EntityFactory entityFactory;
	private SimpleEntityFactory simpleEntityFactory;
	private MobFactory mobFactory;

	public EntityRegistration(NamespacedIdentifier id, Class<? extends Entity> entityClass) {
		this.id = id;
		this.entityClass = entityClass;
		this.living = LivingEntity.class.isAssignableFrom(entityClass);
	}

	public NamespacedIdentifier getId() { return id; }
	public Class<? extends Entity> getEntityClass() { return entityClass; }
	/** Unless {@link #tracking} was called, these three come from the kind of entity ({@link TrackingDefaults}). */
	public int getTrackingDistance() { return trackingSet ? trackingDistance : defaults().distance(); }
	public int getUpdatePeriod() { return trackingSet ? updatePeriod : defaults().period(); }
	public int getSendVelocity() {
		return trackingSet ? sendVelocity : defaults().velocity() ? SEND_VELOCITY_TRUE : SEND_VELOCITY_FALSE;
	}

	private TrackingDefaults defaults() {
		if (defaults == null) defaults = TrackingDefaults.of(entityClass);
		return defaults;
	}

	/** Registered for networking only: the class keeps whatever name vanilla or its mod saves it under. */
	public boolean isNetworkOnly() { return networkOnly; }

	/**
	 * Whether state is sent after the spawn. On by default, except for a class that writes its own spawn data
	 * ({@link RetroEntitySpawnData}, {@link RetroMobSpawnData}): that one has its networking already.
	 */
	public boolean autoSyncs() {
		if (autoSync != null) return autoSync;
		return !RetroEntitySpawnData.class.isAssignableFrom(entityClass) && !RetroMobSpawnData.class.isAssignableFrom(entityClass);
	}

	public boolean syncsNbt() { return syncNbt != null ? syncNbt : autoSyncs() || RetroSyncedEntity.class.isAssignableFrom(entityClass); }
	public boolean syncsFields() {
		return syncFields != null ? syncFields : autoSyncs() && !RetroSyncedEntity.class.isAssignableFrom(entityClass);
	}
	public boolean syncsRiders() { return syncRiders; }
	/** By default for mobs only: a cart or boat already takes its rider's movement from vanilla's packets. */
	public boolean takesRiderInput() { return riderInput != null ? riderInput : living; }
	public int getSyncInterval() { return syncInterval; }
	public Set<String> getExcludedFields() { return excludedFields; }

	/** Turns the automatic state sync (NBT and fields) on or off. */
	public EntityRegistration autoSync(boolean sync) { this.autoSync = sync; return this; }
	/** Whether the class's NBT save methods are used to sync it. */
	public EntityRegistration syncNbt(boolean sync) { this.syncNbt = sync; return this; }
	/** Whether the plain fields the modded class declares are synced. */
	public EntityRegistration syncFields(boolean sync) { this.syncFields = sync; return this; }
	/** Whether who rides it, and what it rides, is sent. */
	public EntityRegistration syncRiders(boolean sync) { this.syncRiders = sync; return this; }
	/** Whether a player riding it sends the server their jump and movement keys. */
	public EntityRegistration riderInput(boolean send) { this.riderInput = send; return this; }
	/** Ticks between checks for changed state (default 4). */
	public EntityRegistration syncInterval(int ticks) { this.syncInterval = Math.max(1, ticks); return this; }
	/** Fields never synced, by name: what the client animates for itself. Set at registration. */
	public EntityRegistration excludeFields(String... names) {
		for (String name : names) excludedFields.add(name);
		return this;
	}

	EntityRegistration networkOnly() { this.networkOnly = true; return this; }
	public boolean isLiving() { return living; }
	public EntityFactory getEntityFactory() { return entityFactory; }
	public SimpleEntityFactory getSimpleEntityFactory() { return simpleEntityFactory; }
	public MobFactory getMobFactory() { return mobFactory; }

	/** Tracking parameters; {@code sendVelocity} is one of the SEND_VELOCITY_* constants. */
	public EntityRegistration tracking(int distance, int period, int sendVelocity) {
		this.trackingDistance = distance;
		this.updatePeriod = period;
		this.sendVelocity = sendVelocity;
		this.trackingSet = true;
		return this;
	}

	/** Register a non-living entity factory (4-arg world+pos), for constructors that take spawn coordinates. */
	public EntityRegistration factory(EntityFactory factory) {
		this.entityFactory = factory;
		return this;
	}

	/**
	 * Register a non-living entity factory (1-arg world). The position from the spawn packet is applied
	 * after construction. This is the {@code extends Entity} counterpart of the living {@code factory(MobFactory)}
	 * overload, so {@code .factory(MyEntity::new)} works for a plain {@code MyEntity(World)} constructor.
	 */
	public EntityRegistration factory(SimpleEntityFactory factory) {
		this.simpleEntityFactory = factory;
		this.living = false;
		return this;
	}

	/** Register a living (mob) factory (world only); marks this registration living. */
	public EntityRegistration factory(MobFactory factory) {
		this.mobFactory = factory;
		this.living = true;
		return this;
	}

	public EntityRegistration living() { this.living = true; return this; }
	public EntityRegistration nonLiving() { this.living = false; return this; }
}
