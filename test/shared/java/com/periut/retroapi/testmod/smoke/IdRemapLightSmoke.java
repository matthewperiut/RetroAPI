package com.periut.retroapi.testmod.smoke;

import com.periut.retroapi.registry.BlockRegistration;
import com.periut.retroapi.registry.IdAssigner;
import com.periut.retroapi.registry.IdMap;
import com.periut.retroapi.registry.ItemRegistration;
import com.periut.retroapi.registry.RetroRegistry;
import net.minecraft.block.Block;

import java.io.File;
import java.nio.file.Files;

/**
 * A world's id map that SWAPS two blocks' ids must carry each block's per-id table values (luminance,
 * block-entity flag) with it. Before the fix the second block of a swap read its "old" slot after the
 * first block had already been written there, so a lit lamp (15) and its unlit twin (0) could both end
 * up 15, or both 0.
 */
final class IdRemapLightSmoke {
	private IdRemapLightSmoke() {}

	static void run() throws Exception {
		BlockRegistration a = null, b = null;
		for (BlockRegistration reg : RetroRegistry.getBlocks()) {
			Block blk = reg.getBlock();
			if (blk.id < 0 || blk.id >= Block.BLOCKS.length || Block.BLOCKS[blk.id] != blk) continue;
			if (a == null) a = reg;
			else if (b == null) { b = reg; break; }
		}
		if (a == null || b == null) throw new IllegalStateException("need two registered blocks");
		Block ba = a.getBlock(), bb = b.getBlock();
		int idA = ba.id, idB = bb.id;
		int lumA = Block.BLOCKS_LIGHT_LUMINANCE[idA], lumB = Block.BLOCKS_LIGHT_LUMINANCE[idB];
		boolean entA = Block.BLOCKS_WITH_ENTITY[idA], entB = Block.BLOCKS_WITH_ENTITY[idB];
		Block.BLOCKS_LIGHT_LUMINANCE[idA] = 15;
		Block.BLOCKS_LIGHT_LUMINANCE[idB] = 0;
		Block.BLOCKS_WITH_ENTITY[idA] = true;
		Block.BLOCKS_WITH_ENTITY[idB] = false;
		File dir = Files.createTempDirectory("retroapi-idswap").toFile();
		try {
			apply(dir, a, idB, b, idA);
			if (ba.id != idB || bb.id != idA) throw new IllegalStateException("swap not applied: " + ba.id + "/" + bb.id);
			if (Block.BLOCKS_LIGHT_LUMINANCE[ba.id] != 15) throw new IllegalStateException("lit block lost its luminance: " + Block.BLOCKS_LIGHT_LUMINANCE[ba.id]);
			if (Block.BLOCKS_LIGHT_LUMINANCE[bb.id] != 0) throw new IllegalStateException("unlit block inherited luminance: " + Block.BLOCKS_LIGHT_LUMINANCE[bb.id]);
			if (!Block.BLOCKS_WITH_ENTITY[ba.id] || Block.BLOCKS_WITH_ENTITY[bb.id]) throw new IllegalStateException("block-entity flag did not follow the block");
			apply(dir, a, idA, b, idB);
			if (ba.id != idA || bb.id != idB) throw new IllegalStateException("swap back failed");
			if (Block.BLOCKS_LIGHT_LUMINANCE[idA] != 15 || Block.BLOCKS_LIGHT_LUMINANCE[idB] != 0) throw new IllegalStateException("luminance lost on swap back");
		} finally {
			Block.BLOCKS_LIGHT_LUMINANCE[ba.id] = lumA;
			Block.BLOCKS_LIGHT_LUMINANCE[bb.id] = lumB;
			Block.BLOCKS_WITH_ENTITY[ba.id] = entA;
			Block.BLOCKS_WITH_ENTITY[bb.id] = entB;
		}
	}

	private static void apply(File dir, BlockRegistration a, int newA, BlockRegistration b, int newB) {
		IdMap map = new IdMap();
		for (BlockRegistration reg : RetroRegistry.getBlocks()) map.putBlockId(reg.getId(), reg.getBlock().id);
		for (ItemRegistration reg : RetroRegistry.getItems()) map.putItemId(reg.getId(), reg.getItem().id);
		map.putBlockId(a.getId(), newA);
		map.putBlockId(b.getId(), newB);
		map.save(new File(dir, "retroapi/id_map.dat"));
		IdAssigner.assignIds(dir);
	}
}
