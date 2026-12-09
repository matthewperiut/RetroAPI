package com.periut.retroapi.mixin.client.render;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.render.chunk.ChunkBuilder;
import net.minecraft.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Multiplayer: when the server unloads a chunk, drop that column's terrain meshes at once.
 *
 * <p>Vanilla only marks the column dirty, so what the player sees stays until the section is rebuilt
 * (as empty). Rebuilds go nearest first, and with a render distance beyond the server's view distance
 * the grid is full of dirty sections nearer than those, so terrain the client no longer has stayed on
 * screen behind the player for tens of seconds. Singleplayer never unloads a chunk inside the grid.
 * {@code reset()} is what the grid does to a section it moves, and is exactly what an empty rebuild
 * shows; the section stays dirty and is rebuilt as usual.
 */
@Environment(EnvType.CLIENT)
@Mixin(ClientWorld.class)
public class UnloadedChunkMeshMixin {

	@Inject(method = "updateChunk", at = @At("TAIL"))
	private void retroapi$dropUnloadedMeshes(int chunkX, int chunkZ, boolean load, CallbackInfo ci) {
		if (load) {
			return;
		}
		Minecraft minecraft = (Minecraft) FabricLoader.getInstance().getGameInstance();
		if (minecraft == null || minecraft.world != (Object) this || minecraft.worldRenderer == null) {
			return;
		}
		WorldRendererGridAccessor grid = (WorldRendererGridAccessor) minecraft.worldRenderer;
		ChunkBuilder[] sections = grid.retroapi$getSections();
		int countX = grid.retroapi$getCountX(), countY = grid.retroapi$getCountY(), countZ = grid.retroapi$getCountZ();
		if (sections == null || countX <= 0 || countZ <= 0) {
			return;
		}
		// Same slot arithmetic as WorldRenderer.markDirty; a slot may hold another column, so check.
		int slotX = Math.floorMod(chunkX, countX);
		int slotZ = Math.floorMod(chunkZ, countZ);
		for (int y = 0; y < countY; y++) {
			int index = (slotZ * countY + y) * countX + slotX;
			ChunkBuilder section = index < sections.length ? sections[index] : null;
			if (section != null && section.x >> 4 == chunkX && section.z >> 4 == chunkZ) {
				section.reset();
			}
		}
	}
}
