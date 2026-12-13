package net.minecraft.world;

import java.util.HashSet;
import java.util.LinkedList;
import java.util.Set;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.network.ClientNetworkHandler;
import net.minecraft.client.world.chunk.MultiplayerChunkCache;
import net.minecraft.entity.Entity;
import net.minecraft.network.packet.play.DisconnectPacket;
import net.minecraft.util.IntHashMap;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.chunk.ChunkSource;
import net.minecraft.world.dimension.Dimension;
import net.minecraft.world.storage.EmptyWorldStorage;

@Environment(EnvType.CLIENT)
public class ClientWorld extends World {
	private LinkedList<ClientWorld.BlockReset> blockResets = new LinkedList<>();
	private ClientNetworkHandler networkHandler;
	private MultiplayerChunkCache chunkCache;
	private IntHashMap<Entity> entitiesByNetworkId = new IntHashMap<>();
	private Set<Entity> forcedEntities = new HashSet<>();
	private Set<Entity> pendingEntities = new HashSet<>();

	public ClientWorld(ClientNetworkHandler networkHandler, long seed, int dimensionId) {
		super(new EmptyWorldStorage(), "MpServer", Dimension.fromId(dimensionId), seed);
		this.networkHandler = networkHandler;
		this.setSpawnPos(new Vec3i(8, 64, 8));
		this.persistentStateManager = networkHandler.clientPersistentStateManager;
	}

	@Override
	public void tick() {
		this.setTime(this.getTime() + 1L);
		int i = this.getAmbientDarkness(1.0F);
		if (i != this.ambientDarkness) {
			this.ambientDarkness = i;

			for (int j = 0; j < this.eventListeners.size(); j++) {
				this.eventListeners.get(j).notifyAmbientDarknessChanged();
			}
		}

		for (int k = 0; k < 10 && !this.pendingEntities.isEmpty(); k++) {
			Entity entity = this.pendingEntities.iterator().next();
			if (!this.entities.contains(entity)) {
				this.spawnEntity(entity);
			}
		}

		this.networkHandler.tick();

		for (int var5 = 0; var5 < this.blockResets.size(); var5++) {
			ClientWorld.BlockReset blockReset = this.blockResets.get(var5);
			if (--blockReset.delay == 0) {
				super.setBlockWithoutNotifyingNeighbors(blockReset.x, blockReset.y, blockReset.z, blockReset.block, blockReset.meta);
				super.blockUpdateEvent(blockReset.x, blockReset.y, blockReset.z);
				this.blockResets.remove(var5--);
			}
		}
	}

	public void clearBlockResets(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
		for (int i = 0; i < this.blockResets.size(); i++) {
			ClientWorld.BlockReset blockReset = this.blockResets.get(i);
			if (blockReset.x >= minX && blockReset.y >= minY && blockReset.z >= minZ && blockReset.x <= maxX && blockReset.y <= maxY && blockReset.z <= maxZ) {
				this.blockResets.remove(i--);
			}
		}
	}

	@Override
	protected ChunkSource createChunkCache() {
		this.chunkCache = new MultiplayerChunkCache(this);
		return this.chunkCache;
	}

	@Override
	public void updateSpawnPosition() {
		this.setSpawnPos(new Vec3i(8, 64, 8));
	}

	@Override
	protected void manageChunkUpdatesAndEvents() {
	}

	@Override
	public void scheduleBlockUpdate(int x, int y, int z, int id, int tickRate) {
	}

	@Override
	public boolean processScheduledTicks(boolean flush) {
		return false;
	}

	public void updateChunk(int chunkX, int chunkZ, boolean load) {
		if (load) {
			this.chunkCache.loadChunk(chunkX, chunkZ);
		} else {
			this.chunkCache.unloadChunk(chunkX, chunkZ);
		}

		if (!load) {
			this.setBlocksDirty(chunkX * 16, 0, chunkZ * 16, chunkX * 16 + 15, 128, chunkZ * 16 + 15);
		}
	}

	@Override
	public boolean spawnEntity(Entity entity) {
		int i = super.spawnEntity(entity);
		this.forcedEntities.add(entity);
		if (i == 0) {
			this.pendingEntities.add(entity);
		}

		return (boolean)i;
	}

	@Override
	public void remove(Entity entity) {
		super.remove(entity);
		this.forcedEntities.remove(entity);
	}

	@Override
	protected void notifyEntityAdded(Entity entity) {
		super.notifyEntityAdded(entity);
		if (this.pendingEntities.contains(entity)) {
			this.pendingEntities.remove(entity);
		}
	}

	@Override
	protected void notifyEntityRemoved(Entity entity) {
		super.notifyEntityRemoved(entity);
		if (this.forcedEntities.contains(entity)) {
			this.pendingEntities.add(entity);
		}
	}

	public void forceEntity(int id, Entity entity) {
		Entity entity3 = this.getEntity(id);
		if (entity3 != null) {
			this.remove(entity3);
		}

		this.forcedEntities.add(entity);
		entity.id = id;
		if (!this.spawnEntity(entity)) {
			this.pendingEntities.add(entity);
		}

		this.entitiesByNetworkId.put(id, entity);
	}

	public Entity getEntity(int id) {
		return this.entitiesByNetworkId.get(id);
	}

	public Entity removeEntity(int id) {
		Entity entity = this.entitiesByNetworkId.remove(id);
		if (entity != null) {
			this.forcedEntities.remove(entity);
			this.remove(entity);
		}

		return entity;
	}

	@Override
	public boolean setBlockMetaWithoutNotifyingNeighbors(int x, int y, int z, int meta) {
		int i = this.getBlockId(x, y, z);
		int j = this.getBlockMeta(x, y, z);
		if (super.setBlockMetaWithoutNotifyingNeighbors(x, y, z, meta)) {
			this.blockResets.add(new ClientWorld.BlockReset(x, y, z, i, j));
			return true;
		} else {
			return false;
		}
	}

	@Override
	public boolean setBlockWithoutNotifyingNeighbors(int x, int y, int z, int blockId, int meta) {
		int i = this.getBlockId(x, y, z);
		int j = this.getBlockMeta(x, y, z);
		if (super.setBlockWithoutNotifyingNeighbors(x, y, z, blockId, meta)) {
			this.blockResets.add(new ClientWorld.BlockReset(x, y, z, i, j));
			return true;
		} else {
			return false;
		}
	}

	@Override
	public boolean setBlockWithoutNotifyingNeighbors(int x, int y, int z, int blockId) {
		int i = this.getBlockId(x, y, z);
		int j = this.getBlockMeta(x, y, z);
		if (super.setBlockWithoutNotifyingNeighbors(x, y, z, blockId)) {
			this.blockResets.add(new ClientWorld.BlockReset(x, y, z, i, j));
			return true;
		} else {
			return false;
		}
	}

	public boolean setBlockWithMetaFromPacket(int x, int y, int z, int blockId, int meta) {
		this.clearBlockResets(x, y, z, x, y, z);
		if (super.setBlockWithoutNotifyingNeighbors(x, y, z, blockId, meta)) {
			this.blockUpdate(x, y, z, blockId);
			return true;
		} else {
			return false;
		}
	}

	@Override
	public void disconnect() {
		this.networkHandler.sendPacketAndDisconnect(new DisconnectPacket("Quitting"));
	}

	@Override
	protected void updateWeatherCycles() {
		if (!this.dimension.hasCeiling) {
			if (this.ticksSinceLightning > 0) {
				this.ticksSinceLightning--;
			}

			this.rainGradientPrev = this.rainGradient;
			if (this.properties.getRaining()) {
				this.rainGradient = (float)(this.rainGradient + 0.01);
			} else {
				this.rainGradient = (float)(this.rainGradient - 0.01);
			}

			if (this.rainGradient < 0.0F) {
				this.rainGradient = 0.0F;
			}

			if (this.rainGradient > 1.0F) {
				this.rainGradient = 1.0F;
			}

			this.thunderGradientPrev = this.thunderGradient;
			if (this.properties.getThundering()) {
				this.thunderGradient = (float)(this.thunderGradient + 0.01);
			} else {
				this.thunderGradient = (float)(this.thunderGradient - 0.01);
			}

			if (this.thunderGradient < 0.0F) {
				this.thunderGradient = 0.0F;
			}

			if (this.thunderGradient > 1.0F) {
				this.thunderGradient = 1.0F;
			}
		}
	}

	@Environment(EnvType.CLIENT)
	class BlockReset {
		int x;
		int y;
		int z;
		int delay;
		int block;
		int meta;

		public BlockReset(int x, int y, int z, int block, int meta) {
			this.x = x;
			this.y = y;
			this.z = z;
			this.delay = 80;
			this.block = block;
			this.meta = meta;
		}
	}
}
