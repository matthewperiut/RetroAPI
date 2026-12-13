package net.minecraft.isom;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.Arrays;
import javax.imageio.ImageIO;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;

@Environment(EnvType.CLIENT)
public class IsomChunkRenderer {
	private float[] colors = new float[768];
	private int[] pixels = new int[5120];
	private int[] height = new int[5120];
	private int[] waterHeight = new int[5120];
	private int[] waterBrightness = new int[5120];
	private int[] depth = new int[34];
	private int[] sprites = new int[768];

	public IsomChunkRenderer() {
		try {
			BufferedImage bufferedImage = ImageIO.read(IsomChunkRenderer.class.getResource("/terrain.png"));
			int[] is = new int[65536];
			bufferedImage.getRGB(0, 0, 256, 256, is, 0, 256);

			for (int j = 0; j < 256; j++) {
				int k = 0;
				int l = 0;
				int m = 0;
				int n = j % 16 * 16;
				int o = j / 16 * 16;
				int p = 0;

				for (int q = 0; q < 16; q++) {
					for (int r = 0; r < 16; r++) {
						int s = is[r + n + (q + o) * 256];
						int t = s >> 24 & 0xFF;
						if (t > 128) {
							k += s >> 16 & 0xFF;
							l += s >> 8 & 0xFF;
							m += s & 0xFF;
							p++;
						}
					}

					if (p == 0) {
						p++;
					}

					this.colors[j * 3 + 0] = k / p;
					this.colors[j * 3 + 1] = l / p;
					this.colors[j * 3 + 2] = m / p;
				}
			}
		} catch (IOException iOException) {
			iOException.printStackTrace();
		}

		for (int i = 0; i < 256; i++) {
			if (Block.BLOCKS[i] != null) {
				this.sprites[i * 3 + 0] = Block.BLOCKS[i].getTexture(1);
				this.sprites[i * 3 + 1] = Block.BLOCKS[i].getTexture(2);
				this.sprites[i * 3 + 2] = Block.BLOCKS[i].getTexture(3);
			}
		}
	}

	public void render(IsomRenderChunk chunk) {
		World world = chunk.world;
		if (world == null) {
			chunk.empty = true;
			chunk.rendered = true;
		} else {
			int i3 = chunk.chunkX * 16;
			int j4 = chunk.chunkZ * 16;
			int k5 = i3 + 16;
			int l6 = j4 + 16;
			Chunk chunk7 = world.getChunk(chunk.chunkX, chunk.chunkZ);
			if (chunk7.isEmpty()) {
				chunk.empty = true;
				chunk.rendered = true;
			} else {
				chunk.empty = false;
				Arrays.fill(this.height, 0);
				Arrays.fill(this.waterHeight, 0);
				Arrays.fill(this.depth, 160);

				for (int m8 = l6 - 1; m8 >= j4; m8--) {
					for (int n9 = k5 - 1; n9 >= i3; n9--) {
						int o10 = n9 - i3;
						int p = m8 - j4;
						int q = o10 + p;
						int r = 1;

						for (int s = 0; s < 128; s++) {
							int t = p - o10 - s + 160 - 16;
							if (t < this.depth[q] || t < this.depth[q + 1]) {
								Block block = Block.BLOCKS[world.getBlockId(n9, s, m8)];
								if (block == null) {
									r = 0;
								} else if (block.material == Material.WATER) {
									int u = world.getBlockId(n9, s + 1, m8);
									if (u == 0 || Block.BLOCKS[u].material != Material.WATER) {
										float g = s / 127.0F * 0.6F + 0.4F;
										float h = world.getLuminance(n9, s + 1, m8) * g;
										if (t >= 0 && t < 160) {
											int z = q + t * 32;
											if (q >= 0 && q <= 32 && this.waterHeight[z] <= s) {
												this.waterHeight[z] = s;
												this.waterBrightness[z] = (int)(h * 127.0F);
											}

											if (q >= -1 && q <= 31 && this.waterHeight[z + 1] <= s) {
												this.waterHeight[z + 1] = s;
												this.waterBrightness[z + 1] = (int)(h * 127.0F);
											}

											r = 0;
										}
									}
								} else {
									if (r != 0) {
										if (t < this.depth[q]) {
											this.depth[q] = t;
										}

										if (t < this.depth[q + 1]) {
											this.depth[q + 1] = t;
										}
									}

									float f = s / 127.0F * 0.6F + 0.4F;
									if (t >= 0 && t < 160) {
										int v = q + t * 32;
										int x = this.sprites[block.id * 3 + 0];
										float i26 = (world.getLuminance(n9, s + 1, m8) * 0.8F + 0.2F) * f;
										int a = x;
										if (q >= 0) {
											float k30 = i26;
											if (this.height[v] <= s) {
												this.height[v] = s;
												this.pixels[v] = 0xFF000000
													| (int)(this.colors[a * 3 + 0] * k30) << 16
													| (int)(this.colors[a * 3 + 1] * k30) << 8
													| (int)(this.colors[a * 3 + 2] * k30);
											}
										}

										if (q < 31) {
											float l31 = i26 * 0.9F;
											if (this.height[v + 1] <= s) {
												this.height[v + 1] = s;
												this.pixels[v + 1] = 0xFF000000
													| (int)(this.colors[a * 3 + 0] * l31) << 16
													| (int)(this.colors[a * 3 + 1] * l31) << 8
													| (int)(this.colors[a * 3 + 2] * l31);
											}
										}
									}

									if (t >= -1 && t < 159) {
										int w = q + (t + 1) * 32;
										int y = this.sprites[block.id * 3 + 1];
										float j27 = world.getLuminance(n9 - 1, s, m8) * 0.8F + 0.2F;
										int b = this.sprites[block.id * 3 + 2];
										float m32 = world.getLuminance(n9, s, m8 + 1) * 0.8F + 0.2F;
										if (q >= 0) {
											float n33 = j27 * f * 0.6F;
											if (this.height[w] <= s - 1) {
												this.height[w] = s - 1;
												this.pixels[w] = 0xFF000000
													| (int)(this.colors[y * 3 + 0] * n33) << 16
													| (int)(this.colors[y * 3 + 1] * n33) << 8
													| (int)(this.colors[y * 3 + 2] * n33);
											}
										}

										if (q < 31) {
											float o34 = m32 * 0.9F * f * 0.4F;
											if (this.height[w + 1] <= s - 1) {
												this.height[w + 1] = s - 1;
												this.pixels[w + 1] = 0xFF000000
													| (int)(this.colors[b * 3 + 0] * o34) << 16
													| (int)(this.colors[b * 3 + 1] * o34) << 8
													| (int)(this.colors[b * 3 + 2] * o34);
											}
										}
									}
								}
							}
						}
					}
				}

				this.postProcess();
				if (chunk.image == null) {
					chunk.image = new BufferedImage(32, 160, 2);
				}

				chunk.image.setRGB(0, 0, 32, 160, this.pixels, 0, 32);
				chunk.rendered = true;
			}
		}
	}

	private void postProcess() {
		for (int i = 0; i < 32; i++) {
			for (int j = 0; j < 160; j++) {
				int k = i + j * 32;
				if (this.height[k] == 0) {
					this.pixels[k] = 0;
				}

				if (this.waterHeight[k] > this.height[k]) {
					int l = this.pixels[k] >> 24 & 0xFF;
					this.pixels[k] = ((this.pixels[k] & 16711422) >> 1) + this.waterBrightness[k];
					if (l < 128) {
						this.pixels[k] = Integer.MIN_VALUE + this.waterBrightness[k] * 2;
					} else {
						this.pixels[k] = this.pixels[k] | 0xFF000000;
					}
				}
			}
		}
	}
}
