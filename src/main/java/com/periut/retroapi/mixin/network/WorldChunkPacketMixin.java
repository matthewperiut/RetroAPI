package com.periut.retroapi.mixin.network;

import com.periut.retroapi.storage.ChunkExtendedBlocks;
import com.periut.retroapi.network.WorldChunkPacketAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.Map;
import net.minecraft.network.packet.s2c.play.ChunkDataS2CPacket;
import java.util.LinkedHashMap;

@Mixin(ChunkDataS2CPacket.class)
public class WorldChunkPacketMixin implements WorldChunkPacketAccess {

	@Unique private int retroapi$extCount = 0;
	@Unique private int[] retroapi$extIndices;
	@Unique private int[] retroapi$extBlockIds;
	@Unique private int[] retroapi$extMeta;
	@Unique private int[] retroapi$xmetaPositions;
	@Unique private int[] retroapi$xmetaValues;
	@Unique private Map<String, Map<Integer, Integer>> retroapi$blockData;
	@Unique private boolean retroapi$populated;

	@Override
	public boolean retroapi$isExtendedPopulated() {
		return retroapi$populated;
	}

	@Override
	public int retroapi$getExtCount() {
		return retroapi$extCount;
	}

	@Override
	public int[] retroapi$getExtIndices() {
		return retroapi$extIndices;
	}

	@Override
	public int[] retroapi$getExtBlockIds() {
		return retroapi$extBlockIds;
	}

	@Override
	public int[] retroapi$getExtMeta() {
		return retroapi$extMeta;
	}

	@Override
	public int[] retroapi$getXmetaPositions() {
		return retroapi$xmetaPositions;
	}

	@Override
	public int[] retroapi$getXmetaValues() {
		return retroapi$xmetaValues;
	}

	@Override
	public Map<String, Map<Integer, Integer>> retroapi$getBlockData() {
		return retroapi$blockData;
	}

	/** Whether a chunk-local index lies in the block range this packet carries. */
	@Unique
	private boolean retroapi$inBox(int index) {
		int bx = ChunkExtendedBlocks.indexToX(index), by = ChunkExtendedBlocks.indexToY(index), bz = ChunkExtendedBlocks.indexToZ(index);
		int x0 = ((ChunkDataS2CPacket) (Object) this).x & 15, y0 = ((ChunkDataS2CPacket) (Object) this).y, z0 = ((ChunkDataS2CPacket) (Object) this).z & 15;
		return bx >= x0 && bx < x0 + ((ChunkDataS2CPacket) (Object) this).sizeX
			&& by >= y0 && by < y0 + ((ChunkDataS2CPacket) (Object) this).sizeY
			&& bz >= z0 && bz < z0 + ((ChunkDataS2CPacket) (Object) this).sizeZ;
	}

	/**
	 * Fills the packet with the chunk's extended data inside the packet's own block range: everything for a
	 * full column, only the changed box for a region update (packet 51 with 10 or more block changes). A
	 * region update used to carry the whole column's modded blocks, uncompressed (7 bytes each, often several
	 * KB on a packet of a few hundred bytes).
	 */
	@Override
	public void retroapi$populateExtended(ChunkExtendedBlocks extended) {
		retroapi$populated = true;
		if (extended == null || extended.isEmpty()) {
			retroapi$extCount = 0;
			return;
		}
		ChunkDataS2CPacket self = (ChunkDataS2CPacket) (Object) this;
		boolean full = self.sizeX >= 16 && self.sizeY >= 128 && self.sizeZ >= 16;

		Map<Integer, Integer> blockIds = extended.getBlockIds();
		Map<Integer, Integer> metadataMap = extended.getMetadataMap();

		int count = 0;
		if (full) {
			count = blockIds.size();
		} else {
			for (Integer index : blockIds.keySet()) {
				if (retroapi$inBox(index)) count++;
			}
		}
		retroapi$extCount = count;
		retroapi$extIndices = new int[count];
		retroapi$extBlockIds = new int[count];
		retroapi$extMeta = new int[count];

		int i = 0;
		for (Map.Entry<Integer, Integer> entry : blockIds.entrySet()) {
			if (i == count) break;
			if (!full && !retroapi$inBox(entry.getKey())) continue;
			retroapi$extIndices[i] = entry.getKey();
			retroapi$extBlockIds[i] = entry.getValue();
			retroapi$extMeta[i] = metadataMap.getOrDefault(entry.getKey(), 0);
			i++;
		}

		// Secondary meta (state index bits 4-11), for modded and vanilla-stored positions alike.
		Map<Integer, Integer> xmeta = extended.getXmetaMap();
		if (!xmeta.isEmpty()) {
			int n = 0;
			for (Integer index : xmeta.keySet()) {
				if (full || retroapi$inBox(index)) n++;
			}
			if (n > 0) {
				retroapi$xmetaPositions = new int[n];
				retroapi$xmetaValues = new int[n];
				int j = 0;
				for (Map.Entry<Integer, Integer> entry : xmeta.entrySet()) {
					if (j == n) break;
					if (!full && !retroapi$inBox(entry.getKey())) continue;
					retroapi$xmetaPositions[j] = entry.getKey();
					retroapi$xmetaValues[j] = entry.getValue();
					j++;
				}
			}
		}

		// Auxiliary per-position data. Snapshotted rather than referenced: the packet may be written
		// on the network thread while the chunk's live maps keep being mutated by gameplay.
		if (extended.hasAnyData()) {
			Map<String, Map<Integer, Integer>> snapshot = new LinkedHashMap<>();
			for (Map.Entry<String, Map<Integer, Integer>> section : extended.getDataMap().entrySet()) {
				Map<Integer, Integer> values = new LinkedHashMap<>();
				for (Map.Entry<Integer, Integer> entry : section.getValue().entrySet()) {
					if (full || retroapi$inBox(entry.getKey())) values.put(entry.getKey(), entry.getValue());
				}
				if (!values.isEmpty()) snapshot.put(section.getKey(), values);
			}
			if (!snapshot.isEmpty()) retroapi$blockData = snapshot;
		}
	}

	@Inject(method = "write(Ljava/io/DataOutputStream;)V", at = @At("RETURN"))
	private void retroapi$writeExtended(DataOutputStream output, CallbackInfo ci) throws IOException {
		if (com.periut.retroapi.network.RetroWire.writingVanilla()) return;
		output.writeShort(retroapi$extCount);
		for (int i = 0; i < retroapi$extCount; i++) {
			output.writeInt(retroapi$extIndices[i]);
			output.writeShort(retroapi$extBlockIds[i]);
			output.write(retroapi$extMeta[i]);
		}
		int xCount = retroapi$xmetaPositions != null ? retroapi$xmetaPositions.length : 0;
		output.writeShort(xCount);
		for (int i = 0; i < xCount; i++) {
			output.writeInt(retroapi$xmetaPositions[i]);
			output.write(retroapi$xmetaValues[i]);
		}
		// Auxiliary per-position data: one section per data type, each a key and its position/value pairs.
		int sections = retroapi$blockData != null ? retroapi$blockData.size() : 0;
		output.writeShort(sections);
		if (sections > 0) {
			for (Map.Entry<String, Map<Integer, Integer>> section : retroapi$blockData.entrySet()) {
				output.writeUTF(section.getKey());
				output.writeInt(section.getValue().size());
				for (Map.Entry<Integer, Integer> entry : section.getValue().entrySet()) {
					output.writeInt(entry.getKey());
					output.writeInt(entry.getValue());
				}
			}
		}
	}

	@Inject(method = "read(Ljava/io/DataInputStream;)V", at = @At("RETURN"))
	private void retroapi$readExtended(DataInputStream input, CallbackInfo ci) throws IOException {
		// A server without RetroAPI wrote the vanilla format: let vanilla read it (see RetroWire).
		if (!com.periut.retroapi.network.RetroWire.serverExtended()) return;
		retroapi$extCount = input.readShort() & 0xFFFF;
		if (retroapi$extCount > 0) {
			retroapi$extIndices = new int[retroapi$extCount];
			retroapi$extBlockIds = new int[retroapi$extCount];
			retroapi$extMeta = new int[retroapi$extCount];
			for (int i = 0; i < retroapi$extCount; i++) {
				retroapi$extIndices[i] = input.readInt();
				retroapi$extBlockIds[i] = input.readShort() & 0xFFFF;
				retroapi$extMeta[i] = input.read();
			}
		}
		int xCount = input.readShort() & 0xFFFF;
		if (xCount > 0) {
			retroapi$xmetaPositions = new int[xCount];
			retroapi$xmetaValues = new int[xCount];
			for (int i = 0; i < xCount; i++) {
				retroapi$xmetaPositions[i] = input.readInt();
				retroapi$xmetaValues[i] = input.read();
			}
		}
		int sections = input.readShort() & 0xFFFF;
		if (sections > 0) {
			Map<String, Map<Integer, Integer>> read = new LinkedHashMap<>();
			for (int s = 0; s < sections; s++) {
				String key = input.readUTF();
				int count = input.readInt();
				Map<Integer, Integer> byPosition = new LinkedHashMap<>();
				for (int i = 0; i < count; i++) {
					int position = input.readInt();
					byPosition.put(position, input.readInt());
				}
				read.put(key, byPosition);
			}
			retroapi$blockData = read;
		}
	}
}
