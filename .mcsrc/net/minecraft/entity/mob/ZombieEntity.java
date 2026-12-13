package net.minecraft.entity.mob;

import net.minecraft.item.Item;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

public class ZombieEntity extends MonsterEntity {
	public ZombieEntity(World world) {
		super(world);
		this.texture = "/mob/zombie.png";
		this.movementSpeed = 0.5F;
		this.attackDamage = 5;
	}

	@Override
	public void tickMovement() {
		if (this.world.canMonsterSpawn()) {
			float f = this.getBrightnessAtEyes(1.0F);
			if (f > 0.5F
				&& this.world.hasSkyLight(MathHelper.floor(this.x), MathHelper.floor(this.y), MathHelper.floor(this.z))
				&& this.random.nextFloat() * 30.0F < (f - 0.4F) * 2.0F) {
				this.fireTicks = 300;
			}
		}

		super.tickMovement();
	}

	@Override
	protected String getRandomSound() {
		return "mob.zombie";
	}

	@Override
	protected String getHurtSound() {
		return "mob.zombiehurt";
	}

	@Override
	protected String getDeathSound() {
		return "mob.zombiedeath";
	}

	@Override
	protected int getDroppedItemId() {
		return Item.FEATHER.id;
	}
}
