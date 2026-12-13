package com.periut.retroapi.mixin.world;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.periut.retroapi.storage.ChunkExtendedBlocks;
import com.periut.retroapi.world.RandomTicks;
import net.minecraft.block.Block;
import net.minecraft.world.chunk.Chunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/**
 * Keeps the {@link RandomTicks.Sections} counts for a chunk. They are counted from the block array the first time
 * they are asked for, and again whenever the array object, the random-tick table or RetroAPI's id-remap
 * epoch changes. Every block change in the game goes through {@code Chunk.setBlock}, which updates them
 * in place; nothing in the pack writes the array directly once a chunk is in the world (RetroAPI's own
 * writes happen while a chunk is generated or saved, and write air over air). As a guard against a
 * writer nobody knows about, a chunk recounts every {@link #RECOUNT} queries anyway (about 30 s), so a
 * miscount can at worst delay a block's random ticks by that long.
 */
@Mixin(Chunk.class)
public abstract class ChunkTickSectionsMixin implements RandomTicks.Sections {
	@Unique private static final int RECOUNT = 600;

	@Shadow public byte[] blocks;

	@Unique private final short[] retroapi$sections = new short[8];
	@Unique private byte[] retroapi$countedArray;
	@Unique private boolean[] retroapi$countedTable;
	@Unique private int retroapi$countedEpoch;
	@Unique private int retroapi$queries;
	@Unique private int retroapi$setDepth;

	@Override
	public short[] retroapi$tickSections() {
		boolean[] table = Block.BLOCKS_RANDOM_TICK;
		int epoch = ChunkExtendedBlocks.randomTickEpoch;
		if (this.retroapi$countedArray != this.blocks || this.retroapi$countedTable != table
				|| this.retroapi$countedEpoch != epoch || ++this.retroapi$queries >= RECOUNT) {
			short[] s = this.retroapi$sections;
			java.util.Arrays.fill(s, (short) 0);
			byte[] b = this.blocks;
			for (int i = 0; i < b.length; i++) {
				if (table[b[i] & 255]) {
					s[(i >> 4) & 7]++;
				}
			}
			this.retroapi$countedArray = b;
			this.retroapi$countedTable = table;
			this.retroapi$countedEpoch = epoch;
			this.retroapi$queries = 0;
		}
		return this.retroapi$sections;
	}

	@WrapMethod(method = "setBlock(IIII)Z")
	private boolean retroapi$countSet(int x, int y, int z, int id, Operation<Boolean> original) {
		int before = this.retroapi$before(x, y, z);
		this.retroapi$setDepth++;
		try {
			return original.call(x, y, z, id);
		} finally {
			this.retroapi$setDepth--;
			this.retroapi$after(x, y, z, before);
		}
	}

	@WrapMethod(method = "setBlock(IIIII)Z")
	private boolean retroapi$countSetMeta(int x, int y, int z, int id, int meta, Operation<Boolean> original) {
		int before = this.retroapi$before(x, y, z);
		this.retroapi$setDepth++;
		try {
			return original.call(x, y, z, id, meta);
		} finally {
			this.retroapi$setDepth--;
			this.retroapi$after(x, y, z, before);
		}
	}

	/** The id at a position before a setBlock, or -1 when the counts are not kept or it is out of range. */
	@Unique
	private int retroapi$before(int x, int y, int z) {
		byte[] b = this.retroapi$countedArray;
		if (b == null || b != this.blocks || x < 0 || x > 15 || z < 0 || z > 15 || y < 0 || y > 127) {
			return -1;
		}
		return b[x << 11 | z << 7 | y] & 255;
	}

	/**
	 * Moves the count from the old id to the new one. Only the outermost setBlock counts: RetroAPI's
	 * setBlock for an extended id calls setBlock again inside, and the change the caller made is the one
	 * from before the outer call to after it.
	 */
	@Unique
	private void retroapi$after(int x, int y, int z, int before) {
		if (before < 0 || this.retroapi$setDepth != 0) {
			return;
		}
		byte[] b = this.retroapi$countedArray;
		if (b != this.blocks) {
			return; // recounted from scratch on the next query
		}
		int after = b[x << 11 | z << 7 | y] & 255;
		if (after != before) {
			boolean[] table = this.retroapi$countedTable;
			if (table[before]) this.retroapi$sections[y >> 4]--;
			if (table[after]) this.retroapi$sections[y >> 4]++;
		}
	}
}
