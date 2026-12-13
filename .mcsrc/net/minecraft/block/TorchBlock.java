package net.minecraft.block;

import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.material.Material;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public class TorchBlock extends Block {
	protected TorchBlock(int id, int textureId) {
		super(id, textureId, Material.PISTON_BREAKABLE);
		this.setTickRandomly(true);
	}

	@Override
	public Box getCollisionShape(World world, int x, int y, int z) {
		return null;
	}

	@Override
	public boolean isOpaque() {
		return false;
	}

	@Override
	public boolean isFullCube() {
		return false;
	}

	@Environment(EnvType.CLIENT)
	@Override
	public int getRenderType() {
		return 2;
	}

	private boolean canPlaceOn(World world, int x, int y, int z) {
		return world.shouldSuffocate(x, y, z) || world.getBlockId(x, y, z) == Block.FENCE.id;
	}

	@Override
	public boolean canPlaceAt(World world, int x, int y, int z) {
		if (world.shouldSuffocate(x - 1, y, z)) {
			return true;
		} else if (world.shouldSuffocate(x + 1, y, z)) {
			return true;
		} else if (world.shouldSuffocate(x, y, z - 1)) {
			return true;
		} else {
			return world.shouldSuffocate(x, y, z + 1) ? true : this.canPlaceOn(world, x, y - 1, z);
		}
	}

	@Override
	public void onPlaced(World world, int x, int y, int z, int direction) {
		int i = world.getBlockMeta(x, y, z);
		if (direction == 1 && this.canPlaceOn(world, x, y - 1, z)) {
			i = 5;
		}

		if (direction == 2 && world.shouldSuffocate(x, y, z + 1)) {
			i = 4;
		}

		if (direction == 3 && world.shouldSuffocate(x, y, z - 1)) {
			i = 3;
		}

		if (direction == 4 && world.shouldSuffocate(x + 1, y, z)) {
			i = 2;
		}

		if (direction == 5 && world.shouldSuffocate(x - 1, y, z)) {
			i = 1;
		}

		world.setBlockMeta(x, y, z, i);
	}

	@Override
	public void onTick(World world, int x, int y, int z, Random random) {
		super.onTick(world, x, y, z, random);
		if (world.getBlockMeta(x, y, z) == 0) {
			this.onPlaced(world, x, y, z);
		}
	}

	@Override
	public void onPlaced(World world, int x, int y, int z) {
		if (world.shouldSuffocate(x - 1, y, z)) {
			world.setBlockMeta(x, y, z, 1);
		} else if (world.shouldSuffocate(x + 1, y, z)) {
			world.setBlockMeta(x, y, z, 2);
		} else if (world.shouldSuffocate(x, y, z - 1)) {
			world.setBlockMeta(x, y, z, 3);
		} else if (world.shouldSuffocate(x, y, z + 1)) {
			world.setBlockMeta(x, y, z, 4);
		} else if (this.canPlaceOn(world, x, y - 1, z)) {
			world.setBlockMeta(x, y, z, 5);
		}

		this.breakIfCannotPlaceAt(world, x, y, z);
	}

	@Override
	public void neighborUpdate(World world, int x, int y, int z, int id) {
		if (this.breakIfCannotPlaceAt(world, x, y, z)) {
			int i = world.getBlockMeta(x, y, z);
			int j = 0;
			if (!world.shouldSuffocate(x - 1, y, z) && i == 1) {
				j = 1;
			}

			if (!world.shouldSuffocate(x + 1, y, z) && i == 2) {
				j = 1;
			}

			if (!world.shouldSuffocate(x, y, z - 1) && i == 3) {
				j = 1;
			}

			if (!world.shouldSuffocate(x, y, z + 1) && i == 4) {
				j = 1;
			}

			if (!this.canPlaceOn(world, x, y - 1, z) && i == 5) {
				j = 1;
			}

			if (j != 0) {
				this.dropStacks(world, x, y, z, world.getBlockMeta(x, y, z));
				world.setBlock(x, y, z, 0);
			}
		}
	}

	private boolean breakIfCannotPlaceAt(World world, int x, int y, int z) {
		if (!this.canPlaceAt(world, x, y, z)) {
			this.dropStacks(world, x, y, z, world.getBlockMeta(x, y, z));
			world.setBlock(x, y, z, 0);
			return false;
		} else {
			return true;
		}
	}

	@Override
	public HitResult raycast(World world, int x, int y, int z, Vec3d startPos, Vec3d endPos) {
		int i = world.getBlockMeta(x, y, z) & 7;
		float f = 0.15F;
		if (i == 1) {
			this.setBoundingBox(0.0F, 0.2F, 0.5F - f, f * 2.0F, 0.8F, 0.5F + f);
		} else if (i == 2) {
			this.setBoundingBox(1.0F - f * 2.0F, 0.2F, 0.5F - f, 1.0F, 0.8F, 0.5F + f);
		} else if (i == 3) {
			this.setBoundingBox(0.5F - f, 0.2F, 0.0F, 0.5F + f, 0.8F, f * 2.0F);
		} else if (i == 4) {
			this.setBoundingBox(0.5F - f, 0.2F, 1.0F - f * 2.0F, 0.5F + f, 0.8F, 1.0F);
		} else {
			f = 0.1F;
			this.setBoundingBox(0.5F - f, 0.0F, 0.5F - f, 0.5F + f, 0.6F, 0.5F + f);
		}

		return super.raycast(world, x, y, z, startPos, endPos);
	}

	@Environment(EnvType.CLIENT)
	@Override
	public void randomDisplayTick(World world, int x, int y, int z, Random random) {
		int i = world.getBlockMeta(x, y, z);
		double d = x + 0.5F;
		double e = y + 0.7F;
		double f = z + 0.5F;
		double g = 0.22F;
		double h = 0.27F;
		if (i == 1) {
			world.addParticle("smoke", d - h, e + g, f, 0.0, 0.0, 0.0);
			world.addParticle("flame", d - h, e + g, f, 0.0, 0.0, 0.0);
		} else if (i == 2) {
			world.addParticle("smoke", d + h, e + g, f, 0.0, 0.0, 0.0);
			world.addParticle("flame", d + h, e + g, f, 0.0, 0.0, 0.0);
		} else if (i == 3) {
			world.addParticle("smoke", d, e + g, f - h, 0.0, 0.0, 0.0);
			world.addParticle("flame", d, e + g, f - h, 0.0, 0.0, 0.0);
		} else if (i == 4) {
			world.addParticle("smoke", d, e + g, f + h, 0.0, 0.0, 0.0);
			world.addParticle("flame", d, e + g, f + h, 0.0, 0.0, 0.0);
		} else {
			world.addParticle("smoke", d, e, f, 0.0, 0.0, 0.0);
			world.addParticle("flame", d, e, f, 0.0, 0.0, 0.0);
		}
	}
}
