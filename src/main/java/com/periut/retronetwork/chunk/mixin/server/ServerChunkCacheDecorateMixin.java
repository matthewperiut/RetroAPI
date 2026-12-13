package com.periut.retronetwork.chunk.mixin.server;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.periut.retronetwork.chunk.server.ChunkSender;

import net.minecraft.server.world.chunk.ServerChunkCache;
import net.minecraft.world.ServerWorld;
import net.minecraft.world.chunk.ChunkSource;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/**
 * Brackets the generator's decoration: the chunks it writes into ({@link WorldGenWriteMixin}) that clients
 * already have go out again afterwards ({@link ChunkSender#decorateEnd}).
 */
@Mixin(ServerChunkCache.class)
public abstract class ServerChunkCacheDecorateMixin {

	@Shadow private ServerWorld world;

	@WrapMethod(method = "decorate")
	private void retronetwork$trackDecoration(ChunkSource source, int x, int z, Operation<Void> original) {
		ChunkSender.decorateStart();
		try {
			original.call(source, x, z);
		} finally {
			ChunkSender.decorateEnd(this.world);
		}
	}
}
