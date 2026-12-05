package com.periut.retroapi.storage;

import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.ornithemc.osl.core.api.util.NamespacedIdentifier;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import com.periut.retroapi.register.block.RetroDisguises;
import com.periut.retroapi.world.RetroWorlds;
import java.util.Collections;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Auxiliary data attached to a block <em>position</em>: one 32-bit value per position per registered
 * {@link RetroBlockDataType}, persisted in the region sidecar, carried on the chunk packet, and pushed
 * to clients when it changes.
 *
 * <p>The third storage tier RetroAPI offers a block, for when the first two run out:
 *
 * <ul>
 *   <li><b>State</b> ({@link com.periut.retroapi.state.RetroStates}) is 12 bits total - too few to
 *       also hold e.g. a block reference, which alone needs 16.</li>
 *   <li><b>A block entity</b> holds anything, but b1.7.3 walks every loaded block entity every tick,
 *       which is ruinous for the tens of thousands of blocks a decoration mod places.</li>
 * </ul>
 *
 * <p>So: sparse maps on the chunk, one entry per position that actually carries data, no per-tick cost,
 * and the same save/sync plumbing the extended block ids ride.
 *
 * <pre>{@code
 * // once, at registration time (both sides)
 * public static final RetroBlockDataType CAMO = RetroBlockData.registerBlockRef(id("camo"));
 *
 * // when the player clads the block
 * RetroBlockData.set(world, x, y, z, CAMO, RetroBlockData.encodeBlockRef(Block.GLASS.id, 0));
 *
 * // at render time
 * int camo = RetroBlockData.get(world, x, y, z, CAMO);
 * int blockId = RetroBlockData.blockRefId(camo);
 * }</pre>
 *
 * <h2>Lifetime</h2>
 * A position's data is dropped when the block at that position changes, so a value can never be
 * inherited by whatever is placed there next. Reading a position that has no value gives {@code 0},
 * which is therefore the "unset" value for every type - use {@link #has} when zero is meaningful.
 *
 * <h2>Sides</h2>
 * Register the type on both sides (a plain static field in common init is enough - the call touches no
 * world state). {@link #set} must be called with a server-side (or singleplayer) world; on a dedicated
 * server it also sends the change to every player tracking the position. Reads work anywhere, including
 * from the chunk-render thread's {@code WorldRegion} view.
 */
public final class RetroBlockData {

	private static final Map<String, RetroBlockDataType> TYPES = new LinkedHashMap<>();

	private RetroBlockData() {}

	// --- registration -------------------------------------------------------------------------

	/**
	 * Registers a raw 32-bit data type. The value is stored verbatim; it means whatever the mod says.
	 * Use {@link #registerBlockRef} instead for anything that identifies a block, so it survives a
	 * change in the installed mod set.
	 */
	public static RetroBlockDataType register(NamespacedIdentifier id) {
		return register(id, false);
	}

	/**
	 * Registers a block-reference data type: values are {@code blockId | meta << 12}
	 * ({@link #encodeBlockRef}), saved through a per-chunk string-id palette so a stored reference
	 * still names the same block after mods are added, removed or reordered.
	 */
	public static RetroBlockDataType registerBlockRef(NamespacedIdentifier id) {
		return register(id, true);
	}

	private static synchronized RetroBlockDataType register(NamespacedIdentifier id, boolean blockRef) {
		String key = id.toString();
		RetroBlockDataType existing = TYPES.get(key);
		if (existing != null) {
			if (existing.isBlockRef() != blockRef) {
				throw new IllegalArgumentException("Block data type " + key
					+ " is already registered as " + (existing.isBlockRef() ? "a block ref" : "raw")
					+ "; the two forms are stored differently and cannot share a key");
			}
			return existing;
		}
		RetroBlockDataType type = new RetroBlockDataType(id, blockRef);
		TYPES.put(key, type);
		return type;
	}

	/** The registered type for a storage key, or null. Used by the sidecar to know how to save a section. */
	public static RetroBlockDataType byKey(String key) {
		return TYPES.get(key);
	}

	/** Every registered type, in registration order. */
	public static Collection<RetroBlockDataType> types() {
		return Collections.unmodifiableCollection(TYPES.values());
	}

	// --- block references ---------------------------------------------------------------------

	/** Packs a block id (0-4095) and metadata (0-15) into one block-reference value. */
	public static int encodeBlockRef(int blockId, int meta) {
		return (blockId & 0xFFF) | ((meta & 0xF) << 12);
	}

	/** The block id half of a block-reference value. */
	public static int blockRefId(int value) {
		return value & 0xFFF;
	}

	/** The metadata half of a block-reference value. */
	public static int blockRefMeta(int value) {
		return (value >> 12) & 0xF;
	}

	// --- read / write -------------------------------------------------------------------------

	/** The value at a position, or {@code 0} when none is stored. Safe on any {@link BlockView}. */
	public static int get(BlockView world, int x, int y, int z, RetroBlockDataType type) {
		ChunkExtendedBlocks extended = extendedAt(world, x, z);
		if (extended == null) {
			return 0;
		}
		return extended.getData(type.getKey(), ChunkExtendedBlocks.toIndex(x & 15, y, z & 15));
	}

	/** True when a value is actually stored here, as opposed to {@link #get} returning the default 0. */
	public static boolean has(BlockView world, int x, int y, int z, RetroBlockDataType type) {
		ChunkExtendedBlocks extended = extendedAt(world, x, z);
		if (extended == null) {
			return false;
		}
		return extended.hasData(type.getKey(), ChunkExtendedBlocks.toIndex(x & 15, y, z & 15));
	}

	/**
	 * Stores a value at a position and re-renders it. Passing {@code 0} clears the entry (see
	 * {@link #clear}). On a dedicated server the change is also sent to the players tracking the
	 * position; in singleplayer the client already holds the chunk this wrote to.
	 */
	public static void set(World world, int x, int y, int z, RetroBlockDataType type, int value) {
		ChunkExtendedBlocks extended = extendedAt(world, x, z);
		if (extended == null) {
			return;
		}
		extended.setData(type.getKey(), ChunkExtendedBlocks.toIndex(x & 15, y, z & 15), value);
		Chunk chunk = world.getChunk(x >> 4, z >> 4);
		if (chunk != null) {
			chunk.dirty = true;
		}
		world.setBlockDirty(x, y, z);

		if (!world.isRemote
			&& FabricLoader.getInstance().getEnvironmentType() == EnvType.SERVER) {
			BlockDataSyncServer.send(world, x, y, z, type, value);
		}
	}

	/** Removes the value at a position. Equivalent to {@code set(..., 0)}. */
	public static void clear(World world, int x, int y, int z, RetroBlockDataType type) {
		set(world, x, y, z, type, 0);
	}

	/** Internal: applies a value received from the server, without echoing it back. */
	public static void applySynced(World world, int x, int y, int z, String key, int value) {
		ChunkExtendedBlocks extended = extendedAt(world, x, z);
		if (extended == null) {
			return;
		}
		extended.setData(key, ChunkExtendedBlocks.toIndex(x & 15, y, z & 15), value);
		world.setBlocksDirty(x, y, z, x, y, z);
	}

	/**
	 * Drops a position's data because the block there is being replaced, and records what it was wearing
	 * on the way out. Call from wherever a chunk actually writes a block, BEFORE the write: this reads the
	 * id that is still standing to decide whether anything is changing at all.
	 *
	 * <p>Only a change of block <em>id</em> counts. Metadata and state changes (a door opening, a crop
	 * growing) keep their data.
	 *
	 * <p>Both write routes must end up here - beta's {@code Chunk.setBlock} and StationAPI's
	 * {@code FlattenedChunk.setBlockState} (which does not call the former) - or a block placed where a
	 * clad one was comes up wearing the dead block's cladding.
	 *
	 * @param localX chunk-local x (0-15), {@code localZ} likewise
	 */
	public static void onBlockChanged(Chunk chunk, int localX, int y, int localZ, int newBlockId) {
		ChunkExtendedBlocks extended = ((ExtendedBlocksAccess) chunk).retroapi$getExtendedBlocks();
		if (!extended.hasAnyData()) {
			return;
		}
		if (chunk.getBlockId(localX, y, localZ) == newBlockId) {
			return;
		}
		// The break sound and particles come from a world event that arrives after the block is gone;
		// record what it was wearing while it is still here. See RetroDisguises.
		if (chunk.world != null) {
			RetroDisguises.remember(chunk.world,
				chunk.x * 16 + localX, y, chunk.z * 16 + localZ);
		}
		extended.removeAllData(ChunkExtendedBlocks.toIndex(localX, y, localZ));
	}

	private static ChunkExtendedBlocks extendedAt(BlockView view, int x, int z) {
		// Chunk rendering hands the renderer a WorldRegion wrapper rather than the World; unwrap so
		// reads keep working there (as RetroStates does).
		World world = RetroWorlds.unwrap(view);
		if (world == null) {
			return null;
		}
		Chunk chunk = world.getChunk(x >> 4, z >> 4);
		if (chunk == null) {
			return null;
		}
		return ((ExtendedBlocksAccess) chunk).retroapi$getExtendedBlocks();
	}
}
