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
import java.util.Map;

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
		Map<String, Map<Integer, Integer>> blockData = access.retroapi$getBlockData();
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
			for (Map.Entry<String, Map<Integer, Integer>> section : blockData.entrySet()) {
				String key = section.getKey();
				for (Map.Entry<Integer, Integer> entry : section.getValue().entrySet()) {
					extended.setData(key, entry.getKey(), entry.getValue());
				}
			}
		}

		// Fix the heightmap now that extended blocks are loaded - but ONLY the heightmap. The full
		// populateHeightMap rewrites sky light from the air-masked raw arrays, clobbering the
		// authoritative light the server sent (blocks flash bright in dark spaces).
		chunk.populateHeightMapOnly();

		// Re-render what the packet covers (the whole column for a full chunk), as vanilla does. Not the
		// whole column for a region update: in a chunk holding modded blocks that put ~80 sections up
		// for re-meshing on every 10+-block change (a quarry dig plus its light), which the renderer
		// spreads over many frames, so a dug block's section and its neighbour's swapped in apart.
		world.setBlocksDirty(packet.x, packet.y, packet.z,
			packet.x + packet.sizeX - 1, packet.y + packet.sizeY - 1, packet.z + packet.sizeZ - 1);
	}
}
