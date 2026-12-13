package net.minecraft.world.gen.carver;

import java.util.Random;
import net.minecraft.world.World;
import net.minecraft.world.chunk.ChunkSource;

public class Carver {
	protected int range = 8;
	protected Random random = new Random();

	public void carve(ChunkSource source, World world, int chunkX, int chunkZ, byte[] blocks) {
		int i = this.range;
		this.random.setSeed(world.getSeed());
		long l = this.random.nextLong() / 2L * 2L + 1L;
		long m = this.random.nextLong() / 2L * 2L + 1L;

		for (int j = chunkX - i; j <= chunkX + i; j++) {
			for (int k = chunkZ - i; k <= chunkZ + i; k++) {
				this.random.setSeed(j * l + k * m ^ world.getSeed());
				this.carve(world, j, k, chunkX, chunkZ, blocks);
			}
		}
	}

	protected void carve(World world, int startChunkX, int startChunkZ, int chunkX, int chunkZ, byte[] blocks) {
	}
}
