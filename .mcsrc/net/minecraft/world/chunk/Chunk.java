package net.minecraft.world.chunk;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.LightType;
import net.minecraft.world.World;
import net.ornithemc.osl.blockstates.impl.world.WorldChunkExtensionImpl;

public class Chunk implements WorldChunkExtensionImpl {
	public static boolean hasSkyLight;
	public byte[] blocks;
	public boolean loaded;
	public World world;
	public ChunkNibbleArray meta;
	public ChunkNibbleArray skyLight;
	public ChunkNibbleArray blockLight;
	public byte[] heightmap;
	public int minHeightmapValue;
	public final int x;
	public final int z;
	public Map<BlockPos, BlockEntity> blockEntities = new HashMap<>();
	public List<Entity>[] entities = new List[8];
	public boolean terrainPopulated = false;
	public boolean dirty = false;
	public boolean empty;
	public boolean lastSaveHadEntities = false;
	public long lastSaveTime = 0L;

	public Chunk(World world, int x, int z) {
		this.world = world;
		this.x = x;
		this.z = z;
		this.heightmap = new byte[256];

		for (int i = 0; i < this.entities.length; i++) {
			this.entities[i] = new ArrayList<>();
		}
	}

	public Chunk(World world, byte[] blocks, int x, int z) {
		this(world, x, z);
		this.blocks = blocks;
		this.meta = new ChunkNibbleArray(blocks.length);
		this.skyLight = new ChunkNibbleArray(blocks.length);
		this.blockLight = new ChunkNibbleArray(blocks.length);
	}

	public boolean chunkPosEquals(int x, int z) {
		return x == this.x && z == this.z;
	}

	public int getHeight(int x, int z) {
		return this.heightmap[z << 4 | x] & 0xFF;
	}

	public void populateLight() {
	}

	@Environment(EnvType.CLIENT)
	public void populateHeightMapOnly() {
		int i = 127;

		for (int j = 0; j < 16; j++) {
			for (int k = 0; k < 16; k++) {
				int l = 127;
				int m = j << 11 | k << 7;

				while (l > 0 && Block.BLOCKS_LIGHT_OPACITY[this.blocks[m + l - 1] & 0xFF] == 0) {
					l--;
				}

				this.heightmap[k << 4 | j] = (byte)l;
				if (l < i) {
					i = l;
				}
			}
		}

		this.minHeightmapValue = i;
		this.dirty = true;
	}

	public void populateHeightMap() {
		int i = 127;

		for (int j = 0; j < 16; j++) {
			for (int k = 0; k < 16; k++) {
				int m = 127;
				int n = j << 11 | k << 7;

				while (m > 0 && Block.BLOCKS_LIGHT_OPACITY[this.blocks[n + m - 1] & 0xFF] == 0) {
					m--;
				}

				this.heightmap[k << 4 | j] = (byte)m;
				if (m < i) {
					i = m;
				}

				if (!this.world.dimension.hasCeiling) {
					int o = 15;
					int p = 127;

					while (true) {
						o -= Block.BLOCKS_LIGHT_OPACITY[this.blocks[n + p] & 0xFF];
						if (o > 0) {
							this.skyLight.set(j, p, k, o);
						}

						if (--p <= 0 || o <= 0) {
							break;
						}
					}
				}
			}
		}

		this.minHeightmapValue = i;

		for (int var8 = 0; var8 < 16; var8++) {
			for (int l = 0; l < 16; l++) {
				this.lightGaps(var8, l);
			}
		}

		this.dirty = true;
	}

	public void populateBlockLight() {
	}

	private void lightGaps(int x, int z) {
		int i = this.getHeight(x, z);
		int j = this.x * 16 + x;
		int k = this.z * 16 + z;
		this.lightGap(j - 1, k, i);
		this.lightGap(j + 1, k, i);
		this.lightGap(j, k - 1, i);
		this.lightGap(j, k + 1, i);
	}

	private void lightGap(int x, int z, int y) {
		int i = this.world.getTopY(x, z);
		if (i > y) {
			this.world.queueLightUpdate(LightType.SKY, x, y, z, x, i, z);
			this.dirty = true;
		} else if (i < y) {
			this.world.queueLightUpdate(LightType.SKY, x, i, z, x, y, z);
			this.dirty = true;
		}
	}

	private void updateHeightMap(int localX, int y, int localZ) {
		int i = this.heightmap[localZ << 4 | localX] & 255;
		int j = i;
		if (y > i) {
			j = y;
		}

		int k = localX << 11 | localZ << 7;

		while (j > 0 && Block.BLOCKS_LIGHT_OPACITY[this.blocks[k + j - 1] & 0xFF] == 0) {
			j--;
		}

		if (j != i) {
			this.world.setBlocksDirty(localX, localZ, j, i);
			this.heightmap[localZ << 4 | localX] = (byte)j;
			if (j < this.minHeightmapValue) {
				this.minHeightmapValue = j;
			} else {
				int l = 127;

				for (int n = 0; n < 16; n++) {
					for (int p = 0; p < 16; p++) {
						if ((this.heightmap[p << 4 | n] & 255) < l) {
							l = this.heightmap[p << 4 | n] & 255;
						}
					}
				}

				this.minHeightmapValue = l;
			}

			int m = this.x * 16 + localX;
			int o = this.z * 16 + localZ;
			if (j < i) {
				for (int q = j; q < i; q++) {
					this.skyLight.set(localX, q, localZ, 15);
				}
			} else {
				this.world.queueLightUpdate(LightType.SKY, m, i, o, m, j, o);

				for (int r = i; r < j; r++) {
					this.skyLight.set(localX, r, localZ, 0);
				}
			}

			int var16 = 15;
			int s = j;

			while (j > 0 && var16 > 0) {
				int t = Block.BLOCKS_LIGHT_OPACITY[this.getBlockId(localX, --j, localZ)];
				if (t == 0) {
					t = 1;
				}

				var16 -= t;
				if (var16 < 0) {
					var16 = 0;
				}

				this.skyLight.set(localX, j, localZ, var16);
			}

			while (j > 0 && Block.BLOCKS_LIGHT_OPACITY[this.getBlockId(localX, j - 1, localZ)] == 0) {
				j--;
			}

			if (j != s) {
				this.world.queueLightUpdate(LightType.SKY, m - 1, j, o - 1, m + 1, s, o + 1);
			}

			this.dirty = true;
		}
	}

	public int getBlockId(int x, int y, int z) {
		return this.blocks[x << 11 | z << 7 | y] & 0xFF;
	}

	public boolean setBlock(int x, int y, int z, int rawId, int meta) {
		int i = (byte)rawId;
		int j = this.heightmap[z << 4 | x] & 255;
		int k = this.blocks[x << 11 | z << 7 | y] & 255;
		if (k == rawId && this.meta.get(x, y, z) == meta) {
			return false;
		}

		int l = this.x * 16 + x;
		int m = this.z * 16 + z;
		this.blocks[x << 11 | z << 7 | y] = (byte)(i & 0xFF);
		if (k != 0 && !this.world.isRemote) {
			Block.BLOCKS[k].onBreak(this.world, l, y, m);
		}

		this.meta.set(x, y, z, meta);
		if (!this.world.dimension.hasCeiling) {
			if (Block.BLOCKS_LIGHT_OPACITY[i & 0xFF] != 0) {
				if (y >= j) {
					this.updateHeightMap(x, y + 1, z);
				}
			} else if (y == j - 1) {
				this.updateHeightMap(x, y, z);
			}

			this.world.queueLightUpdate(LightType.SKY, l, y, m, l, y, m);
		}

		this.world.queueLightUpdate(LightType.BLOCK, l, y, m, l, y, m);
		this.lightGaps(x, z);
		this.meta.set(x, y, z, meta);
		if (rawId != 0) {
			Block.BLOCKS[rawId].onPlaced(this.world, l, y, m);
		}

		this.dirty = true;
		return true;
	}

	public boolean setBlock(int x, int y, int z, int rawId) {
		int i = (byte)rawId;
		int j = this.heightmap[z << 4 | x] & 255;
		int k = this.blocks[x << 11 | z << 7 | y] & 255;
		if (k == rawId) {
			return false;
		}

		int l = this.x * 16 + x;
		int m = this.z * 16 + z;
		this.blocks[x << 11 | z << 7 | y] = (byte)(i & 0xFF);
		if (k != 0) {
			Block.BLOCKS[k].onBreak(this.world, l, y, m);
		}

		this.meta.set(x, y, z, 0);
		if (Block.BLOCKS_LIGHT_OPACITY[i & 0xFF] != 0) {
			if (y >= j) {
				this.updateHeightMap(x, y + 1, z);
			}
		} else if (y == j - 1) {
			this.updateHeightMap(x, y, z);
		}

		this.world.queueLightUpdate(LightType.SKY, l, y, m, l, y, m);
		this.world.queueLightUpdate(LightType.BLOCK, l, y, m, l, y, m);
		this.lightGaps(x, z);
		if (rawId != 0 && !this.world.isRemote) {
			Block.BLOCKS[rawId].onPlaced(this.world, l, y, m);
		}

		this.dirty = true;
		return true;
	}

	public int getBlockMeta(int x, int y, int z) {
		return this.meta.get(x, y, z);
	}

	public void setBlockMeta(int x, int y, int z, int meta) {
		this.dirty = true;
		this.meta.set(x, y, z, meta);
	}

	public int getLight(LightType lightType, int x, int y, int z) {
		if (lightType == LightType.SKY) {
			return this.skyLight.get(x, y, z);
		} else {
			return lightType == LightType.BLOCK ? this.blockLight.get(x, y, z) : 0;
		}
	}

	public void setLight(LightType lightType, int x, int y, int z, int value) {
		this.dirty = true;
		if (lightType == LightType.SKY) {
			this.skyLight.set(x, y, z, value);
		} else {
			if (lightType != LightType.BLOCK) {
				return;
			}

			this.blockLight.set(x, y, z, value);
		}
	}

	public int getLight(int x, int y, int z, int ambientDarkness) {
		int i = this.skyLight.get(x, y, z);
		if (i > 0) {
			hasSkyLight = true;
		}

		i -= ambientDarkness;
		int j = this.blockLight.get(x, y, z);
		if (j > i) {
			i = j;
		}

		return i;
	}

	public void addEntity(Entity entity) {
		this.lastSaveHadEntities = true;
		int i = MathHelper.floor(entity.x / 16.0);
		int j = MathHelper.floor(entity.z / 16.0);
		if (i != this.x || j != this.z) {
			System.out.println("Wrong location! " + entity);
			Thread.dumpStack();
		}

		int k = MathHelper.floor(entity.y / 16.0);
		if (k < 0) {
			k = 0;
		}

		if (k >= this.entities.length) {
			k = this.entities.length - 1;
		}

		entity.isPersistent = true;
		entity.chunkX = this.x;
		entity.chunkSlice = k;
		entity.chunkZ = this.z;
		this.entities[k].add(entity);
	}

	public void removeEntity(Entity entity) {
		this.removeEntity(entity, entity.chunkSlice);
	}

	public void removeEntity(Entity entity, int chunkSlice) {
		if (chunkSlice < 0) {
			chunkSlice = 0;
		}

		if (chunkSlice >= this.entities.length) {
			chunkSlice = this.entities.length - 1;
		}

		this.entities[chunkSlice].remove(entity);
	}

	public boolean isAboveMaxHeight(int x, int y, int z) {
		return y >= (this.heightmap[z << 4 | x] & 255);
	}

	public BlockEntity getBlockEntity(int x, int y, int z) {
		BlockPos blockPos = new BlockPos(x, y, z);
		BlockEntity blockEntity = this.blockEntities.get(blockPos);
		if (blockEntity == null) {
			int i = this.getBlockId(x, y, z);
			if (!Block.BLOCKS_WITH_ENTITY[i]) {
				return null;
			}

			BlockWithEntity blockWithEntity = (BlockWithEntity)Block.BLOCKS[i];
			blockWithEntity.onPlaced(this.world, this.x * 16 + x, y, this.z * 16 + z);
			blockEntity = this.blockEntities.get(blockPos);
		}

		if (blockEntity != null && blockEntity.isRemoved()) {
			this.blockEntities.remove(blockPos);
			return null;
		} else {
			return blockEntity;
		}
	}

	public void addBlockEntity(BlockEntity blockEntity) {
		int i = blockEntity.x - this.x * 16;
		int j = blockEntity.y;
		int k = blockEntity.z - this.z * 16;
		this.setBlockEntity(i, j, k, blockEntity);
		if (this.loaded) {
			this.world.blockEntities.add(blockEntity);
		}
	}

	public void setBlockEntity(int localX, int y, int localZ, BlockEntity blockEntity) {
		BlockPos blockPos = new BlockPos(localX, y, localZ);
		blockEntity.world = this.world;
		blockEntity.x = this.x * 16 + localX;
		blockEntity.y = y;
		blockEntity.z = this.z * 16 + localZ;
		if (this.getBlockId(localX, y, localZ) != 0 && Block.BLOCKS[this.getBlockId(localX, y, localZ)] instanceof BlockWithEntity) {
			blockEntity.cancelRemoval();
			this.blockEntities.put(blockPos, blockEntity);
		} else {
			System.out.println("Attempted to place a tile entity where there was no entity tile!");
		}
	}

	public void removeBlockEntityAt(int localX, int y, int localZ) {
		BlockPos blockPos = new BlockPos(localX, y, localZ);
		if (this.loaded) {
			BlockEntity blockEntity = this.blockEntities.remove(blockPos);
			if (blockEntity != null) {
				blockEntity.markRemoved();
			}
		}
	}

	public void load() {
		this.loaded = true;
		this.world.processBlockUpdates(this.blockEntities.values());

		for (int i = 0; i < this.entities.length; i++) {
			this.world.addEntities(this.entities[i]);
		}
	}

	public void unload() {
		this.loaded = false;

		for (BlockEntity blockEntity : this.blockEntities.values()) {
			blockEntity.markRemoved();
		}

		for (int i = 0; i < this.entities.length; i++) {
			this.world.unloadEntities(this.entities[i]);
		}
	}

	public void markDirty() {
		this.dirty = true;
	}

	public void collectOtherEntities(Entity except, Box box, List<Entity> result) {
		int i = MathHelper.floor((box.minY - 2.0) / 16.0);
		int j = MathHelper.floor((box.maxY + 2.0) / 16.0);
		if (i < 0) {
			i = 0;
		}

		if (j >= this.entities.length) {
			j = this.entities.length - 1;
		}

		for (int k = i; k <= j; k++) {
			List list = this.entities[k];

			for (int l = 0; l < list.size(); l++) {
				Entity entity = (Entity)list.get(l);
				if (entity != except && entity.boundingBox.intersects(box)) {
					result.add(entity);
				}
			}
		}
	}

	public <T extends Entity> void collectEntitiesByClass(Class<? extends T> entityClass, Box box, List<T> result) {
		int i = MathHelper.floor((box.minY - 2.0) / 16.0);
		int j = MathHelper.floor((box.maxY + 2.0) / 16.0);
		if (i < 0) {
			i = 0;
		}

		if (j >= this.entities.length) {
			j = this.entities.length - 1;
		}

		for (int k = i; k <= j; k++) {
			List list = this.entities[k];

			for (int l = 0; l < list.size(); l++) {
				Entity entity = (Entity)list.get(l);
				if (entityClass.isAssignableFrom(entity.getClass()) && entity.boundingBox.intersects(box)) {
					result.add(entity);
				}
			}
		}
	}

	public boolean shouldSave(boolean saveEntities) {
		if (this.empty) {
			return false;
		}

		if (saveEntities) {
			if (this.lastSaveHadEntities && this.world.getTime() != this.lastSaveTime) {
				return true;
			}
		} else if (this.lastSaveHadEntities && this.world.getTime() >= this.lastSaveTime + 600L) {
			return true;
		}

		return this.dirty;
	}

	@Environment(EnvType.CLIENT)
	public int loadFromPacket(byte[] bytes, int minX, int minY, int minZ, int maxX, int maxY, int maxZ, int offset) {
		for (int i = minX; i < maxX; i++) {
			for (int j = minZ; j < maxZ; j++) {
				int n = i << 11 | j << 7 | minY;
				int r = maxY - minY;
				System.arraycopy(bytes, offset, this.blocks, n, r);
				offset += r;
			}
		}

		this.populateHeightMapOnly();

		for (int var13 = minX; var13 < maxX; var13++) {
			for (int k = minZ; k < maxZ; k++) {
				int o = (var13 << 11 | k << 7 | minY) >> 1;
				int s = (maxY - minY) / 2;
				System.arraycopy(bytes, offset, this.meta.bytes, o, s);
				offset += s;
			}
		}

		for (int var14 = minX; var14 < maxX; var14++) {
			for (int l = minZ; l < maxZ; l++) {
				int p = (var14 << 11 | l << 7 | minY) >> 1;
				int t = (maxY - minY) / 2;
				System.arraycopy(bytes, offset, this.blockLight.bytes, p, t);
				offset += t;
			}
		}

		for (int var15 = minX; var15 < maxX; var15++) {
			for (int m = minZ; m < maxZ; m++) {
				int q = (var15 << 11 | m << 7 | minY) >> 1;
				int u = (maxY - minY) / 2;
				System.arraycopy(bytes, offset, this.skyLight.bytes, q, u);
				offset += u;
			}
		}

		return offset;
	}

	@Environment(EnvType.SERVER)
	public int toPacket(byte[] bytes, int minX, int minY, int minZ, int maxX, int maxY, int maxZ, int offset) {
		int i = maxX - minX;
		int j = maxY - minY;
		int k = maxZ - minZ;
		if (i * j * k == this.blocks.length) {
			System.arraycopy(this.blocks, 0, bytes, offset, this.blocks.length);
			offset += this.blocks.length;
			System.arraycopy(this.meta.bytes, 0, bytes, offset, this.meta.bytes.length);
			offset += this.meta.bytes.length;
			System.arraycopy(this.blockLight.bytes, 0, bytes, offset, this.blockLight.bytes.length);
			offset += this.blockLight.bytes.length;
			System.arraycopy(this.skyLight.bytes, 0, bytes, offset, this.skyLight.bytes.length);
			return offset + this.skyLight.bytes.length;
		}

		for (int l = minX; l < maxX; l++) {
			for (int m = minZ; m < maxZ; m++) {
				int q = l << 11 | m << 7 | minY;
				int u = maxY - minY;
				System.arraycopy(this.blocks, q, bytes, offset, u);
				offset += u;
			}
		}

		for (int var19 = minX; var19 < maxX; var19++) {
			for (int n = minZ; n < maxZ; n++) {
				int r = (var19 << 11 | n << 7 | minY) >> 1;
				int v = (maxY - minY) / 2;
				System.arraycopy(this.meta.bytes, r, bytes, offset, v);
				offset += v;
			}
		}

		for (int var20 = minX; var20 < maxX; var20++) {
			for (int o = minZ; o < maxZ; o++) {
				int s = (var20 << 11 | o << 7 | minY) >> 1;
				int w = (maxY - minY) / 2;
				System.arraycopy(this.blockLight.bytes, s, bytes, offset, w);
				offset += w;
			}
		}

		for (int var21 = minX; var21 < maxX; var21++) {
			for (int p = minZ; p < maxZ; p++) {
				int t = (var21 << 11 | p << 7 | minY) >> 1;
				int x = (maxY - minY) / 2;
				System.arraycopy(this.skyLight.bytes, t, bytes, offset, x);
				offset += x;
			}
		}

		return offset;
	}

	public Random getSlimeRandom(long scrambler) {
		return new Random(this.world.getSeed() + this.x * this.x * 4987142 + this.x * 5947611 + this.z * this.z * 4392871L + this.z * 389711 ^ scrambler);
	}

	public boolean isEmpty() {
		return false;
	}

	public void fill() {
		BlockSource.fill(this.blocks);
	}
}
