package com.periut.retroapi.mixin.client.render;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.chunk.ChunkBuilder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The render-section grid, for {@link UnloadedChunkMeshMixin}. */
@Environment(EnvType.CLIENT)
@Mixin(WorldRenderer.class)
public interface WorldRendererGridAccessor {
	@Accessor("chunks") ChunkBuilder[] retroapi$getSections();
	@Accessor("chunkCountX") int retroapi$getCountX();
	@Accessor("chunkCountY") int retroapi$getCountY();
	@Accessor("chunkCountZ") int retroapi$getCountZ();
}
