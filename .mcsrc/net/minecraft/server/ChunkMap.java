package net.minecraft.server;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.ChunkDataS2CPacket;
import net.minecraft.network.packet.s2c.play.ChunkDeltaUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.ChunkStatusUpdateS2CPacket;
import net.minecraft.util.LongObjectHashMap;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.ServerWorld;

@Environment(EnvType.SERVER)
public class ChunkMap {
	public List<ServerPlayerEntity> players = new ArrayList<>();
	private LongObjectHashMap<ChunkMap.TrackedChunk> chunkMapping = new LongObjectHashMap<>();
	private List<ChunkMap.TrackedChunk> chunksToUpdate = new ArrayList<>();
	private MinecraftServer server;
	private int dimensionId;
	private int viewDistance;
	private final int[][] DIRECTIONS = new int[][]{{1, 0}, {0, 1}, {-1, 0}, {0, -1}};

	public ChunkMap(MinecraftServer server, int dimensionId, int viewRadius) {
		if (viewRadius > 15) {
			throw new IllegalArgumentException("Too big view radius!");
		}

		if (viewRadius < 3) {
			throw new IllegalArgumentException("Too small view radius!");
		}

		this.viewDistance = viewRadius;
		this.server = server;
		this.dimensionId = dimensionId;
	}

	public ServerWorld getWorld() {
		return this.server.getWorld(this.dimensionId);
	}

	public void updateChunks() {
		for (int i = 0; i < this.chunksToUpdate.size(); i++) {
			this.chunksToUpdate.get(i).updateChunk();
		}

		this.chunksToUpdate.clear();
	}

	private ChunkMap.TrackedChunk getOrCreateChunk(int chunkX, int chunkZ, boolean createIfAbsent) {
		long l = chunkX + 2147483647L | chunkZ + 2147483647L << 32;
		ChunkMap.TrackedChunk trackedChunk = this.chunkMapping.get(l);
		if (trackedChunk == null && createIfAbsent) {
			trackedChunk = new ChunkMap.TrackedChunk(chunkX, chunkZ);
			this.chunkMapping.put(l, trackedChunk);
		}

		return trackedChunk;
	}

	public void markBlockForUpdate(int x, int y, int z) {
		int i = x >> 4;
		int j = z >> 4;
		ChunkMap.TrackedChunk trackedChunk = this.getOrCreateChunk(i, j, false);
		if (trackedChunk != null) {
			trackedChunk.updatePlayerChunks(x & 15, y, z & 15);
		}
	}

	public void addPlayer(ServerPlayerEntity player) {
		int i = (int)player.x >> 4;
		int j = (int)player.z >> 4;
		player.lastX = player.x;
		player.lastZ = player.z;
		int k = 0;
		int l = this.viewDistance;
		int m = 0;
		int n = 0;
		this.getOrCreateChunk(i, j, true).addPlayer(player);

		for (int o = 1; o <= l * 2; o++) {
			for (int p = 0; p < 2; p++) {
				int[] is = this.DIRECTIONS[k++ % 4];

				for (int q = 0; q < o; q++) {
					m += is[0];
					n += is[1];
					this.getOrCreateChunk(i + m, j + n, true).addPlayer(player);
				}
			}
		}

		k %= 4;

		for (int var13 = 0; var13 < l * 2; var13++) {
			m += this.DIRECTIONS[k][0];
			n += this.DIRECTIONS[k][1];
			this.getOrCreateChunk(i + m, j + n, true).addPlayer(player);
		}

		this.players.add(player);
	}

	public void removePlayer(ServerPlayerEntity player) {
		int i = (int)player.lastX >> 4;
		int j = (int)player.lastZ >> 4;

		for (int k = i - this.viewDistance; k <= i + this.viewDistance; k++) {
			for (int l = j - this.viewDistance; l <= j + this.viewDistance; l++) {
				ChunkMap.TrackedChunk trackedChunk = this.getOrCreateChunk(k, l, false);
				if (trackedChunk != null) {
					trackedChunk.removePlayer(player);
				}
			}
		}

		this.players.remove(player);
	}

	private boolean isWithinViewDistance(int chunkX, int chunkZ, int centerX, int centerZ) {
		int i = chunkX - centerX;
		int j = chunkZ - centerZ;
		return i < -this.viewDistance || i > this.viewDistance ? false : j >= -this.viewDistance && j <= this.viewDistance;
	}

	public void updatePlayerChunks(ServerPlayerEntity player) {
		int i = (int)player.x >> 4;
		int j = (int)player.z >> 4;
		double d = player.lastX - player.x;
		double e = player.lastZ - player.z;
		double f = d * d + e * e;
		if (!(f < 64.0)) {
			int k = (int)player.lastX >> 4;
			int l = (int)player.lastZ >> 4;
			int m = i - k;
			int n = j - l;
			if (m != 0 || n != 0) {
				for (int o = i - this.viewDistance; o <= i + this.viewDistance; o++) {
					for (int p = j - this.viewDistance; p <= j + this.viewDistance; p++) {
						if (!this.isWithinViewDistance(o, p, k, l)) {
							this.getOrCreateChunk(o, p, true).addPlayer(player);
						}

						if (!this.isWithinViewDistance(o - m, p - n, i, j)) {
							ChunkMap.TrackedChunk trackedChunk = this.getOrCreateChunk(o - m, p - n, false);
							if (trackedChunk != null) {
								trackedChunk.removePlayer(player);
							}
						}
					}
				}

				player.lastX = player.x;
				player.lastZ = player.z;
			}
		}
	}

	public int getBlockViewDistance() {
		return this.viewDistance * 16 - 16;
	}

	@Environment(EnvType.SERVER)
	class TrackedChunk {
		private List<ServerPlayerEntity> players = new ArrayList<>();
		private int chunkX;
		private int chunkZ;
		private ChunkPos chunkPos;
		private short[] dirtyBlocks = new short[10];
		private int dirtyBlockCount = 0;
		private int minX;
		private int minY;
		private int minZ;
		private int maxX;
		private int maxY;
		private int maxZ;

		public TrackedChunk(int chunkX, int chunkY) {
			this.chunkX = chunkX;
			this.chunkZ = chunkY;
			this.chunkPos = new ChunkPos(chunkX, chunkY);
			ChunkMap.this.getWorld().chunkCache.loadChunk(chunkX, chunkY);
		}

		public void addPlayer(ServerPlayerEntity player) {
			if (this.players.contains(player)) {
				throw new IllegalStateException("Failed to add player. " + player + " already is in chunk " + this.chunkX + ", " + this.chunkZ);
			}

			player.activeChunks.add(this.chunkPos);
			player.networkHandler.sendPacket(new ChunkStatusUpdateS2CPacket(this.chunkPos.x, this.chunkPos.z, true));
			this.players.add(player);
			player.pendingChunkUpdates.add(this.chunkPos);
		}

		public void removePlayer(ServerPlayerEntity player) {
			if (this.players.contains(player)) {
				this.players.remove(player);
				if (this.players.size() == 0) {
					long l = this.chunkX + 2147483647L | this.chunkZ + 2147483647L << 32;
					ChunkMap.this.chunkMapping.remove(l);
					if (this.dirtyBlockCount > 0) {
						ChunkMap.this.chunksToUpdate.remove(this);
					}

					ChunkMap.this.getWorld().chunkCache.isLoaded(this.chunkX, this.chunkZ);
				}

				player.pendingChunkUpdates.remove(this.chunkPos);
				if (player.activeChunks.contains(this.chunkPos)) {
					player.networkHandler.sendPacket(new ChunkStatusUpdateS2CPacket(this.chunkX, this.chunkZ, false));
				}
			}
		}

		public void updatePlayerChunks(int x, int y, int z) {
			if (this.dirtyBlockCount == 0) {
				ChunkMap.this.chunksToUpdate.add(this);
				this.minX = this.minY = x;
				this.minZ = this.maxX = y;
				this.maxY = this.maxZ = z;
			}

			if (this.minX > x) {
				this.minX = x;
			}

			if (this.minY < x) {
				this.minY = x;
			}

			if (this.minZ > y) {
				this.minZ = y;
			}

			if (this.maxX < y) {
				this.maxX = y;
			}

			if (this.maxY > z) {
				this.maxY = z;
			}

			if (this.maxZ < z) {
				this.maxZ = z;
			}

			if (this.dirtyBlockCount < 10) {
				int i = (short)(x << 12 | z << 8 | y);

				for (int j = 0; j < this.dirtyBlockCount; j++) {
					if (this.dirtyBlocks[j] == i) {
						return;
					}
				}

				this.dirtyBlocks[this.dirtyBlockCount++] = (short)i;
			}
		}

		public void sendPacketToPlayers(Packet packet) {
			for (int i = 0; i < this.players.size(); i++) {
				ServerPlayerEntity serverPlayerEntity = this.players.get(i);
				if (serverPlayerEntity.activeChunks.contains(this.chunkPos)) {
					serverPlayerEntity.networkHandler.sendPacket(packet);
				}
			}
		}

		public void updateChunk() {
			ServerWorld serverWorld = ChunkMap.this.getWorld();
			if (this.dirtyBlockCount != 0) {
				if (this.dirtyBlockCount == 1) {
					int i = this.chunkX * 16 + this.minX;
					int l = this.minZ;
					int o = this.chunkZ * 16 + this.maxY;
					this.sendPacketToPlayers(new BlockUpdateS2CPacket(i, l, o, serverWorld));
					if (Block.BLOCKS_WITH_ENTITY[serverWorld.getBlockId(i, l, o)]) {
						this.sendBlockEntityUpdate(serverWorld.getBlockEntity(i, l, o));
					}
				} else if (this.dirtyBlockCount == 10) {
					this.minZ = this.minZ / 2 * 2;
					this.maxX = (this.maxX / 2 + 1) * 2;
					int j = this.minX + this.chunkX * 16;
					int m = this.minZ;
					int p = this.maxY + this.chunkZ * 16;
					int r = this.minY - this.minX + 1;
					int t = this.maxX - this.minZ + 2;
					int u = this.maxZ - this.maxY + 1;
					this.sendPacketToPlayers(new ChunkDataS2CPacket(j, m, p, r, t, u, serverWorld));
					List list = serverWorld.getBlockEntities(j, m, p, j + r, m + t, p + u);

					for (int v = 0; v < list.size(); v++) {
						this.sendBlockEntityUpdate((BlockEntity)list.get(v));
					}
				} else {
					this.sendPacketToPlayers(new ChunkDeltaUpdateS2CPacket(this.chunkX, this.chunkZ, this.dirtyBlocks, this.dirtyBlockCount, serverWorld));

					for (int k = 0; k < this.dirtyBlockCount; k++) {
						int n = this.chunkX * 16 + (this.dirtyBlockCount >> 12 & 15);
						int q = this.dirtyBlockCount & 0xFF;
						int s = this.chunkZ * 16 + (this.dirtyBlockCount >> 8 & 15);
						if (Block.BLOCKS_WITH_ENTITY[serverWorld.getBlockId(n, q, s)]) {
							System.out.println("Sending!");
							this.sendBlockEntityUpdate(serverWorld.getBlockEntity(n, q, s));
						}
					}
				}

				this.dirtyBlockCount = 0;
			}
		}

		private void sendBlockEntityUpdate(BlockEntity blockentity) {
			if (blockentity != null) {
				Packet packet = blockentity.createUpdatePacket();
				if (packet != null) {
					this.sendPacketToPlayers(packet);
				}
			}
		}
	}
}
