package net.minecraft.block;

import java.util.ArrayList;
import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

public class StairsBlock extends Block {
	private Block baseBlock;

	protected StairsBlock(int id, Block block) {
		super(id, block.textureId, block.material);
		this.baseBlock = block;
		this.setHardness(block.hardness);
		this.setResistance(block.resistance / 3.0F);
		this.setSoundGroup(block.soundGroup);
		this.setOpacity(255);
	}

	@Override
	public void updateBoundingBox(BlockView blockView, int x, int y, int z) {
		this.setBoundingBox(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
	}

	@Override
	public Box getCollisionShape(World world, int x, int y, int z) {
		return super.getCollisionShape(world, x, y, z);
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
		return 10;
	}

	@Environment(EnvType.CLIENT)
	@Override
	public boolean isSideVisible(BlockView blockView, int x, int y, int z, int side) {
		return super.isSideVisible(blockView, x, y, z, side);
	}

	@Override
	public void addIntersectingBoundingBox(World world, int x, int y, int z, Box box, ArrayList boxes) {
		int i = world.getBlockMeta(x, y, z);
		if (i == 0) {
			this.setBoundingBox(0.0F, 0.0F, 0.0F, 0.5F, 0.5F, 1.0F);
			super.addIntersectingBoundingBox(world, x, y, z, box, boxes);
			this.setBoundingBox(0.5F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
			super.addIntersectingBoundingBox(world, x, y, z, box, boxes);
		} else if (i == 1) {
			this.setBoundingBox(0.0F, 0.0F, 0.0F, 0.5F, 1.0F, 1.0F);
			super.addIntersectingBoundingBox(world, x, y, z, box, boxes);
			this.setBoundingBox(0.5F, 0.0F, 0.0F, 1.0F, 0.5F, 1.0F);
			super.addIntersectingBoundingBox(world, x, y, z, box, boxes);
		} else if (i == 2) {
			this.setBoundingBox(0.0F, 0.0F, 0.0F, 1.0F, 0.5F, 0.5F);
			super.addIntersectingBoundingBox(world, x, y, z, box, boxes);
			this.setBoundingBox(0.0F, 0.0F, 0.5F, 1.0F, 1.0F, 1.0F);
			super.addIntersectingBoundingBox(world, x, y, z, box, boxes);
		} else if (i == 3) {
			this.setBoundingBox(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 0.5F);
			super.addIntersectingBoundingBox(world, x, y, z, box, boxes);
			this.setBoundingBox(0.0F, 0.0F, 0.5F, 1.0F, 0.5F, 1.0F);
			super.addIntersectingBoundingBox(world, x, y, z, box, boxes);
		}

		this.setBoundingBox(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
	}

	@Environment(EnvType.CLIENT)
	@Override
	public void randomDisplayTick(World world, int x, int y, int z, Random random) {
		this.baseBlock.randomDisplayTick(world, x, y, z, random);
	}

	@Override
	public void onBlockBreakStart(World world, int x, int y, int z, PlayerEntity player) {
		this.baseBlock.onBlockBreakStart(world, x, y, z, player);
	}

	@Override
	public void onMetadataChange(World world, int x, int y, int z, int meta) {
		this.baseBlock.onMetadataChange(world, x, y, z, meta);
	}

	@Environment(EnvType.CLIENT)
	@Override
	public float getLuminance(BlockView blockView, int x, int y, int z) {
		return this.baseBlock.getLuminance(blockView, x, y, z);
	}

	@Override
	public float getBlastResistance(Entity entity) {
		return this.baseBlock.getBlastResistance(entity);
	}

	@Environment(EnvType.CLIENT)
	@Override
	public int getRenderLayer() {
		return this.baseBlock.getRenderLayer();
	}

	@Override
	public int getDroppedItemId(int blockMeta, Random random) {
		return this.baseBlock.getDroppedItemId(blockMeta, random);
	}

	@Override
	public int getDroppedItemCount(Random random) {
		return this.baseBlock.getDroppedItemCount(random);
	}

	@Override
	public int getTexture(int side, int meta) {
		return this.baseBlock.getTexture(side, meta);
	}

	@Override
	public int getTexture(int side) {
		return this.baseBlock.getTexture(side);
	}

	@Environment(EnvType.CLIENT)
	@Override
	public int getTextureId(BlockView blockView, int x, int y, int z, int side) {
		return this.baseBlock.getTextureId(blockView, x, y, z, side);
	}

	@Override
	public int getTickRate() {
		return this.baseBlock.getTickRate();
	}

	@Environment(EnvType.CLIENT)
	@Override
	public Box getBoundingBox(World world, int x, int y, int z) {
		return this.baseBlock.getBoundingBox(world, x, y, z);
	}

	@Override
	public void applyVelocity(World world, int x, int y, int z, Entity entity, Vec3d velocity) {
		this.baseBlock.applyVelocity(world, x, y, z, entity, velocity);
	}

	@Override
	public boolean hasCollision() {
		return this.baseBlock.hasCollision();
	}

	@Override
	public boolean hasCollision(int meta, boolean allowLiquids) {
		return this.baseBlock.hasCollision(meta, (boolean)allowLiquids);
	}

	@Override
	public boolean canPlaceAt(World world, int x, int y, int z) {
		return this.baseBlock.canPlaceAt(world, x, y, z);
	}

	@Override
	public void onPlaced(World world, int x, int y, int z) {
		this.neighborUpdate(world, x, y, z, 0);
		this.baseBlock.onPlaced(world, x, y, z);
	}

	@Override
	public void onBreak(World world, int x, int y, int z) {
		this.baseBlock.onBreak(world, x, y, z);
	}

	@Override
	public void dropStacks(World world, int x, int y, int z, int meta, float luck) {
		this.baseBlock.dropStacks(world, x, y, z, meta, luck);
	}

	@Override
	public void onSteppedOn(World world, int x, int y, int z, Entity entity) {
		this.baseBlock.onSteppedOn(world, x, y, z, entity);
	}

	@Override
	public void onTick(World world, int x, int y, int z, Random random) {
		this.baseBlock.onTick(world, x, y, z, random);
	}

	@Override
	public boolean onUse(World world, int x, int y, int z, PlayerEntity player) {
		return this.baseBlock.onUse(world, x, y, z, player);
	}

	@Override
	public void onDestroyedByExplosion(World world, int x, int y, int z) {
		this.baseBlock.onDestroyedByExplosion(world, x, y, z);
	}

	@Override
	public void onPlaced(World world, int x, int y, int z, LivingEntity placer) {
		int i = MathHelper.floor(placer.yaw * 4.0F / 360.0F + 0.5) & 3;
		if (i == 0) {
			world.setBlockMeta(x, y, z, 2);
		}

		if (i == 1) {
			world.setBlockMeta(x, y, z, 1);
		}

		if (i == 2) {
			world.setBlockMeta(x, y, z, 3);
		}

		if (i == 3) {
			world.setBlockMeta(x, y, z, 0);
		}
	}
}
