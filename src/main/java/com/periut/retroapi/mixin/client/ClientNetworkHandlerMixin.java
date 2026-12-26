package com.periut.retroapi.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.periut.retroapi.network.RetroWire;
import com.periut.retroapi.registry.RetroIds;
import net.minecraft.network.packet.s2c.play.WorldEventS2CPacket;
import org.objectweb.asm.Opcodes;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.periut.retroapi.component.ComponentWire;
import com.periut.retroapi.component.SpawnComponentCarrier;
import com.periut.retroapi.network.BlocksUpdatePacketAccess;
import com.periut.retroapi.storage.ChunkExtendedBlocks;
import com.periut.retroapi.storage.ExtendedBlocksAccess;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.PistonBlockEntity;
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
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Map;

@Mixin(ClientNetworkHandler.class)
public class ClientNetworkHandlerMixin {

	@Shadow private ClientWorld world;

	/** A server without RetroAPI packs a broken block as vanilla does; everything here reads RetroAPI's packing. */
	@ModifyExpressionValue(method = "onWorldEvent", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
		target = "Lnet/minecraft/network/packet/s2c/play/WorldEventS2CPacket;data:I"))
	private int retroapi$vanillaBreakData(int data, WorldEventS2CPacket packet) {
		if (packet.eventId != 2001 || RetroWire.serverExtended()) return data;
		return (data & 0xFF) | (data >>> 8 & 0xF) << RetroIds.BREAK_EVENT_META_SHIFT;
	}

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

	/** The chunk's block entities and the id each stands on, before the packet writes over the blocks. */
	@Inject(method = "handleChunkData", at = @At("HEAD"))
	private void retroapi$beforeHandleWorldChunk(ChunkDataS2CPacket packet, CallbackInfo ci,
			@Share("blockEntityIds") LocalRef<Map<BlockEntity, Integer>> blockEntityIds) {
		Map<BlockEntity, Integer> ids = new IdentityHashMap<>();
		// A copy: RetroDragon's thread can add one meanwhile.
		for (BlockEntity be : new ArrayList<>(world.getChunk(packet.x >> 4, packet.z >> 4).blockEntities.values())) {
			ids.put(be, world.getBlockId(be.x, be.y, be.z));
		}
		blockEntityIds.set(ids);
	}

	@Inject(method = "handleChunkData", at = @At("RETURN"))
	private void retroapi$afterHandleWorldChunk(ChunkDataS2CPacket packet, CallbackInfo ci,
			@Share("blockEntityIds") LocalRef<Map<BlockEntity, Integer>> blockEntityIds) {
		WorldChunkPacketAccess access = (WorldChunkPacketAccess) packet;
		int[] xPositions = access.retroapi$getXmetaPositions();
		Map<String, Map<Integer, Integer>> blockData = access.retroapi$getBlockData();

		int chunkX = packet.x >> 4;
		int chunkZ = packet.z >> 4;
		Chunk chunk = world.getChunk(chunkX, chunkZ);
		if (chunk == null) return;

		ChunkExtendedBlocks extended = ((ExtendedBlocksAccess) chunk).retroapi$getExtendedBlocks();
		// The packet is the whole truth for its block range: a modded block the server removed there (a
		// quarry digging ore, 10+ changes in a tick arrive as one region packet) must not stay behind.
		boolean cleared = retroapi$clearRange(extended, packet);
		int[] indices = access.retroapi$getExtIndices();
		int[] blockIds = access.retroapi$getExtBlockIds();
		int[] meta = access.retroapi$getExtMeta();
		for (int i = 0; i < access.retroapi$getExtCount(); i++) {
			extended.set(indices[i], blockIds[i], meta[i]);
		}

		// These writes skip Chunk.setBlock, which removes a replaced block's block entity (see WorldChunkMixin).
		for (Map.Entry<BlockEntity, Integer> before : blockEntityIds.get().entrySet()) {
			BlockEntity be = before.getKey();
			if (world.getBlockId(be.x, be.y, be.z) != before.getValue() && !(be instanceof PistonBlockEntity)) {
				world.removeBlockEntity(be.x, be.y, be.z);
			}
		}

		if (access.retroapi$getExtCount() == 0 && xPositions == null && blockData == null) {
			if (cleared) {
				chunk.populateHeightMapOnly();
				world.setBlocksDirty(packet.x, packet.y, packet.z,
					packet.x + packet.sizeX - 1, packet.y + packet.sizeY - 1, packet.z + packet.sizeZ - 1);
			}
			return;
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

	/** Drops the chunk's modded blocks inside the packet's block range; true if there were any. */
	@org.spongepowered.asm.mixin.Unique
	private static boolean retroapi$clearRange(ChunkExtendedBlocks extended, ChunkDataS2CPacket packet) {
		if (extended.isEmpty()) return false;
		int x0 = packet.x & 15, y0 = packet.y, z0 = packet.z & 15;
		int x1 = x0 + packet.sizeX, y1 = y0 + packet.sizeY, z1 = z0 + packet.sizeZ;
		java.util.List<Integer> gone = null;
		for (Integer index : extended.getBlockIds().keySet()) {
			int bx = ChunkExtendedBlocks.indexToX(index), by = ChunkExtendedBlocks.indexToY(index), bz = ChunkExtendedBlocks.indexToZ(index);
			if (bx >= x0 && bx < x1 && by >= y0 && by < y1 && bz >= z0 && bz < z1) {
				if (gone == null) gone = new java.util.ArrayList<>();
				gone.add(index);
			}
		}
		if (gone == null) return false;
		for (int index : gone) extended.remove(index);
		return true;
	}
}
