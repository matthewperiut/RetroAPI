package net.minecraft.entity.mob;

import net.minecraft.world.World;

public class GiantEntity extends MonsterEntity {
	public GiantEntity(World world) {
		super(world);
		this.texture = "/mob/zombie.png";
		this.movementSpeed = 0.5F;
		this.attackDamage = 50;
		this.health *= 10;
		this.standingEyeHeight *= 6.0F;
		this.setBoundingBoxSpacing(this.width * 6.0F, this.height * 6.0F);
	}

	@Override
	protected float getPathfindingFavor(int x, int y, int z) {
		return this.world.getLuminance(x, y, z) - 0.5F;
	}
}
