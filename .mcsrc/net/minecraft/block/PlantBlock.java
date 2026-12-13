package net.minecraft.block;

import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.material.Material;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;

public class PlantBlock extends Block {
	protected PlantBlock(int id, int textureId) {
		super(id, Material.PLANT);
		this.textureId = textureId;
		this.setTickRandomly(true);
		float f = 0.2F;
		this.setBoundingBox(0.5F - f, 0.0F, 0.5F - f, 0.5F + f, f * 3.0F, 0.5F + f);
	}

	@Override
	public boolean canPlaceAt(World world, int x, int y, int z) {
		return super.canPlaceAt(world, x, y, z) && this.canPlantOnTop(world.getBlockId(x, y - 1, z));
	}

	protected boolean canPlantOnTop(int id) {
		return id == Block.GRASS_BLOCK.id || id == Block.DIRT.id || id == Block.FARMLAND.id;
	}

	@Override
	public void neighborUpdate(World world, int x, int y, int z, int id) {
		super.neighborUpdate(world, x, y, z, id);
		this.breakIfCannotGrow(world, x, y, z);
	}

	@Override
	public void onTick(World world, int x, int y, int z, Random random) {
		this.breakIfCannotGrow(world, x, y, z);
	}

	protected final void breakIfCannotGrow(World world, int x, int y, int z) {
		if (!this.canGrow(world, x, y, z)) {
			this.dropStacks(world, x, y, z, world.getBlockMeta(x, y, z));
			world.setBlock(x, y, z, 0);
		}
	}

	@Override
	public boolean canGrow(World world, int x, int y, int z) {
		return (world.getBrightness(x, y, z) >= 8 || world.hasSkyLight(x, y, z)) && this.canPlantOnTop(world.getBlockId(x, y - 1, z));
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
		return 1;
	}
}
