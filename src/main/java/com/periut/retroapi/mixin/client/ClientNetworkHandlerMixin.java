package com.periut.retroapi.mixin.client;

import com.llamalad7.mixinextras.sugar.Local;
import com.periut.retroapi.component.ComponentWire;
import com.periut.retroapi.component.SpawnComponentCarrier;
import com.periut.retroapi.network.BlocksUpdatePacketAccess;
import com.periut.retroapi.storage.ChunkExtendedBlocks;
import com.periut.retroapi.storage.ExtendedBlocksAccess;
import net.minecraft.client.network.ClientNetworkHandler;
import net.minecraft.entity.ItemEntity;
import net.minecraft.network.packet.s2c.play.ChunkDataS2CPacket;
import net.minecraft.network.packet.s2c.play.ChunkDeltaUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.ItemEntitySpawnS2CPacket;
import net.minecraft.world.ClientWorld;
import net.minecraft.world.chunk.Chunk;
import com.periut.retroapi.network.WorldChunkPacketAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientNetworkHandler.class)
public class ClientNetworkHandlerMixin {

	@Shadow private ClientWorld world;

	/**
	 * Applies the dropped item's component blob (carried by the spawn packet, see
	 * ItemEntitySpawnComponentMixin) to the ItemEntity the handler just built, so component-driven
	 * textures render correctly on the ground.
	 */
	@Inject(method = "onItemEntitySpawn", at = @At("TAIL"))
	private void retroapi$applyDroppedItemComponents(ItemEntitySpawnS2CPacket packet, CallbackInfo ci,
			@Local ItemEntity entity) {
		ComponentWire.applyBlob(entity.stack, ((SpawnComponentCarrier) packet).retroapi$spawnComponents());
	}

	@Inject(method = "onChunkDeltaUpdate", at = @At("HEAD"), cancellable = true)
	private void retroapi$handleBlocksUpdate(ChunkDeltaUpdateS2CPacket packet, CallbackInfo ci) {
		short[] fullBlockIds = ((BlocksUpdatePacketAccess) packet).retroapi$getFullBlockIds();
		if (fullBlockIds == null) return; // fallback to vanilla if no extended data

		Chunk chunk = world.getChunk(packet.x, packet.z);
		int baseX = packet.x * 16;
		int baseZ = packet.z * 16;

		for (int i = 0; i < packet.size; i++) {
			short pos = packet.positions[i];
			int localX = pos >> 12 & 15;
			int localZ = pos >> 8 & 15;
			int y = pos & 255;
			int blockId = fullBlockIds[i] & 0xFFFF;
			int meta = packet.blockMetadata[i];

			chunk.setBlock(localX, y, localZ, blockId, meta);
			world.clearBlockResets(
				localX + baseX, y, localZ + baseZ,
				localX + baseX, y, localZ + baseZ
			);
			world.setBlocksDirty(
				localX + baseX, y, localZ + baseZ,
				localX + baseX, y, localZ + baseZ
			);
		}

		ci.cancel();
	}

	@Inject(method = "handleChunkData", at = @At("RETURN"))
	private void retroapi$afterHandleWorldChunk(ChunkDataS2CPacket packet, CallbackInfo ci) {
		WorldChunkPacketAccess access = (WorldChunkPacketAccess) packet;
		int[] xPositions = access.retroapi$getXmetaPositions();
		java.util.Map<String, java.util.Map<Integer, Integer>> blockData = access.retroapi$getBlockData();
		if (access.retroapi$getExtCount() == 0 && xPositions == null && blockData == null) return;

		int chunkX = packet.x >> 4;
		int chunkZ = packet.z >> 4;
		Chunk chunk = world.getChunk(chunkX, chunkZ);
		if (chunk == null) return;

		ChunkExtendedBlocks extended = ((ExtendedBlocksAccess) chunk).retroapi$getExtendedBlocks();
		int[] indices = access.retroapi$getExtIndices();
		int[] blockIds = access.retroapi$getExtBlockIds();
		int[] meta = access.retroapi$getExtMeta();

		for (int i = 0; i < access.retroapi$getExtCount(); i++) {
			extended.set(indices[i], blockIds[i], meta[i]);
		}

		// Secondary meta (state index bits 4-11) rides the same packet.
		if (xPositions != null) {
			int[] xValues = access.retroapi$getXmetaValues();
			for (int i = 0; i < xPositions.length; i++) {
				extended.setXmeta(xPositions[i], xValues[i]);
			}
		}

		// Auxiliary per-position data (RetroBlockData) rides the same packet.
		if (blockData != null) {
			for (java.util.Map.Entry<String, java.util.Map<Integer, Integer>> section : blockData.entrySet()) {
				String key = section.getKey();
				for (java.util.Map.Entry<Integer, Integer> entry : section.getValue().entrySet()) {
					extended.setData(key, entry.getKey(), entry.getValue());
				}
			}
		}

		// Fix the heightmap now that extended blocks are loaded - but ONLY the heightmap. The full
		// populateHeightMap rewrites sky light from the air-masked raw arrays, clobbering the
		// authoritative light the server sent (blocks flash bright in dark spaces).
		chunk.populateHeightMapOnly();

		// Re-render the chunk
		int baseX = chunkX * 16;
		int baseZ = chunkZ * 16;
		world.setBlocksDirty(baseX, 0, baseZ, baseX + 15, 127, baseZ + 15);
	}
}
