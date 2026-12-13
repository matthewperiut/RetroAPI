package net.minecraft.block;

import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;

public class SoulSandBlock extends Block {
	public SoulSandBlock(int id, int textureId) {
		super(id, textureId, Material.SAND);
	}

	@Override
	public Box getCollisionShape(World world, int x, int y, int z) {
		float f = 0.125F;
		return Box.createCached(x, y, z, x + 1, y + 1 - f, z + 1);
	}

	@Override
	public void onEntityCollision(World world, int x, int y, int z, Entity entity) {
		entity.velocityX *= 0.4;
		entity.velocityZ *= 0.4;
	}
}
