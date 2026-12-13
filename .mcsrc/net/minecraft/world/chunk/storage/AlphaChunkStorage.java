package net.minecraft.world.chunk.storage;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityRegistry;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtList;
import net.minecraft.world.World;
import net.minecraft.world.WorldProperties;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkNibbleArray;

public class AlphaChunkStorage implements ChunkStorage {
	private File dir;
	private boolean make;

	public AlphaChunkStorage(File dir, boolean make) {
		this.dir = dir;
		this.make = (boolean)make;
	}

	private File getChunkFile(int chunkX, int chunkZ) {
		String string3 = "c." + Integer.toString(chunkX, 36) + "." + Integer.toString(chunkZ, 36) + ".dat";
		String string4 = Integer.toString(chunkX & 63, 36);
		String string5 = Integer.toString(chunkZ & 63, 36);
		File file = new File(this.dir, string4);
		if (!file.exists()) {
			if (!this.make) {
				return null;
			}

			file.mkdir();
		}

		file = new File(file, string5);
		if (!file.exists()) {
			if (!this.make) {
				return null;
			}

			file.mkdir();
		}

		file = new File(file, string3);
		return !file.exists() && !this.make ? null : file;
	}

	@Override
	public Chunk loadChunk(World world, int chunkX, int chunkZ) {
		File file = this.getChunkFile(chunkX, chunkZ);
		if (file != null && file.exists()) {
			try {
				FileInputStream fileInputStream = new FileInputStream(file);
				NbtCompound nbtCompound = NbtIo.readCompressed(fileInputStream);
				if (!nbtCompound.contains("Level")) {
					System.out.println("Chunk file at " + chunkX + "," + chunkZ + " is missing level data, skipping");
					return null;
				}

				if (!nbtCompound.getCompound("Level").contains("Blocks")) {
					System.out.println("Chunk file at " + chunkX + "," + chunkZ + " is missing block data, skipping");
					return null;
				}

				Chunk chunk = loadChunkFromNbt(world, nbtCompound.getCompound("Level"));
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
					nbtCompound.putInt("xPos", chunkX);
					nbtCompound.putInt("zPos", chunkZ);
					chunk = loadChunkFromNbt(world, nbtCompound.getCompound("Level"));
				}

				chunk.fill();
				return chunk;
			} catch (Exception exception) {
				exception.printStackTrace();
			}
		}

		return null;
	}

	@Override
	public void saveChunk(World world, Chunk chunk) {
		world.checkSessionLock();
		File file3 = this.getChunkFile(chunk.x, chunk.z);
		if (file3.exists()) {
			WorldProperties worldProperties4 = world.getProperties();
			worldProperties4.setSizeOnDisk(worldProperties4.getSizeOnDisk() - file3.length());
		}

		try {
			File file5 = new File(this.dir, "tmp_chunk.dat");
			FileOutputStream fileOutputStream = new FileOutputStream(file5);
			NbtCompound nbtCompound9 = new NbtCompound();
			NbtCompound nbtCompound10 = new NbtCompound();
			nbtCompound9.put("Level", (NbtElement)nbtCompound10);
			saveChunkToNbt(chunk, world, nbtCompound10);
			NbtIo.writeCompressed(nbtCompound9, fileOutputStream);
			fileOutputStream.close();
			if (file3.exists()) {
				file3.delete();
			}

			file5.renameTo(file3);
			WorldProperties worldProperties11 = world.getProperties();
			worldProperties11.setSizeOnDisk(worldProperties11.getSizeOnDisk() + file3.length());
		} catch (Exception exception) {
			exception.printStackTrace();
		}
	}

	public static void saveChunkToNbt(Chunk chunk, World world, NbtCompound nbt) {
		world.checkSessionLock();
		nbt.putInt("xPos", chunk.x);
		nbt.putInt("zPos", chunk.z);
		nbt.putLong("LastUpdate", world.getTime());
		nbt.putByteArray("Blocks", chunk.blocks);
		nbt.putByteArray("Data", chunk.meta.bytes);
		nbt.putByteArray("SkyLight", chunk.skyLight.bytes);
		nbt.putByteArray("BlockLight", chunk.blockLight.bytes);
		nbt.putByteArray("HeightMap", chunk.heightmap);
		nbt.putBoolean("TerrainPopulated", chunk.terrainPopulated);
		chunk.lastSaveHadEntities = false;
		NbtList nbtList3 = new NbtList();

		for (int i = 0; i < chunk.entities.length; i++) {
			for (Entity entity : chunk.entities[i]) {
				chunk.lastSaveHadEntities = true;
				NbtCompound nbtCompound10 = new NbtCompound();
				if (entity.saveSelfNbt(nbtCompound10)) {
					nbtList3.add(nbtCompound10);
				}
			}
		}

		nbt.put("Entities", nbtList3);
		NbtList nbtList5 = new NbtList();

		for (BlockEntity blockEntity : chunk.blockEntities.values()) {
			NbtCompound nbtCompound11 = new NbtCompound();
			blockEntity.writeNbt(nbtCompound11);
			nbtList5.add(nbtCompound11);
		}

		nbt.put("TileEntities", nbtList5);
	}

	public static Chunk loadChunkFromNbt(World world, NbtCompound nbt) {
		int i = nbt.getInt("xPos");
		int j = nbt.getInt("zPos");
		Chunk chunk = new Chunk(world, i, j);
		chunk.blocks = nbt.getByteArray("Blocks");
		chunk.meta = new ChunkNibbleArray(nbt.getByteArray("Data"));
		chunk.skyLight = new ChunkNibbleArray(nbt.getByteArray("SkyLight"));
		chunk.blockLight = new ChunkNibbleArray(nbt.getByteArray("BlockLight"));
		chunk.heightmap = nbt.getByteArray("HeightMap");
		chunk.terrainPopulated = nbt.getBoolean("TerrainPopulated");
		if (!chunk.meta.isArrayInitialized()) {
			chunk.meta = new ChunkNibbleArray(chunk.blocks.length);
		}

		if (chunk.heightmap == null || !chunk.skyLight.isArrayInitialized()) {
			chunk.heightmap = new byte[256];
			chunk.skyLight = new ChunkNibbleArray(chunk.blocks.length);
			chunk.populateHeightMap();
		}

		if (!chunk.blockLight.isArrayInitialized()) {
			chunk.blockLight = new ChunkNibbleArray(chunk.blocks.length);
			chunk.populateLight();
		}

		NbtList nbtList5 = nbt.getList("Entities");
		if (nbtList5 != null) {
			for (int k = 0; k < nbtList5.size(); k++) {
				NbtCompound nbtCompound8 = (NbtCompound)nbtList5.get(k);
				Entity entity = EntityRegistry.getEntityFromNbt(nbtCompound8, world);
				chunk.lastSaveHadEntities = true;
				if (entity != null) {
					chunk.addEntity(entity);
				}
			}
		}

		NbtList nbtList7 = nbt.getList("TileEntities");
		if (nbtList7 != null) {
			for (int l = 0; l < nbtList7.size(); l++) {
				NbtCompound nbtCompound11 = (NbtCompound)nbtList7.get(l);
				BlockEntity blockEntity = BlockEntity.createFromNbt(nbtCompound11);
				if (blockEntity != null) {
					chunk.addBlockEntity(blockEntity);
				}
			}
		}

		return chunk;
	}

	@Override
	public void tick() {
	}

	@Override
	public void flush() {
	}

	@Override
	public void saveEntities(World world, Chunk chunk) {
	}
}
