package com.periut.retroapi.mixin.storage;

import com.periut.retroapi.storage.ChunkExtendedBlocks;
import com.periut.retroapi.storage.ExtendedBlocksAccess;
import net.minecraft.block.Block;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Random;
import java.util.Set;

@Mixin(World.class)
public abstract class WorldMixin {

	@Shadow
	public Random random;

	@Shadow
	private Set<ChunkPos> activeChunks;

	@Shadow
	public abstract Chunk getChunk(int chunkX, int chunkZ);


	// Vanilla masks the block id with 255 before indexing Block.UPDATE_CLIENTS in setBlockMeta;
	// widen so extended ids (up to RetroIds.BLOCK_ID_CAPACITY - 1 = 31999) aren't truncated. The
	// indexed array is grown to BLOCK_ID_CAPACITY by BlockArrayExpandMixin, and valid ids stay
	// below 0xFFFF so this mask never truncates a real id nor over-indexes the array.
	@ModifyConstant(method = "setBlockMeta(IIII)V", constant = @Constant(intValue = 255))
	private int retroapi$widenUpdateClientsIndex(int original) {
		return 0xFFFF;
	}

	// Vanilla saves level.dat (where AlphaWorldStorageMixin writes the sidecars) BEFORE the chunk
	// pass, and each chunk save only updates the in-memory sidecar. Without this, the chunks saved by
	// the LAST save of a session (save-and-quit, closing the game, save-all then a hard stop) never
	// reach disk and their modded blocks vanish on reload. saveAll is a no-op when nothing is dirty.
	@Inject(method = "saveWithLoadingDisplay", at = @At("TAIL"))
	private void retroapi$saveSidecarsAfterChunks(CallbackInfo ci) {
		com.periut.retroapi.storage.SidecarManager.saveAll();
	}

	/** Position picker for {@link #retroapi$tickExtendedBlocks}; World.random is left alone. */
	@Unique
	private long retroapi$extTickSeed = new Random().nextLong();

	/**
	 * Random ticks for blocks with ids above 255, which live in the sidecar map with a 0 in the chunk's
	 * byte array, so vanilla's loop never sees them.
	 *
	 * <p>Same scheme as vanilla's own loop: 80 uniformly picked positions out of the chunk's 32768 (scaled
	 * by the randomTickSpeed rule, like vanilla's), and a pick that lands on a random-ticking extended
	 * block ticks it. Each position is ticked 80/32768 times a tick on average, the rate vanilla gives its
	 * own blocks and the rate the old per-block roll gave. A chunk with no random-ticking extended block
	 * (nearly all of them) is skipped on a cached count. The old loop walked every extended block of
	 * every active chunk each tick, with a snapshot of each chunk's map: a modded world keeps several
	 * hundred of them (ores, mostly) per chunk, and that walk took 40% of a loaded Tekkit server's tick.
	 *
	 * <p>Nothing iterates the extended-block maps here, so ticking inside the loop is safe (the old
	 * two-phase collect-then-tick was there to dodge a ConcurrentModificationException on those maps).
	 * Like vanilla, the walk is over {@code activeChunks}, which onTick does not change.
	 */
	@Inject(method = "manageChunkUpdatesAndEvents", at = @At("TAIL"))
	private void retroapi$tickExtendedBlocks(CallbackInfo ci) {
		World self = (World) (Object) this;
		boolean[] randomTick = Block.BLOCKS_RANDOM_TICK;
		Block[] blocks = Block.BLOCKS;
		int picks = ((com.periut.retroapi.world.RandomTicks.PerChunk) this).retroapi$randomTicksPerChunk();
		long seed = this.retroapi$extTickSeed;
		for (ChunkPos pos : activeChunks) {
			Chunk chunk = getChunk(pos.x, pos.z);
			if (chunk == null) continue;

			ChunkExtendedBlocks ext = ((ExtendedBlocksAccess) chunk).retroapi$getExtendedBlocks();
			// skips nearly every chunk: most hold ores and machines, few hold anything that ticks randomly
			if (ext.randomTickingCount(randomTick) == 0) continue;

			for (int s = 0; s < picks; s++) {
				seed = seed * 6364136223846793005L + 1442695040888963407L;
				// the top 15 bits: a uniform position, b1.7.3 layout x << 11 | z << 7 | y
				int index = (int) (seed >>> 49);
				if (!ext.hasEntry(index)) continue;
				int blockId = ext.getBlockId(index);
				if (blockId <= 0 || blockId >= randomTick.length || !randomTick[blockId]) continue;
				Block block = blocks[blockId];
				if (block != null) {
					block.onTick(self, pos.x * 16 + ChunkExtendedBlocks.indexToX(index), ChunkExtendedBlocks.indexToY(index),
						pos.z * 16 + ChunkExtendedBlocks.indexToZ(index), random);
				}
			}
		}
		this.retroapi$extTickSeed = seed;
	}
}
