package com.periut.retrotweaks.mixin.server;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.periut.retrotweaks.config.Config;
import com.periut.retrotweaks.feature.threading.ChunkPregen;
import com.periut.retrotweaks.feature.threading.ChunkLoadAhead;

import com.periut.retrotweaks.feature.threading.ServerChunkQueue;

import net.minecraft.server.world.chunk.ServerChunkCache;
import net.minecraft.world.ServerWorld;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkSource;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Dedicated server twin of {@code ChunkCachePregenMixin}; see there. Also the cache's side of
 * {@link ServerChunkQueue}: the queue's tick work, its between-ticks slices, and the unload budget.
 */
@Mixin(ServerChunkCache.class)
public class ServerChunkCachePregenMixin implements ServerChunkQueue.Host {

	@Shadow private ServerWorld world;

	@Unique private ChunkPregen retrotweaks$pregen;

	@WrapOperation(method = "loadChunk", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/chunk/ChunkSource;getChunk(II)Lnet/minecraft/world/chunk/Chunk;"))
	private Chunk retrotweaks$pregen(ChunkSource generator, int x, int z, Operation<Chunk> original) {
		if (!Config.SYSTEM.threadedWorldGen) {
			this.retrotweaks$pregen = null;
			return original.call(generator, x, z);
		}
		if (this.retrotweaks$pregen == null) {
			this.retrotweaks$pregen = ChunkPregen.create(this.world, generator);
		}
		Chunk chunk = this.retrotweaks$pregen.take(x, z);
		if (chunk == null) {
			chunk = original.call(generator, x, z);
		}
		this.retrotweaks$pregen.ahead((ChunkSource) (Object) this, x, z);
		return chunk;
	}

	@Unique private final ChunkLoadAhead retrotweaks$loadAhead = new ChunkLoadAhead();

	/** Vanilla's unload request, despite the name: queues the chunk for unloading unless it is near spawn. */
	@Shadow public void isLoaded(int chunkX, int chunkZ) {
	}

	@Shadow private java.util.Map<Integer, Chunk> chunksByPos;

	/**
	 * Never queue a chunk that is not loaded: vanilla's tick then reads it back as null and the server thread
	 * dies with an NPE. Load-ahead released chunks vanilla had already unloaded (a player teleporting far away
	 * was enough to stop the dedicated server).
	 */
	@Inject(method = "isLoaded", at = @At("HEAD"), cancellable = true)
	private void retrotweaks$onlyUnloadLoaded(int x, int z, CallbackInfo ci) {
		if (!this.chunksByPos.containsKey(net.minecraft.util.math.ChunkPos.hashCode(x, z))) {
			ci.cancel();
		}
	}

	@Inject(method = "isLoaded", at = @At("HEAD"), cancellable = true)
	private void retrotweaks$keepLoadedAhead(int x, int z, CallbackInfo ci) {
		if (Config.SYSTEM.chunkLoadAhead && this.retrotweaks$loadAhead.keep(this.world, x, z)) {
			ci.cancel();
		}
	}

	/**
	 * "Server Chunk Queue" first, on the chunk budget: the chunks players are waiting for. "Chunk Load-Ahead"
	 * only once none are waiting. Chunks loaded ahead that no player ever came near are handed back to
	 * vanilla's unload queue.
	 */
	@Inject(method = "tick", at = @At("HEAD"))
	private void retrotweaks$loadAhead(CallbackInfoReturnable<Boolean> cir) {
		this.retrotweaks$unloads = 0;
		if (this.retrotweaks$chunkQueue().size() > 0) {
			this.retrotweaks$chunkQueue().work(this.retrotweaks$pregen(), System.nanoTime() + Config.SYSTEM.chunkBudget * 1_000_000L, false);
			if (ServerChunkQueue.enabled()) {
				this.retrotweaks$unloadDeadline = System.nanoTime() + UNLOAD_NANOS;
				return;
			}
		}
		if (Config.SYSTEM.chunkLoadAhead) {
			this.retrotweaks$loadAhead.tick(this.world, (ChunkSource) (Object) this, this.retrotweaks$pregen, Config.SYSTEM.chunkBudget, this::isLoaded);
		}
		this.retrotweaks$unloadDeadline = System.nanoTime() + UNLOAD_NANOS;
	}

	// ------------------------------------------------------------------ Server Chunk Queue

	@Shadow private ChunkSource generator;
	@Shadow private net.minecraft.world.chunk.storage.ChunkStorage storage;

	/** Made on first use: field initializers run before the constructor has set the world. */
	@Unique private ServerChunkQueue retrotweaks$queue;

	/** Time the tick may spend saving chunks it unloads; vanilla saves up to 100 a tick, whatever that takes. */
	@Unique private static final long UNLOAD_NANOS = 5_000_000L;
	@Unique private long retrotweaks$unloadDeadline = Long.MAX_VALUE;
	@Unique private int retrotweaks$unloads;

	@Override
	public ServerChunkQueue retrotweaks$chunkQueue() {
		if (this.retrotweaks$queue == null) {
			java.util.function.BiPredicate<Integer, Integer> saved = null;
			if (this.storage instanceof net.minecraft.world.chunk.storage.RegionChunkStorage) {
				java.io.File dir = ((com.periut.retrotweaks.mixin.world.RegionChunkStorageAccessor) this.storage).retrotweaks$getDir();
				saved = (x, z) -> net.minecraft.world.chunk.storage.RegionIo.getRegionFile(dir, x, z).hasChunkData(x & 31, z & 31);
			}
			this.retrotweaks$queue = new ServerChunkQueue(this.world, (ChunkSource) (Object) this, saved);
		}
		return this.retrotweaks$queue;
	}

	@Override
	public boolean retrotweaks$queueSlice() {
		return this.retrotweaks$chunkQueue().size() > 0 && this.retrotweaks$chunkQueue().work(this.retrotweaks$pregen(), 0L, true) > 0;
	}

	/** The pregen instance, made early so waiting chunks can be handed to it before the first generation. */
	@Unique
	private ChunkPregen retrotweaks$pregen() {
		if (!Config.SYSTEM.threadedWorldGen) {
			return null;
		}
		if (this.retrotweaks$pregen == null && this.generator != null) {
			this.retrotweaks$pregen = ChunkPregen.create(this.world, this.generator);
		}
		return this.retrotweaks$pregen;
	}

	@Inject(method = "loadChunk", at = @At("RETURN"))
	private void retrotweaks$releaseWaiting(int x, int z, CallbackInfoReturnable<Chunk> cir) {
		this.retrotweaks$chunkQueue().loaded(x, z);
	}

	/**
	 * The unload loop asks this once per chunk, up to 100 a tick, and saves each one. Past the budget it
	 * is told the set is empty; the rest are saved on later ticks. At least one goes every tick.
	 */
	@WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Ljava/util/Set;isEmpty()Z", remap = false))
	private boolean retrotweaks$budgetUnloads(java.util.Set<?> set, Operation<Boolean> original) {
		if (ServerChunkQueue.enabled() && this.retrotweaks$unloads++ > 0 && System.nanoTime() >= this.retrotweaks$unloadDeadline) {
			return true;
		}
		return original.call(set);
	}
}
