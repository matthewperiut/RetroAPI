package net.minecraft.world;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.material.Material;
import net.minecraft.world.biome.source.BiomeSource;
import net.minecraft.world.chunk.Chunk;

public class WorldRegion implements BlockView {
	private int chunkX;
	private int chunkZ;
	private Chunk[][] chunks;
	private World world;

	public WorldRegion(World world, int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
		this.world = world;
		this.chunkX = minX >> 4;
		this.chunkZ = minZ >> 4;
		int i = maxX >> 4;
		int j = maxZ >> 4;
		this.chunks = new Chunk[i - this.chunkX + 1][j - this.chunkZ + 1];

		for (int k = this.chunkX; k <= i; k++) {
			for (int l = this.chunkZ; l <= j; l++) {
				this.chunks[k - this.chunkX][l - this.chunkZ] = world.getChunk(k, l);
			}
		}
	}

	@Override
	public int getBlockId(int x, int y, int z) {
		if (y < 0) {
			return 0;
		} else if (y >= 128) {
			return 0;
		} else {
			int i = (x >> 4) - this.chunkX;
			int j = (z >> 4) - this.chunkZ;
			if (i >= 0 && i < this.chunks.length && j >= 0 && j < this.chunks[i].length) {
				Chunk chunk = this.chunks[i][j];
				return chunk == null ? 0 : chunk.getBlockId(x & 15, y, z & 15);
			} else {
				return 0;
			}
		}
	}

	@Override
	public BlockEntity getBlockEntity(int x, int y, int z) {
		int i = (x >> 4) - this.chunkX;
		int j = (z >> 4) - this.chunkZ;
		return this.chunks[i][j].getBlockEntity(x & 15, y, z & 15);
	}

	@Environment(EnvType.CLIENT)
	@Override
	public float getNaturalBrightness(int x, int y, int z, int blockLight) {
		int i = this.getRawBrightness(x, y, z);
		if (i < blockLight) {
			i = blockLight;
		}

		return this.world.dimension.lightLevelToLuminance[i];
	}

	@Environment(EnvType.CLIENT)
	@Override
	public float getLuminance(int x, int y, int z) {
		return this.world.dimension.lightLevelToLuminance[this.getRawBrightness(x, y, z)];
	}

	@Environment(EnvType.CLIENT)
	public int getRawBrightness(int x, int y, int z) {
		return this.getRawBrightness(x, y, z, true);
	}

	@Environment(EnvType.CLIENT)
	public int getRawBrightness(int x, int y, int z, boolean useNeighborLight) {
		if (x >= -32000000 && z >= -32000000 && x < 32000000 && z <= 32000000) {
			if (useNeighborLight) {
				int i = this.getBlockId(x, y, z);
				if (i == Block.SLAB.id || i == Block.FARMLAND.id || i == Block.WOODEN_STAIRS.id || i == Block.COBBLESTONE_STAIRS.id) {
					int l = this.getRawBrightness(x, y + 1, z, false);
					int n = this.getRawBrightness(x + 1, y, z, false);
					int o = this.getRawBrightness(x - 1, y, z, false);
					int p = this.getRawBrightness(x, y, z + 1, false);
					int q = this.getRawBrightness(x, y, z - 1, false);
					if (n > l) {
						l = n;
					}

					if (o > l) {
						l = o;
					}

					if (p > l) {
						l = p;
					}

					if (q > l) {
						l = q;
					}

					return l;
				}
			}

			if (y < 0) {
				return 0;
			}

			if (y >= 128) {
				int j = 15 - this.world.ambientDarkness;
				if (j < 0) {
					j = 0;
				}

				return j;
			} else {
				int k = (x >> 4) - this.chunkX;
				int m = (z >> 4) - this.chunkZ;
				return this.chunks[k][m].getLight(x & 15, y, z & 15, this.world.ambientDarkness);
			}
		} else {
			return 15;
		}
	}

	@Override
	public int getBlockMeta(int x, int y, int z) {
		if (y < 0) {
			return 0;
		}

		if (y >= 128) {
			return 0;
		}

		int i = (x >> 4) - this.chunkX;
		int j = (z >> 4) - this.chunkZ;
		return this.chunks[i][j].getBlockMeta(x & 15, y, z & 15);
	}

	@Override
	public Material getMaterial(int x, int y, int z) {
		int i = this.getBlockId(x, y, z);
		return i == 0 ? Material.AIR : Block.BLOCKS[i].material;
	}

	@Environment(EnvType.CLIENT)
	@Override
	public BiomeSource getBiomeSource() {
		return this.world.getBiomeSource();
	}

	@Environment(EnvType.CLIENT)
	@Override
	public boolean isOpaque(int x, int y, int z) {
		Block block = Block.BLOCKS[this.getBlockId(x, y, z)];
		return block == null ? false : block.isOpaque();
	}

	@Override
	public boolean shouldSuffocate(int x, int y, int z) {
		Block block = Block.BLOCKS[this.getBlockId(x, y, z)];
		return block == null ? false : block.material.blocksMovement() && block.isFullCube();
	}
}
