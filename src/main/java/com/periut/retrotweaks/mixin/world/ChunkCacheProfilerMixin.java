package com.periut.retrotweaks.mixin.world;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.periut.retrotweaks.feature.profiler.FrameProfiler;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkCache;
import net.minecraft.world.chunk.ChunkSource;
import org.spongepowered.asm.mixin.Mixin;

/** Timing for "Hitch Log"; see {@link FrameProfiler}. */
@Mixin(ChunkCache.class)
public class ChunkCacheProfilerMixin {


	@WrapMethod(method = "loadChunk(II)Lnet/minecraft/world/chunk/Chunk;")
	private Chunk retrotweaks$timeCHUNK_LOAD(int x, int z, Operation<Chunk> original) {
		FrameProfiler.begin(FrameProfiler.Section.CHUNK_LOAD);
		try {
			return original.call(x, z);
		} finally {
			FrameProfiler.end(FrameProfiler.Section.CHUNK_LOAD);
		}
	}

	@WrapMethod(method = "loadChunkFromStorage")
	private Chunk retrotweaks$timeDISK_READ(int x, int z, Operation<Chunk> original) {
		FrameProfiler.begin(FrameProfiler.Section.DISK_READ);
		try {
			return original.call(x, z);
		} finally {
			FrameProfiler.end(FrameProfiler.Section.DISK_READ);
		}
	}

	@WrapMethod(method = "decorate")
	private void retrotweaks$timeDECORATE(ChunkSource source, int x, int z, Operation<Void> original) {
		FrameProfiler.begin(FrameProfiler.Section.DECORATE);
		try {
			original.call(source, x, z);
		} finally {
			FrameProfiler.end(FrameProfiler.Section.DECORATE);
		}
	}
}
