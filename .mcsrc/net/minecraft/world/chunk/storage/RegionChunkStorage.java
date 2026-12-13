package net.minecraft.world.chunk.storage;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtIo;
import net.minecraft.world.World;
import net.minecraft.world.WorldProperties;
import net.minecraft.world.chunk.Chunk;

public class RegionChunkStorage implements ChunkStorage {
	private final File dir;

	public RegionChunkStorage(File dir) {
		this.dir = dir;
	}

	@Override
	public Chunk loadChunk(World world, int chunkX, int chunkZ) {
		DataInputStream dataInputStream = RegionIo.getChunkInputStream(this.dir, chunkX, chunkZ);
		if (dataInputStream != null) {
			NbtCompound nbtCompound6 = NbtIo.read(dataInputStream);
			if (!nbtCompound6.contains("Level")) {
				System.out.println("Chunk file at " + chunkX + "," + chunkZ + " is missing level data, skipping");
				return null;
			}

			if (!nbtCompound6.getCompound("Level").contains("Blocks")) {
				System.out.println("Chunk file at " + chunkX + "," + chunkZ + " is missing block data, skipping");
				return null;
			}

			Chunk chunk = AlphaChunkStorage.loadChunkFromNbt(world, nbtCompound6.getCompound("Level"));
			if (!chunk.chunkPosEquals(chunkX, chunkZ)) {
				System.out
					.println(
						"Chunk file at "
							+ chunkX
							+ ","
							+ chunkZ
							+ " is in the wrong location; relocating. (Expected "
							+ chunkX
							+ ", "
							+ chunkZ
							+ ", got "
							+ chunk.x
							+ ", "
							+ chunk.z
							+ ")"
					);
				nbtCompound6.putInt("xPos", chunkX);
				nbtCompound6.putInt("zPos", chunkZ);
				chunk = AlphaChunkStorage.loadChunkFromNbt(world, nbtCompound6.getCompound("Level"));
			}

			chunk.fill();
			return chunk;
		} else {
			return null;
		}
	}

	@Override
	public void saveChunk(World world, Chunk chunk) {
		world.checkSessionLock();

		try {
			DataOutputStream dataOutputStream = RegionIo.getChunkOutputStream(this.dir, chunk.x, chunk.z);
			NbtCompound nbtCompound6 = new NbtCompound();
			NbtCompound nbtCompound7 = new NbtCompound();
			nbtCompound6.put("Level", (NbtElement)nbtCompound7);
			AlphaChunkStorage.saveChunkToNbt(chunk, world, nbtCompound7);
			NbtIo.write(nbtCompound6, dataOutputStream);
			dataOutputStream.close();
			WorldProperties worldProperties = world.getProperties();
			worldProperties.setSizeOnDisk(worldProperties.getSizeOnDisk() + RegionIo.getChunkSize(this.dir, chunk.x, chunk.z));
		} catch (Exception exception) {
			exception.printStackTrace();
		}
	}

	@Override
	public void saveEntities(World world, Chunk chunk) {
	}

	@Override
	public void tick() {
	}

	@Override
	public void flush() {
	}
}
