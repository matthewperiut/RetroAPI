package com.periut.retroapi.mixin.redstone;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.periut.retroapi.redstone.ChunkChangeStamp;
import com.periut.retroapi.redstone.RetroRedstone;
import net.minecraft.world.chunk.Chunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * The per-chunk change stamp behind {@link RetroRedstone}: fresh for every chunk object, and taken again after
 * every block or meta write. {@code @WrapMethod} so the stamp also follows writes that another injection (RetroAPI's
 * extended blocks) answers and cancels at the head.
 */
@Mixin(Chunk.class)
public class ChunkChangeStampMixin implements ChunkChangeStamp {
	@Unique
	private long retroapi$changeStamp = RetroRedstone.nextStamp();

	@Override
	public long retroapi$changeStamp() {
		return this.retroapi$changeStamp;
	}

	@Override
	public void retroapi$bumpChangeStamp() {
		this.retroapi$changeStamp = RetroRedstone.nextStamp();
	}

	@WrapMethod(method = "setBlock(IIIII)Z")
	private boolean retroapi$stampSetBlockMeta(int x, int y, int z, int rawId, int meta, Operation<Boolean> original) {
		try {
			return original.call(x, y, z, rawId, meta);
		} finally {
			this.retroapi$changeStamp = RetroRedstone.nextStamp();
		}
	}

	@WrapMethod(method = "setBlock(IIII)Z")
	private boolean retroapi$stampSetBlock(int x, int y, int z, int rawId, Operation<Boolean> original) {
		try {
			return original.call(x, y, z, rawId);
		} finally {
			this.retroapi$changeStamp = RetroRedstone.nextStamp();
		}
	}

	@WrapMethod(method = "setBlockMeta")
	private void retroapi$stampSetMeta(int x, int y, int z, int meta, Operation<Void> original) {
		try {
			original.call(x, y, z, meta);
		} finally {
			this.retroapi$changeStamp = RetroRedstone.nextStamp();
		}
	}
}
