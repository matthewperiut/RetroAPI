package net.minecraft.world.explosion;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public class Explosion {
	public boolean fire = false;
	private Random random = new Random();
	private World world;
	public double x;
	public double y;
	public double z;
	public Entity source;
	public float power;
	public Set<BlockPos> damagedBlocks = new HashSet<>();

	public Explosion(World world, Entity source, double x, double y, double z, float power) {
		this.world = world;
		this.source = source;
		this.power = power;
		this.x = x;
		this.y = y;
		this.z = z;
	}

	public void explode() {
		float f1 = this.power;
		int i2 = 16;

		for (int j3 = 0; j3 < i2; j3++) {
			for (int k4 = 0; k4 < i2; k4++) {
				for (int m6 = 0; m6 < i2; m6++) {
					if (j3 == 0 || j3 == i2 - 1 || k4 == 0 || k4 == i2 - 1 || m6 == 0 || m6 == i2 - 1) {
						double d = j3 / (i2 - 1.0F) * 2.0F - 1.0F;
						double e = k4 / (i2 - 1.0F) * 2.0F - 1.0F;
						double f14 = m6 / (i2 - 1.0F) * 2.0F - 1.0F;
						double g18 = Math.sqrt(d * d + e * e + f14 * f14);
						d /= g18;
						e /= g18;
						f14 /= g18;
						float g23 = this.power * (0.7F + this.world.random.nextFloat() * 0.6F);
						double i25 = this.x;
						double k29 = this.y;
						double m33 = this.z;

						for (float h35 = 0.3F; g23 > 0.0F; g23 -= h35 * 0.75F) {
							int y = MathHelper.floor(i25);
							int z = MathHelper.floor(k29);
							int a = MathHelper.floor(m33);
							int b = this.world.getBlockId(y, z, a);
							if (b > 0) {
								g23 -= (Block.BLOCKS[b].getBlastResistance(this.source) + 0.3F) * h35;
							}

							if (g23 > 0.0F) {
								this.damagedBlocks.add(new BlockPos(y, z, a));
							}

							i25 += d * h35;
							k29 += e * h35;
							m33 += f14 * h35;
						}
					}
				}
			}
		}

		this.power *= 2.0F;
		int var29 = MathHelper.floor(this.x - this.power - 1.0);
		int l5 = MathHelper.floor(this.x + this.power + 1.0);
		int n7 = MathHelper.floor(this.y - this.power - 1.0);
		int o9 = MathHelper.floor(this.y + this.power + 1.0);
		int p10 = MathHelper.floor(this.z - this.power - 1.0);
		int q12 = MathHelper.floor(this.z + this.power + 1.0);
		List list = this.world.getEntities(this.source, Box.createCached(var29, n7, p10, l5, o9, q12));
		Vec3d vec3d = Vec3d.createCached(this.x, this.y, this.z);

		for (int r16 = 0; r16 < list.size(); r16++) {
			Entity entity = (Entity)list.get(r16);
			double h21 = entity.getDistance(this.x, this.y, this.z) / this.power;
			if (h21 <= 1.0) {
				double j26 = entity.x - this.x;
				double l30 = entity.y - this.y;
				double n34 = entity.z - this.z;
				double o36 = MathHelper.sqrt(j26 * j26 + l30 * l30 + n34 * n34);
				j26 /= o36;
				l30 /= o36;
				n34 /= o36;
				double p39 = this.world.getVisibilityRatio(vec3d, entity.boundingBox);
				double q42 = (1.0 - h21) * p39;
				entity.damage(this.source, (int)((q42 * q42 + q42) / 2.0 * 8.0 * this.power + 1.0));
				double r43 = q42;
				entity.velocityX += j26 * r43;
				entity.velocityY += l30 * r43;
				entity.velocityZ += n34 * r43;
			}
		}

		this.power = f1;
		ArrayList arrayList = new ArrayList();
		arrayList.addAll(this.damagedBlocks);
		if (this.fire) {
			for (int s = arrayList.size() - 1; s >= 0; s--) {
				BlockPos blockPos = (BlockPos)arrayList.get(s);
				int t = blockPos.x;
				int u = blockPos.y;
				int v = blockPos.z;
				int w = this.world.getBlockId(t, u, v);
				int x = this.world.getBlockId(t, u - 1, v);
				if (w == 0 && Block.BLOCKS_OPAQUE[x] && this.random.nextInt(3) == 0) {
					this.world.setBlock(t, u, v, Block.FIRE.id);
				}
			}
		}
	}

	public void playExplosionSound(boolean addParticles) {
		this.world.playSound(this.x, this.y, this.z, "random.explode", 4.0F, (1.0F + (this.world.random.nextFloat() - this.world.random.nextFloat()) * 0.2F) * 0.7F);
		ArrayList arrayList = new ArrayList();
		arrayList.addAll(this.damagedBlocks);

		for (int i3 = arrayList.size() - 1; i3 >= 0; i3--) {
			BlockPos blockPos = (BlockPos)arrayList.get(i3);
			int j5 = blockPos.x;
			int k6 = blockPos.y;
			int l = blockPos.z;
			int m = this.world.getBlockId(j5, k6, l);
			if (addParticles) {
				double d = j5 + this.world.random.nextFloat();
				double e = k6 + this.world.random.nextFloat();
				double f = l + this.world.random.nextFloat();
				double g = d - this.x;
				double h = e - this.y;
				double i14 = f - this.z;
				double j15 = MathHelper.sqrt(g * g + h * h + i14 * i14);
				g /= j15;
				h /= j15;
				i14 /= j15;
				double k16 = 0.5 / (j15 / this.power + 0.1);
				k16 *= this.world.random.nextFloat() * this.world.random.nextFloat() + 0.3F;
				g *= k16;
				h *= k16;
				i14 *= k16;
				this.world.addParticle("explode", (d + this.x * 1.0) / 2.0, (e + this.y * 1.0) / 2.0, (f + this.z * 1.0) / 2.0, g, h, i14);
				this.world.addParticle("smoke", d, e, f, g, h, i14);
			}

			if (m > 0) {
				Block.BLOCKS[m].dropStacks(this.world, j5, k6, l, this.world.getBlockMeta(j5, k6, l), 0.3F);
				this.world.setBlock(j5, k6, l, 0);
				Block.BLOCKS[m].onDestroyedByExplosion(this.world, j5, k6, l);
			}
		}
	}
}
