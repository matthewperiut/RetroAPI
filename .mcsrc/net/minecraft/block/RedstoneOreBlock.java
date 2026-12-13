package net.minecraft.block;

import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.world.World;

public class RedstoneOreBlock extends Block {
	private boolean lit;

	public RedstoneOreBlock(int id, int textureId, boolean lit) {
		super(id, textureId, Material.STONE);
		if (lit) {
			this.setTickRandomly(true);
		}

		this.lit = (boolean)lit;
	}

	@Override
	public int getTickRate() {
		return 30;
	}

	@Override
	public void onBlockBreakStart(World world, int x, int y, int z, PlayerEntity player) {
		this.light(world, x, y, z);
		super.onBlockBreakStart(world, x, y, z, player);
	}

	@Override
	public void onSteppedOn(World world, int x, int y, int z, Entity entity) {
		this.light(world, x, y, z);
		super.onSteppedOn(world, x, y, z, entity);
	}

	@Override
	public boolean onUse(World world, int x, int y, int z, PlayerEntity player) {
		this.light(world, x, y, z);
		return super.onUse(world, x, y, z, player);
	}

	private void light(World world, int x, int y, int z) {
		this.spawnParticles(world, x, y, z);
		if (this.id == Block.REDSTONE_ORE.id) {
			world.setBlock(x, y, z, Block.LIT_REDSTONE_ORE.id);
		}
	}

	@Override
	public void onTick(World world, int x, int y, int z, Random random) {
		if (this.id == Block.LIT_REDSTONE_ORE.id) {
			world.setBlock(x, y, z, Block.REDSTONE_ORE.id);
		}
	}

	@Override
	public int getDroppedItemId(int blockMeta, Random random) {
		return Item.REDSTONE.id;
	}

	@Override
	public int getDroppedItemCount(Random random) {
		return 4 + random.nextInt(2);
	}

	@Environment(EnvType.CLIENT)
	@Override
	public void randomDisplayTick(World world, int x, int y, int z, Random random) {
		if (this.lit) {
			this.spawnParticles(world, x, y, z);
		}
	}

	private void spawnParticles(World world, int x, int y, int z) {
		Random random = world.random;
		double d = 0.0625;

		for (int i = 0; i < 6; i++) {
			double e = x + random.nextFloat();
			double f = y + random.nextFloat();
			double g = z + random.nextFloat();
			if (i == 0 && !world.isOpaque(x, y + 1, z)) {
				f = y + 1 + d;
			}

			if (i == 1 && !world.isOpaque(x, y - 1, z)) {
				f = y + 0 - d;
			}

			if (i == 2 && !world.isOpaque(x, y, z + 1)) {
				g = z + 1 + d;
			}

			if (i == 3 && !world.isOpaque(x, y, z - 1)) {
				g = z + 0 - d;
			}

			if (i == 4 && !world.isOpaque(x + 1, y, z)) {
				e = x + 1 + d;
			}

			if (i == 5 && !world.isOpaque(x - 1, y, z)) {
				e = x + 0 - d;
			}

			if (e < x || e > x + 1 || f < 0.0 || f > y + 1 || g < z || g > z + 1) {
				world.addParticle("reddust", e, f, g, 0.0, 0.0, 0.0);
			}
		}
	}
}
