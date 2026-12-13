package net.minecraft.world.chunk.light;

import net.minecraft.block.Block;
import net.minecraft.world.LightType;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;

public class LightUpdate {
	public final LightType lightType;
	public int minX;
	public int minY;
	public int minZ;
	public int maxX;
	public int maxY;
	public int maxZ;

	public LightUpdate(LightType lightType, int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
		this.lightType = lightType;
		this.minX = minX;
		this.minY = minY;
		this.minZ = minZ;
		this.maxX = maxX;
		this.maxY = maxY;
		this.maxZ = maxZ;
	}

	public void updateLight(World world) {
		int i = this.maxX - this.minX + 1;
		int j = this.maxY - this.minY + 1;
		int k = this.maxZ - this.minZ + 1;
		int l = i * j * k;
		if (l > 32768) {
			System.out.println("Light too large, skipping!");
		} else {
			int m = 0;
			int n = 0;
			int o = 0;
			int p = 0;

			for (int q = this.minX; q <= this.maxX; q++) {
				for (int r = this.minZ; r <= this.maxZ; r++) {
					int s = q >> 4;
					int t = r >> 4;
					int u = 0;
					if (o != 0 && s == m && t == n) {
						u = p;
					} else {
						u = world.isRegionLoaded(q, 0, r, 1);
						if (u != 0) {
							Chunk chunk = world.getChunk(q >> 4, r >> 4);
							if (chunk.isEmpty()) {
								u = 0;
							}
						}

						p = u;
						m = s;
						n = t;
					}

					if (u != 0) {
						if (this.minY < 0) {
							this.minY = 0;
						}

						if (this.maxY >= 128) {
							this.maxY = 127;
						}

						for (int v = this.minY; v <= this.maxY; v++) {
							int w = world.getBrightness(this.lightType, q, v, r);
							int x = 0;
							int y = world.getBlockId(q, v, r);
							int z = Block.BLOCKS_LIGHT_OPACITY[y];
							if (z == 0) {
								z = 1;
							}

							int a = 0;
							if (this.lightType == LightType.SKY) {
								if (world.isTopY(q, v, r)) {
									a = 15;
								}
							} else if (this.lightType == LightType.BLOCK) {
								a = Block.BLOCKS_LIGHT_LUMINANCE[y];
							}

							if (z >= 15 && a == 0) {
								x = 0;
							} else {
								int b = world.getBrightness(this.lightType, q - 1, v, r);
								int d = world.getBrightness(this.lightType, q + 1, v, r);
								int e = world.getBrightness(this.lightType, q, v - 1, r);
								int f = world.getBrightness(this.lightType, q, v + 1, r);
								int g = world.getBrightness(this.lightType, q, v, r - 1);
								int h = world.getBrightness(this.lightType, q, v, r + 1);
								x = b;
								if (d > x) {
									x = d;
								}

								if (e > x) {
									x = e;
								}

								if (f > x) {
									x = f;
								}

								if (g > x) {
									x = g;
								}

								if (h > x) {
									x = h;
								}

								x -= z;
								if (x < 0) {
									x = 0;
								}

								if (a > x) {
									x = a;
								}
							}

							if (w != x) {
								world.setLight(this.lightType, q, v, r, x);
								int c = x - 1;
								if (c < 0) {
									c = 0;
								}

								world.updateLight(this.lightType, q - 1, v, r, c);
								world.updateLight(this.lightType, q, v - 1, r, c);
								world.updateLight(this.lightType, q, v, r - 1, c);
								if (q + 1 >= this.maxX) {
									world.updateLight(this.lightType, q + 1, v, r, c);
								}

								if (v + 1 >= this.maxY) {
									world.updateLight(this.lightType, q, v + 1, r, c);
								}

								if (r + 1 >= this.maxZ) {
									world.updateLight(this.lightType, q, v, r + 1, c);
								}
							}
						}
					}
				}
			}
		}
	}

	public boolean expand(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
		if (minX >= this.minX && minY >= this.minY && minZ >= this.minZ && maxX <= this.maxX && maxY <= this.maxY && maxZ <= this.maxZ) {
			return true;
		}

		int i = 1;
		if (minX >= this.minX - i && minY >= this.minY - i && minZ >= this.minZ - i && maxX <= this.maxX + i && maxY <= this.maxY + i && maxZ <= this.maxZ + i) {
			int j = this.maxX - this.minX;
			int k = this.maxY - this.minY;
			int l = this.maxZ - this.minZ;
			if (minX > this.minX) {
				minX = this.minX;
			}

			if (minY > this.minY) {
				minY = this.minY;
			}

			if (minZ > this.minZ) {
				minZ = this.minZ;
			}

			if (maxX < this.maxX) {
				maxX = this.maxX;
			}

			if (maxY < this.maxY) {
				maxY = this.maxY;
			}

			if (maxZ < this.maxZ) {
				maxZ = this.maxZ;
			}

			int m = maxX - minX;
			int n = maxY - minY;
			int o = maxZ - minZ;
			int p = j * k * l;
			int q = m * n * o;
			if (q - p <= 2) {
				this.minX = minX;
				this.minY = minY;
				this.minZ = minZ;
				this.maxX = maxX;
				this.maxY = maxY;
				this.maxZ = maxZ;
				return true;
			}
		}

		return false;
	}
}
