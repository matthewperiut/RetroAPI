package net.minecraft.server.world.chunk;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.screen.LoadingDisplay;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.ServerWorld;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkSource;
import net.minecraft.world.chunk.EmptyChunk;
import net.minecraft.world.chunk.storage.ChunkStorage;

@Environment(EnvType.SERVER)
public class ServerChunkCache implements ChunkSource {
	private Set<Integer> chunksToUnload = new HashSet<>();
	private Chunk empty;
	private ChunkSource generator;
	private ChunkStorage storage;
	public boolean forceLoad = false;
	private Map<Integer, Chunk> chunksByPos = new HashMap<>();
	private List<Chunk> chunks = new ArrayList<>();
	private ServerWorld world;

	public ServerChunkCache(ServerWorld world, ChunkStorage storage, ChunkSource generator) {
		this.empty = new EmptyChunk(world, new byte[32768], 0, 0);
		this.world = world;
		this.storage = storage;
		this.generator = generator;
	}

	@Override
	public boolean isChunkLoaded(int x, int z) {
		return this.chunksByPos.containsKey(ChunkPos.hashCode(x, z));
	}

	public void isLoaded(int chunkX, int chunkZ) {
		Vec3i vec3i = this.world.getSpawnPos();
		int i = chunkX * 16 + 8 - vec3i.x;
		int j = chunkZ * 16 + 8 - vec3i.z;
		int k = 128;
		if (i < -k || i > k || j < -k || j > k) {
			this.chunksToUnload.add(ChunkPos.hashCode(chunkX, chunkZ));
		}
	}

	@Override
	public Chunk loadChunk(int chunkX, int chunkZ) {
		int i = ChunkPos.hashCode(chunkX, chunkZ);
		this.chunksToUnload.remove(i);
		Chunk chunk = this.chunksByPos.get(i);
		if (chunk == null) {
			chunk = this.loadChunkFromStorage(chunkX, chunkZ);
			if (chunk == null) {
				if (this.generator == null) {
					chunk = this.empty;
				} else {
					chunk = this.generator.getChunk(chunkX, chunkZ);
				}
			}

			this.chunksByPos.put(i, chunk);
			this.chunks.add(chunk);
			if (chunk != null) {
				chunk.populateBlockLight();
				chunk.load();
			}

			if (!chunk.terrainPopulated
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

		return chunk;
	}

	@Override
	public Chunk getChunk(int chunkX, int chunkZ) {
		Chunk chunk = this.chunksByPos.get(ChunkPos.hashCode(chunkX, chunkZ));
		if (chunk == null) {
			return !this.world.eventProcessingEnabled && !this.forceLoad ? this.empty : this.loadChunk(chunkX, chunkZ);
		} else {
			return chunk;
		}
	}

	private Chunk loadChunkFromStorage(int chunkX, int chunkZ) {
		if (this.storage == null) {
			return null;
		}

		try {
			Chunk chunk = this.storage.loadChunk(this.world, chunkX, chunkZ);
			if (chunk != null) {
				chunk.lastSaveTime = this.world.getTime();
			}

			return chunk;
		} catch (Exception exception) {
			exception.printStackTrace();
			return null;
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

		for (int j = 0; j < this.chunks.size(); j++) {
			Chunk chunk = this.chunks.get(j);
			if (saveEntities && !chunk.empty) {
				this.saveEntities(chunk);
			}

			if (chunk.shouldSave((boolean)saveEntities)) {
				this.saveChunk(chunk);
				chunk.dirty = false;
				if (++i == 24 && !saveEntities) {
					return false;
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
		if (!this.world.savingDisabled) {
			for (int i = 0; i < 100; i++) {
				if (!this.chunksToUnload.isEmpty()) {
					Integer integer = this.chunksToUnload.iterator().next();
					Chunk chunk = this.chunksByPos.get(integer);
					chunk.unload();
					this.saveChunk(chunk);
					this.saveEntities(chunk);
					this.chunksToUnload.remove(integer);
					this.chunksByPos.remove(integer);
					this.chunks.remove(chunk);
				}
			}

			if (this.storage != null) {
				this.storage.tick();
			}
		}

		return this.generator.tick();
	}

	@Override
	public boolean canSave() {
		return !this.world.savingDisabled;
	}
}
