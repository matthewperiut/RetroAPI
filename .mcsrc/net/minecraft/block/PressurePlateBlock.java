package net.minecraft.block;

import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

public class PressurePlateBlock extends Block {
	private PressurePlateActivationRule activationRule;

	protected PressurePlateBlock(int id, int textureId, PressurePlateActivationRule activationRule, Material material) {
		super(id, textureId, material);
		this.activationRule = activationRule;
		this.setTickRandomly(true);
		float f = 0.0625F;
		this.setBoundingBox(f, 0.0F, f, 1.0F - f, 0.03125F, 1.0F - f);
	}

	@Override
	public int getTickRate() {
		return 20;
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

	@Override
	public boolean canPlaceAt(World world, int x, int y, int z) {
		return world.shouldSuffocate(x, y - 1, z);
	}

	@Override
	public void onPlaced(World world, int x, int y, int z) {
	}

	@Override
	public void neighborUpdate(World world, int x, int y, int z, int id) {
		int i = 0;
		if (!world.shouldSuffocate(x, y - 1, z)) {
			i = 1;
		}

		if (i != 0) {
			this.dropStacks(world, x, y, z, world.getBlockMeta(x, y, z));
			world.setBlock(x, y, z, 0);
		}
	}

	@Override
	public void onTick(World world, int x, int y, int z, Random random) {
		if (!world.isRemote) {
			if (world.getBlockMeta(x, y, z) != 0) {
				this.updatePlateState(world, x, y, z);
			}
		}
	}

	@Override
	public void onEntityCollision(World world, int x, int y, int z, Entity entity) {
		if (!world.isRemote) {
			if (world.getBlockMeta(x, y, z) != 1) {
				this.updatePlateState(world, x, y, z);
			}
		}
	}

	private void updatePlateState(World world, int x, int y, int z) {
		int i = world.getBlockMeta(x, y, z) == 1 ? 1 : 0;
		int j = 0;
		float f = 0.125F;
		Object object = null;
		if (this.activationRule == PressurePlateActivationRule.EVERYTHING) {
			object = world.getEntities(null, Box.createCached(x + f, y, z + f, x + 1 - f, y + 0.25, z + 1 - f));
		}

		if (this.activationRule == PressurePlateActivationRule.MOBS) {
			object = world.collectEntitiesByClass(LivingEntity.class, Box.createCached(x + f, y, z + f, x + 1 - f, y + 0.25, z + 1 - f));
		}

		if (this.activationRule == PressurePlateActivationRule.PLAYERS) {
			object = world.collectEntitiesByClass(PlayerEntity.class, Box.createCached(x + f, y, z + f, x + 1 - f, y + 0.25, z + 1 - f));
		}

		if (object.size() > 0) {
			j = 1;
		}

		if (j != 0 && i == 0) {
			world.setBlockMeta(x, y, z, 1);
			world.notifyNeighbors(x, y, z, this.id);
			world.notifyNeighbors(x, y - 1, z, this.id);
			world.setBlocksDirty(x, y, z, x, y, z);
			world.playSound(x + 0.5, y + 0.1, z + 0.5, "random.click", 0.3F, 0.6F);
		}

		if (j == 0 && i != 0) {
			world.setBlockMeta(x, y, z, 0);
			world.notifyNeighbors(x, y, z, this.id);
			world.notifyNeighbors(x, y - 1, z, this.id);
			world.setBlocksDirty(x, y, z, x, y, z);
			world.playSound(x + 0.5, y + 0.1, z + 0.5, "random.click", 0.3F, 0.5F);
		}

		if (j != 0) {
			world.scheduleBlockUpdate(x, y, z, this.id, this.getTickRate());
		}
	}

	@Override
	public void onBreak(World world, int x, int y, int z) {
		int i = world.getBlockMeta(x, y, z);
		if (i > 0) {
			world.notifyNeighbors(x, y, z, this.id);
			world.notifyNeighbors(x, y - 1, z, this.id);
		}

		super.onBreak(world, x, y, z);
	}

	@Override
	public void updateBoundingBox(BlockView blockView, int x, int y, int z) {
		int i = blockView.getBlockMeta(x, y, z) == 1 ? 1 : 0;
		float f = 0.0625F;
		if (i != 0) {
			this.setBoundingBox(f, 0.0F, f, 1.0F - f, 0.03125F, 1.0F - f);
		} else {
			this.setBoundingBox(f, 0.0F, f, 1.0F - f, 0.0625F, 1.0F - f);
		}
	}

	@Override
	public boolean isPoweringSide(BlockView blockView, int x, int y, int z, int side) {
		return blockView.getBlockMeta(x, y, z) > 0;
	}

	@Override
	public boolean isStrongPoweringSide(World world, int x, int y, int z, int side) {
		return world.getBlockMeta(x, y, z) == 0 ? false : side == 1;
	}

	@Override
	public boolean canEmitRedstonePower() {
		return true;
	}

	@Environment(EnvType.CLIENT)
	@Override
	public void setupRenderBoundingBox() {
		float f = 0.5F;
		float g = 0.125F;
		float h = 0.5F;
		this.setBoundingBox(0.5F - f, 0.5F - g, 0.5F - h, 0.5F + f, 0.5F + g, 0.5F + h);
	}

	@Override
	public int getPistonBehavior() {
		return 1;
	}
}
