package com.periut.retroapi.mixin.dimension.server;

import com.periut.retroapi.dimension.DimensionRegistration;
import com.periut.retroapi.dimension.RetroDimensionRegistry;
import net.minecraft.network.packet.s2c.play.WorldTimeUpdateS2CPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.PlayerManager;
import net.minecraft.server.entity.EntityTracker;
import net.minecraft.server.world.ReadOnlyServerWorld;
import net.minecraft.server.world.ServerWorldEventListener;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.ServerWorld;
import net.minecraft.world.storage.WorldStorage;
import net.minecraft.world.storage.WorldStorageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.HashMap;
import java.util.Map;

/**
 * Server-side modded-dimension worlds + entity trackers. Vanilla hardcodes length-2 arrays
 * ({@code worlds[0]}=overworld, {@code worlds[1]}=nether) and resolves {@code getWorld}/
 * {@code getEntityTracker} with a ternary on {@code id == -1}. Rather than resize the arrays and
 * binary-search them (StationAPI's fragile approach), we keep the vanilla arrays untouched and store
 * modded dimensions in side maps keyed by serial id. Each modded world is a {@link ReadOnlyServerWorld}
 * delegating to the overworld - exactly like the nether - so it shares the overworld's storage handle
 * but gets its own {@code DIM<n>/} folder via {@link com.periut.retroapi.mixin.dimension.RegionWorldStorageMixin}.
 * Disabled under StationAPI (it owns server dimension arrays).
 */
@Mixin(MinecraftServer.class)
public abstract class MinecraftServerMixin {
	@Unique private static final Logger RETRO_LOGGER = LogManager.getLogger("RetroAPI/Dimensions");
	/** Vanilla's spawn-region preload reach in blocks (MinecraftServer.loadWorld uses 196). */
	@Unique private static final int RETRO_PRELOAD_REACH = 196;

	@Shadow public ServerWorld[] worlds;
	@Shadow private boolean running;
	@Shadow public PlayerManager playerManager;
	@Shadow int ticks;

	@Unique private final Map<Integer, ServerWorld> retroapi$moddedWorlds = new HashMap<>();
	@Unique private final Map<Integer, EntityTracker> retroapi$moddedTrackers = new HashMap<>();

	@Inject(method = "loadWorld", at = @At("RETURN"))
	private void retroapi$createModdedWorlds(WorldStorageSource storageSource, String worldDir, long seed, CallbackInfo ci) {
		if (this.worlds == null || this.worlds.length == 0 || this.worlds[0] == null) return;
		MinecraftServer self = (MinecraftServer) (Object) this;
		WorldStorage storage = this.worlds[0].getWorldStorage();
		for (DimensionRegistration reg : RetroDimensionRegistry.getAll()) {
			int serialId = reg.getSerialId();
			// ReadOnlyServerWorld(server, sharedStorage, worldDir, dimId, seed, overworldDelegate) - the
			// exact shape vanilla uses for the nether. Its ctor calls Dimension.fromId(serialId) (resolved
			// by DimensionMixin) and storage.getChunkStorage(thatDimension) (routed to DIM<n>/).
			ServerWorld world = new ReadOnlyServerWorld(self, storage, worldDir, serialId, seed, this.worlds[0]);
			world.addEventListener(new ServerWorldEventListener(self, world));
			// Mirror the REST of vanilla's per-world setup too - loadWorld only applies these to
			// the length-2 array, so without them a modded dimension runs at difficulty 0 forever
			// (no difficulty-gated hostile AI, no natural monster spawning).
			world.difficulty = self.properties.getProperty("spawn-monsters", true) ? 1 : 0;
			world.allowSpawning(self.properties.getProperty("spawn-monsters", true), self.spawnAnimals);
			retroapi$moddedWorlds.put(serialId, world);
			retroapi$moddedTrackers.put(serialId, new EntityTracker(self, serialId));

			// Preload the spawn region EXACTLY like vanilla's loadWorld does for the overworld/nether:
			// getSpawnPos-centered, reach 196 in steps of 16, with the lighting-update drain, abortable
			// via `running`.
			RETRO_LOGGER.info("Preparing start region for modded dimension {} (serial id {})", reg.getId(), serialId);
			Vec3i spawn = world.getSpawnPos();
			long lastLog = System.currentTimeMillis();
			for (int k = -RETRO_PRELOAD_REACH; k <= RETRO_PRELOAD_REACH && this.running; k += 16) {
				for (int l = -RETRO_PRELOAD_REACH; l <= RETRO_PRELOAD_REACH && this.running; l += 16) {
					long now = System.currentTimeMillis();
					if (now < lastLog) lastLog = now;
					if (now > lastLog + 1000L) {
						int total = (RETRO_PRELOAD_REACH * 2 + 1) * (RETRO_PRELOAD_REACH * 2 + 1);
						int done = (k + RETRO_PRELOAD_REACH) * (RETRO_PRELOAD_REACH * 2 + 1) + l + 1;
						RETRO_LOGGER.info("Preparing spawn area ({}): {}%", reg.getId(), done * 100 / total);
						lastLog = now;
					}
					world.chunkCache.loadChunk(spawn.x + k >> 4, spawn.z + l >> 4);
					while (world.doLightingUpdates() && this.running) {
					}
				}
			}
		}
	}

	/**
	 * Drive the modded worlds + entity trackers every server tick. Vanilla's {@code tick()} only
	 * iterates the fixed length-2 {@code worlds}/{@code entityTrackers} arrays, so side-mapped
	 * state must be driven by hand: mirror vanilla's per-world tick body for each modded world,
	 * then tick the modded trackers. Disabled under StationAPI.
	 */
	@Inject(method = "tick", at = @At("TAIL"))
	private void retroapi$tickModdedWorlds(CallbackInfo ci) {
		for (ServerWorld world : retroapi$moddedWorlds.values()) {
			// save-off only reaches the worlds array, and every world writes level.dat.
			world.savingDisabled = this.worlds[0].savingDisabled;
			if (this.ticks % 20 == 0) {
				this.playerManager.sendToDimension(new WorldTimeUpdateS2CPacket(com.periut.retroapi.gamerule.HeldSun.dayTime(world)), world.dimension.id);
			}
			world.tick();
			while (world.doLightingUpdates()) {
			}
			world.tickEntities();
		}
		for (EntityTracker tracker : retroapi$moddedTrackers.values()) {
			tracker.tick();
		}
	}

	/**
	 * Save the side-mapped modded worlds whenever vanilla saves the overworld/nether: vanilla's
	 * {@code saveWorlds()} only iterates the fixed length-2 {@code worlds[]} array, so without this
	 * their chunks (and the RetroAPI sidecars) are never persisted. Disabled under StationAPI.
	 */
	@Inject(method = "saveWorlds", at = @At("TAIL"))
	private void retroapi$saveModdedWorlds(CallbackInfo ci) {
		for (ServerWorld world : retroapi$moddedWorlds.values()) {
			// Mirror vanilla's per-world save: saveWithLoadingDisplay persists the CHUNKS (and drives
			// the RetroAPI sidecar hook); forceSave alone only flushes level state, never chunks.
			world.saveWithLoadingDisplay(true, null);
			world.forceSave();
		}
	}

	@Inject(method = "getWorld", at = @At("HEAD"), cancellable = true)
	private void retroapi$getModdedWorld(int dimensionId, CallbackInfoReturnable<ServerWorld> cir) {
		ServerWorld world = retroapi$moddedWorlds.get(dimensionId);
		if (world != null) cir.setReturnValue(world);
	}

	@Inject(method = "getEntityTracker", at = @At("HEAD"), cancellable = true)
	private void retroapi$getModdedTracker(int dimensionId, CallbackInfoReturnable<EntityTracker> cir) {
		EntityTracker tracker = retroapi$moddedTrackers.get(dimensionId);
		if (tracker != null) cir.setReturnValue(tracker);
	}
}
