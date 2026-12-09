package com.periut.retrotweaks.mixin.world;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.periut.retrotweaks.config.Config;
import com.periut.retrotweaks.feature.profiler.FrameProfiler;
import com.periut.retroapi.world.RetroWorlds;
import com.periut.retrotweaks.feature.threading.ChunkLoadAhead;
import com.periut.retrotweaks.feature.threading.ChunkPregen;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import net.minecraft.util.math.ChunkPos;
import com.periut.retrotweaks.feature.threading.TickParts;

import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkCache;
import net.minecraft.world.chunk.ChunkSource;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Singleplayer: lets a chunk that has to be generated come from {@link ChunkPregen} when its terrain is
 * already built, and queues its neighbours. {@code ServerChunkCachePregenMixin} is the same for a server.
 */
@Mixin(ChunkCache.class)
public class ChunkCachePregenMixin implements TickParts.LoadAhead {

	@Shadow private World world;

	@Unique private ChunkPregen retrotweaks$pregen;

	@WrapOperation(method = "loadChunk", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/chunk/ChunkSource;getChunk(II)Lnet/minecraft/world/chunk/Chunk;"))
	private Chunk retrotweaks$pregen(ChunkSource generator, int x, int z, Operation<Chunk> original) {
		if (!Config.SYSTEM.threadedWorldGen) {
			this.retrotweaks$pregen = null;
			FrameProfiler.begin(FrameProfiler.Section.TERRAIN);
			try {
				return original.call(generator, x, z);
			} finally {
				FrameProfiler.end(FrameProfiler.Section.TERRAIN);
			}
		}
		if (this.retrotweaks$pregen == null) {
			this.retrotweaks$pregen = ChunkPregen.create(this.world, generator);
		}
		FrameProfiler.begin(FrameProfiler.Section.TERRAIN);
		Chunk chunk = this.retrotweaks$pregen.take(x, z);
		if (chunk == null) {
			chunk = original.call(generator, x, z);
		}
		FrameProfiler.end(FrameProfiler.Section.TERRAIN);
		this.retrotweaks$pregen.ahead((ChunkSource) (Object) this, x, z);
		return chunk;
	}

	@Unique private final ChunkLoadAhead retrotweaks$loadAhead = new ChunkLoadAhead();

	/** "Chunk Load-Ahead". Singleplayer never unloads a chunk, so there is nothing to release. */
	@Inject(method = "tick", at = @At("HEAD"))
	private void retrotweaks$loadAhead(CallbackInfoReturnable<Boolean> cir) {
		// Frames between ticks did the loading (see below): the tick itself stays light. Without such
		// frames, at low frame rates, it is done here on the budget.
		if (Config.SYSTEM.chunkLoadAhead && !this.retrotweaks$framePaced) {
			this.retrotweaks$loadAhead.tick(this.world, (ChunkSource) (Object) this, this.retrotweaks$pregen, Config.SYSTEM.chunkBudget, (x, z) -> { });
		}
		this.retrotweaks$framePaced = false;
	}

	@Unique private boolean retrotweaks$framePaced;

	@Shadow private Set<Integer> chunksToUnload;
	@Shadow private List<Chunk> chunks;
	@Unique private int retrotweaks$unloadCursor;

	/**
	 * "Unload Far Chunks". Singleplayer never unloads anything: memory grows with every chunk visited
	 * until the game is closed. This marks chunks well outside the view distance for the unloading
	 * vanilla's own {@code tick} already does (save, drop entities and block entities), a few a tick so
	 * the saves stay small, and leaves alone any chunk a chunk loader asks to keep.
	 */
	@Inject(method = "tick", at = @At("HEAD"))
	private void retrotweaks$unloadFar(CallbackInfoReturnable<Boolean> cir) {
		int loaded = this.chunks.size();
		if (!Config.SYSTEM.unloadFarChunks || this.world.isRemote || this.world.players.isEmpty() || loaded == 0) {
			return;
		}
		int limit = ChunkLoadAhead.unloadDistance();
		int side = 2 * limit + 1;
		// One a tick keeps pace with walking. A fast flight loads sixty chunks a second, so the budget
		// grows with how far the count is over what the view needs: the trail cannot outrun it.
		int budget = 1 + Math.max(0, loaded - side * side) / 128;
		// ponytail: 256 looked at per tick, so a full sweep of 10,000 chunks takes two seconds. Sort by
		// distance if memory ever needs to come down faster than that.
		for (int looked = 0; looked < 256 && budget > 0; looked++) {
			this.retrotweaks$unloadCursor = (this.retrotweaks$unloadCursor + 1) % loaded;
			Chunk chunk = this.chunks.get(this.retrotweaks$unloadCursor);
			if (ChunkLoadAhead.distance(this.world, chunk.x, chunk.z) > limit
					&& !RetroWorlds.keepsChunkLoaded(this.world, chunk.x, chunk.z)
					&& this.chunksToUnload.add(ChunkPos.hashCode(chunk.x, chunk.z))) {
				budget--;
			}
		}
	}

	/**
	 * The other half of "Unload Far Chunks". Unloading only marks a chunk's block entities removed; they
	 * stay in the world's list until its block-entity tick drops them, and that tick asks the world for
	 * their chunk to clear the position. A server answers with an empty chunk for one that is not loaded.
	 * Singleplayer's cache instead loads it straight back from disk, and the clear then removes the block
	 * entities the reload just read: the chunk stays loaded with chests, furnaces and the rest stripped of
	 * their block entity (and is saved that way). The first thing to replace one of those chests, a dungeon
	 * decorating next door, crashes in {@code ChestBlock.onBreak}. Dropping them from the list here, as the
	 * tick would have, means the tick never goes back for the chunk. Vanilla singleplayer never unloads.
	 */
	@WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/chunk/Chunk;unload()V"))
	private void retrotweaks$dropUnloadedBlockEntities(Chunk chunk, Operation<Void> original) {
		original.call(chunk);
		if (!chunk.blockEntities.isEmpty()) {
			Set<Object> gone = Collections.newSetFromMap(new IdentityHashMap<>());
			gone.addAll(chunk.blockEntities.values());
			this.world.blockEntities.removeIf(gone::contains);
		}
	}

	@Override
	public void retrotweaks$loadAheadFrame() {
		this.retrotweaks$framePaced = true;
		// Budget 0: one chunk. A frame with no tick in it has room for one and no more.
		this.retrotweaks$loadAhead.tick(this.world, (ChunkSource) (Object) this, this.retrotweaks$pregen, 0, (x, z) -> { });
	}
}
