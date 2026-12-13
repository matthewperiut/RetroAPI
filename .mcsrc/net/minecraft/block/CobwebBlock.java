package net.minecraft.block;

import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.item.Item;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;

public class CobwebBlock extends Block {
	public CobwebBlock(int id, int texturePosition) {
		super(id, texturePosition, Material.COBWEB);
	}

	@Override
	public void onEntityCollision(World world, int x, int y, int z, Entity entity) {
		entity.slowed = true;
	}

	@Override
	public boolean isOpaque() {
		return false;
	}

	@Override
	public Box getCollisionShape(World world, int x, int y, int z) {
		return null;
	}

	@Environment(EnvType.CLIENT)
	@Override
	public int getRenderType() {
		return 1;
	}

	@Override
	public boolean isFullCube() {
		return false;
	}

	@Override
	public int getDroppedItemId(int blockMeta, Random random) {
		return Item.STRING.id;
	}
}
