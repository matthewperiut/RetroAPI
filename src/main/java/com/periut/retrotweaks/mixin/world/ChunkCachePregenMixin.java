package com.periut.retrotweaks.mixin.world;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.periut.retrotweaks.config.Config;
import com.periut.retrotweaks.feature.threading.ChunkPregen;
import com.periut.retrotweaks.feature.threading.ChunkLoadAhead;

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
public class ChunkCachePregenMixin {

	@Shadow private World world;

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

	/** "Chunk Load-Ahead". Singleplayer never unloads a chunk, so there is nothing to release. */
	@Inject(method = "tick", at = @At("HEAD"))
	private void retrotweaks$loadAhead(CallbackInfoReturnable<Boolean> cir) {
		if (Config.SYSTEM.chunkLoadAhead) {
			this.retrotweaks$loadAhead.tick(this.world, (ChunkSource) (Object) this, this.retrotweaks$pregen, Config.SYSTEM.chunkBudget, (x, z) -> { });
		}
	}
}
