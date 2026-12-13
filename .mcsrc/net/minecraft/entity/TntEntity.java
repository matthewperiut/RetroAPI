package net.minecraft.entity;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

public class TntEntity extends Entity {
	public int fuse = 0;

	public TntEntity(World world) {
		super(world);
		this.blocksSameBlockSpawning = true;
		this.setBoundingBoxSpacing(0.98F, 0.98F);
		this.standingEyeHeight = this.height / 2.0F;
	}

	public TntEntity(World world, double x, double y, double z) {
		this(world);
		this.setPosition(x, y, z);
		float f = (float)(Math.random() * (float) Math.PI * 2.0);
		this.velocityX = -MathHelper.sin(f * (float) Math.PI / 180.0F) * 0.02F;
		this.velocityY = 0.2F;
		this.velocityZ = -MathHelper.cos(f * (float) Math.PI / 180.0F) * 0.02F;
		this.fuse = 80;
		this.prevX = x;
		this.prevY = y;
		this.prevZ = z;
	}

	@Override
	protected void initDataTracker() {
	}

	@Override
	protected boolean bypassesSteppingEffects() {
		return false;
	}

	@Override
	public boolean isCollidable() {
		return !this.dead;
	}

	@Override
	public void tick() {
		this.prevX = this.x;
		this.prevY = this.y;
		this.prevZ = this.z;
		this.velocityY -= 0.04F;
		this.move(this.velocityX, this.velocityY, this.velocityZ);
		this.velocityX *= 0.98F;
		this.velocityY *= 0.98F;
		this.velocityZ *= 0.98F;
		if (this.onGround) {
			this.velocityX *= 0.7F;
			this.velocityZ *= 0.7F;
			this.velocityY *= -0.5;
		}

		if (this.fuse-- <= 0) {
			if (!this.world.isRemote) {
				this.markDead();
				this.explode();
			} else {
				this.markDead();
			}
		} else {
			this.world.addParticle("smoke", this.x, this.y + 0.5, this.z, 0.0, 0.0, 0.0);
		}
	}

	private void explode() {
		float f = 4.0F;
		this.world.createExplosion(null, this.x, this.y, this.z, f);
	}

	@Override
	protected void writeNbt(NbtCompound nbt) {
		nbt.putByte("Fuse", (byte)this.fuse);
	}

	@Override
	protected void readNbt(NbtCompound nbt) {
		this.fuse = nbt.getByte("Fuse");
	}

	@Environment(EnvType.CLIENT)
	@Override
	public float getShadowRadius() {
		return 0.0F;
	}
}
