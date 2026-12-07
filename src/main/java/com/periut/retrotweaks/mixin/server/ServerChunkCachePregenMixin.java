package com.periut.retrotweaks.mixin.server;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.periut.retrotweaks.config.Config;
import com.periut.retrotweaks.feature.threading.ChunkPregen;
import com.periut.retrotweaks.feature.threading.ChunkLoadAhead;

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

/** Dedicated server twin of {@code ChunkCachePregenMixin}; see there. */
@Mixin(ServerChunkCache.class)
public class ServerChunkCachePregenMixin {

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

	@Inject(method = "isLoaded", at = @At("HEAD"), cancellable = true)
	private void retrotweaks$keepLoadedAhead(int x, int z, CallbackInfo ci) {
		if (Config.SYSTEM.chunkLoadAhead && this.retrotweaks$loadAhead.keep(this.world, x, z)) {
			ci.cancel();
		}
	}

	/** "Chunk Load-Ahead". Chunks loaded ahead that no player ever came near are handed back to vanilla's unload queue. */
	@Inject(method = "tick", at = @At("HEAD"))
	private void retrotweaks$loadAhead(CallbackInfoReturnable<Boolean> cir) {
		if (Config.SYSTEM.chunkLoadAhead) {
			this.retrotweaks$loadAhead.tick(this.world, (ChunkSource) (Object) this, this.retrotweaks$pregen, Config.SYSTEM.chunkBudget, this::isLoaded);
		}
	}
}
