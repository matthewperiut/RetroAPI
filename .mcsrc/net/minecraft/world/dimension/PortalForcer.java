package net.minecraft.world.dimension;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

public class PortalForcer {
	private Random random = new Random();

	public void moveToPortal(World world, Entity entity) {
		if (!this.teleportToValidPortal(world, entity)) {
			this.createPortal(world, entity);
			this.teleportToValidPortal(world, entity);
		}
	}

	public boolean teleportToValidPortal(World world, Entity entity) {
		int i3 = 128;
		double d = -1.0;
		int j5 = 0;
		int k6 = 0;
		int l = 0;
		int m = MathHelper.floor(entity.x);
		int n = MathHelper.floor(entity.z);

		for (int o = m - i3; o <= m + i3; o++) {
			double e = o + 0.5 - entity.x;

			for (int r = n - i3; r <= n + i3; r++) {
				double g = r + 0.5 - entity.z;

				for (int s = 127; s >= 0; s--) {
					if (world.getBlockId(o, s, r) == Block.NETHER_PORTAL.id) {
						while (world.getBlockId(o, s - 1, r) == Block.NETHER_PORTAL.id) {
							s--;
						}

						double i19 = s + 0.5 - entity.y;
						double k21 = e * e + i19 * i19 + g * g;
						if (d < 0.0 || k21 < d) {
							d = k21;
							j5 = o;
							k6 = s;
							l = r;
						}
					}
				}
			}
		}

		if (d >= 0.0) {
			int var22 = j5;
			int p = k6;
			int q = l;
			double f = var22 + 0.5;
			double h = p + 0.5;
			double j20 = q + 0.5;
			if (world.getBlockId(var22 - 1, p, q) == Block.NETHER_PORTAL.id) {
				f -= 0.5;
			}

			if (world.getBlockId(var22 + 1, p, q) == Block.NETHER_PORTAL.id) {
				f += 0.5;
			}

			if (world.getBlockId(var22, p, q - 1) == Block.NETHER_PORTAL.id) {
				j20 -= 0.5;
			}

			if (world.getBlockId(var22, p, q + 1) == Block.NETHER_PORTAL.id) {
				j20 += 0.5;
			}

			entity.setPositionAndAnglesKeepPrevAngles(f, h, j20, entity.yaw, 0.0F);
			entity.velocityX = entity.velocityY = entity.velocityZ = 0.0;
			return true;
		} else {
			return false;
		}
	}

	public boolean createPortal(World world, Entity entity) {
		int i3 = 16;
		double d4 = -1.0;
		int j5 = MathHelper.floor(entity.x);
		int k6 = MathHelper.floor(entity.y);
		int l7 = MathHelper.floor(entity.z);
		int m = j5;
		int n = k6;
		int o = l7;
		int p = 0;
		int q = this.random.nextInt(4);

		for (int r = j5 - i3; r <= j5 + i3; r++) {
			double e14 = r + 0.5 - entity.x;

			for (int u = l7 - i3; u <= l7 + i3; u++) {
				double g21 = u + 0.5 - entity.z;

				label296:
				for (int z = 127; z >= 0; z--) {
					if (world.isAir(r, z, u)) {
						while (z > 0 && world.isAir(r, z - 1, u)) {
							z--;
						}

						for (int d29 = q; d29 < q + 4; d29++) {
							int h33 = d29 % 2;
							int im = 1 - h33;
							if (d29 % 4 >= 2) {
								h33 = -h33;
								im = -im;
							}

							for (int ir = 0; ir < 3; ir++) {
								for (int iw = 0; iw < 4; iw++) {
									for (int ib = -1; ib < 4; ib++) {
										int if = r + (iw - 1) * h33 + ir * im;
										int ih = z + ib;
										int jj = u + (iw - 1) * im - ir * h33;
										if (ib < 0 && !world.getMaterial(if, ih, jj).isSolid() || ib >= 0 && !world.isAir(if, ih, jj)) {
											continue label296;
										}
									}
								}
							}

							double i44 = z + 0.5 - entity.y;
							double k56 = e14 * e14 + i44 * i44 + g21 * g21;
							if (d4 < 0.0 || k56 < d4) {
								d4 = k56;
								m = r;
								n = z;
								o = u;
								p = d29 % 4;
							}
						}
					}
				}
			}
		}

		if (d4 < 0.0) {
			for (int var30 = j5 - i3; var30 <= j5 + i3; var30++) {
				double f15 = var30 + 0.5 - entity.x;

				for (int v = l7 - i3; v <= l7 + i3; v++) {
					double h22 = v + 0.5 - entity.z;

					label233:
					for (int a = 127; a >= 0; a--) {
						if (world.isAir(var30, a, v)) {
							while (world.isAir(var30, a - 1, v)) {
								a--;
							}

							for (int e30 = q; e30 < q + 2; e30++) {
								int ii = e30 % 2;
								int in = 1 - ii;

								for (int is = 0; is < 4; is++) {
									for (int ix = -1; ix < 4; ix++) {
										int ic = var30 + (is - 1) * ii;
										int ig = a + ix;
										int ji = v + (is - 1) * in;
										if (ix < 0 && !world.getMaterial(ic, ig, ji).isSolid() || ix >= 0 && !world.isAir(ic, ig, ji)) {
											continue label233;
										}
									}
								}

								double j46 = a + 0.5 - entity.y;
								double l58 = f15 * f15 + j46 * j46 + h22 * h22;
								if (d4 < 0.0 || l58 < d4) {
									d4 = l58;
									m = var30;
									n = a;
									o = v;
									p = e30 % 2;
								}
							}
						}
					}
				}
			}
		}

		int var31 = p;
		int s = m;
		int t = n;
		int w = o;
		int x = var31 % 2;
		int y = 1 - x;
		if (var31 % 4 >= 2) {
			x = -x;
			y = -y;
		}

		if (d4 < 0.0) {
			if (n < 70) {
				n = 70;
			}

			if (n > 118) {
				n = 118;
			}

			t = n;

			for (int b = -1; b <= 1; b++) {
				for (int f31 = 1; f31 < 3; f31++) {
					for (int ij = -1; ij < 3; ij++) {
						int io = s + (f31 - 1) * x + b * y;
						int it = t + ij;
						int iy = w + (f31 - 1) * y - b * x;
						int id = ij < 0 ? 1 : 0;
						world.setBlock(io, it, iy, id != 0 ? Block.OBSIDIAN.id : 0);
					}
				}
			}
		}

		for (int c = 0; c < 4; c++) {
			world.pauseTicking = true;

			for (int g32 = 0; g32 < 4; g32++) {
				for (int ik = -1; ik < 4; ik++) {
					int ip = s + (g32 - 1) * x;
					int iu = t + ik;
					int iz = w + (g32 - 1) * y;
					int ie = g32 != 0 && g32 != 3 && ik != -1 && ik != 3 ? 0 : 1;
					world.setBlock(ip, iu, iz, ie != 0 ? Block.OBSIDIAN.id : Block.NETHER_PORTAL.id);
				}
			}

			world.pauseTicking = false;

			for (int var44 = 0; var44 < 4; var44++) {
				for (int il = -1; il < 4; il++) {
					int iq = s + (var44 - 1) * x;
					int iv = t + il;
					int ia = w + (var44 - 1) * y;
					world.notifyNeighbors(iq, iv, ia, world.getBlockId(iq, iv, ia));
				}
			}
		}

		return true;
	}
}
