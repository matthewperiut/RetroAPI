package net.minecraft.world.chunk;

import java.io.IOException;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.screen.LoadingDisplay;
import net.minecraft.world.World;
import net.minecraft.world.chunk.storage.ChunkStorage;

@Environment(EnvType.CLIENT)
public class LegacyChunkCache implements ChunkSource {
	private Chunk empty;
	private ChunkSource generator;
	private ChunkStorage storage;
	private Chunk[] chunks;
	private World world;
	int cachedChunkX;
	int cachedChunkZ;
	private Chunk cachedChunk;
	private int spawnChunkX;
	private int spawnChunkZ;

	public void setSpawnPoint(int chunkX, int chunkZ) {
		this.spawnChunkX = chunkX;
		this.spawnChunkZ = chunkZ;
	}

	public boolean isSpawnChunk(int chunkX, int chunkZ) {
		int i = 15;
		return chunkX >= this.spawnChunkX - i && chunkZ >= this.spawnChunkZ - i && chunkX <= this.spawnChunkX + i && chunkZ <= this.spawnChunkZ + i;
	}

	@Override
	public boolean isChunkLoaded(int x, int z) {
		if (!this.isSpawnChunk(x, z)) {
			return false;
		}

		if (x == this.cachedChunkX && z == this.cachedChunkZ && this.cachedChunk != null) {
			return true;
		}

		int i = x & 31;
		int j = z & 31;
		int k = i + j * 32;
		return this.chunks[k] != null && (this.chunks[k] == this.empty || this.chunks[k].chunkPosEquals(x, z));
	}

	@Override
	public Chunk loadChunk(int chunkX, int chunkZ) {
		return this.getChunk(chunkX, chunkZ);
	}

	@Override
	public Chunk getChunk(int chunkX, int chunkZ) {
		if (chunkX == this.cachedChunkX && chunkZ == this.cachedChunkZ && this.cachedChunk != null) {
			return this.cachedChunk;
		}

		if (!this.world.eventProcessingEnabled && !this.isSpawnChunk(chunkX, chunkZ)) {
			return this.empty;
		}

		int i = chunkX & 31;
		int j = chunkZ & 31;
		int k = i + j * 32;
		if (!this.isChunkLoaded(chunkX, chunkZ)) {
			if (this.chunks[k] != null) {
				this.chunks[k].unload();
				this.saveChunk(this.chunks[k]);
				this.saveEntities(this.chunks[k]);
			}

			Chunk chunk = this.loadChunkFromStorage(chunkX, chunkZ);
			if (chunk == null) {
				if (this.generator == null) {
					chunk = this.empty;
				} else {
					chunk = this.generator.getChunk(chunkX, chunkZ);
					chunk.fill();
				}
			}

			this.chunks[k] = chunk;
			chunk.populateBlockLight();
			if (this.chunks[k] != null) {
				this.chunks[k].load();
			}

			if (!this.chunks[k].terrainPopulated
				&& this.isChunkLoaded(chunkX + 1, chunkZ + 1)
				&& this.isChunkLoaded(chunkX, chunkZ + 1)
				&& this.isChunkLoaded(chunkX + 1, chunkZ)) {
				this.decorate(this, chunkX, chunkZ);
			}

			if (this.isChunkLoaded(chunkX - 1, chunkZ)
				&& !this.getChunk(chunkX - 1, chunkZ).terrainPopulated
				&& this.isChunkLoaded(chunkX - 1, chunkZ + 1)
				&& this.isChunkLoaded(chunkX, chunkZ + 1)
				&& this.isChunkLoaded(chunkX - 1, chunkZ)) {
				this.decorate(this, chunkX - 1, chunkZ);
			}

			if (this.isChunkLoaded(chunkX, chunkZ - 1)
				&& !this.getChunk(chunkX, chunkZ - 1).terrainPopulated
				&& this.isChunkLoaded(chunkX + 1, chunkZ - 1)
				&& this.isChunkLoaded(chunkX, chunkZ - 1)
				&& this.isChunkLoaded(chunkX + 1, chunkZ)) {
				this.decorate(this, chunkX, chunkZ - 1);
			}

			if (this.isChunkLoaded(chunkX - 1, chunkZ - 1)
				&& !this.getChunk(chunkX - 1, chunkZ - 1).terrainPopulated
				&& this.isChunkLoaded(chunkX - 1, chunkZ - 1)
				&& this.isChunkLoaded(chunkX, chunkZ - 1)
				&& this.isChunkLoaded(chunkX - 1, chunkZ)) {
				this.decorate(this, chunkX - 1, chunkZ - 1);
			}
		}

		this.cachedChunkX = chunkX;
		this.cachedChunkZ = chunkZ;
		this.cachedChunk = this.chunks[k];
		return this.chunks[k];
	}

	private Chunk loadChunkFromStorage(int chunkX, int chunkZ) {
		if (this.storage == null) {
			return this.empty;
		}

		try {
			Chunk chunk = this.storage.loadChunk(this.world, chunkX, chunkZ);
			if (chunk != null) {
				chunk.lastSaveTime = this.world.getTime();
			}

			return chunk;
		} catch (Exception exception) {
			exception.printStackTrace();
			return this.empty;
		}
	}

	private void saveEntities(Chunk chunk) {
		if (this.storage != null) {
			try {
				this.storage.saveEntities(this.world, chunk);
			} catch (Exception exception) {
				exception.printStackTrace();
			}
		}
	}

	private void saveChunk(Chunk chunk) {
		if (this.storage != null) {
			try {
				chunk.lastSaveTime = this.world.getTime();
				this.storage.saveChunk(this.world, chunk);
			} catch (IOException iOException) {
				iOException.printStackTrace();
			}
		}
	}

	@Override
	public void decorate(ChunkSource source, int x, int z) {
		Chunk chunk = this.getChunk(x, z);
		if (!chunk.terrainPopulated) {
			chunk.terrainPopulated = true;
			if (this.generator != null) {
				this.generator.decorate(source, x, z);
				chunk.markDirty();
			}
		}
	}

	@Override
	public boolean save(boolean saveEntities, LoadingDisplay display) {
		int i = 0;
		int j = 0;
		if (display != null) {
			for (int k = 0; k < this.chunks.length; k++) {
				if (this.chunks[k] != null && this.chunks[k].shouldSave((boolean)saveEntities)) {
					j++;
				}
			}
		}

		int l = 0;

		for (int m = 0; m < this.chunks.length; m++) {
			if (this.chunks[m] != null) {
				if (saveEntities && !this.chunks[m].empty) {
					this.saveEntities(this.chunks[m]);
				}

				if (this.chunks[m].shouldSave((boolean)saveEntities)) {
					this.saveChunk(this.chunks[m]);
					this.chunks[m].dirty = false;
					if (++i == 2 && !saveEntities) {
						return false;
					}

					if (display != null) {
						if (++l % 10 == 0) {
							display.progressStagePercentage(l * 100 / j);
						}
					}
				}
			}
		}

		if (saveEntities) {
			if (this.storage == null) {
				return true;
			}

			this.storage.flush();
		}

		return true;
	}

	@Override
	public boolean tick() {
		if (this.storage != null) {
			this.storage.tick();
		}

		return this.generator.tick();
	}

	@Override
	public boolean canSave() {
		return true;
	}

	@Override
	public String getDebugInfo() {
		return "ChunkCache: " + this.chunks.length;
	}
}
