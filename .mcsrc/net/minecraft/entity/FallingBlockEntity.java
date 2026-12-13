package net.minecraft.entity;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.SandBlock;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

public class FallingBlockEntity extends Entity {
	public int blockId;
	public int timeFalling = 0;

	public FallingBlockEntity(World world) {
		super(world);
	}

	public FallingBlockEntity(World world, double x, double y, double z, int blockId) {
		super(world);
		this.blockId = blockId;
		this.blocksSameBlockSpawning = true;
		this.setBoundingBoxSpacing(0.98F, 0.98F);
		this.standingEyeHeight = this.height / 2.0F;
		this.setPosition(x, y, z);
		this.velocityX = 0.0;
		this.velocityY = 0.0;
		this.velocityZ = 0.0;
		this.prevX = x;
		this.prevY = y;
		this.prevZ = z;
	}

	@Override
	protected boolean bypassesSteppingEffects() {
		return false;
	}

	@Override
	protected void initDataTracker() {
	}

	@Override
	public boolean isCollidable() {
		return !this.dead;
	}

	@Override
	public void tick() {
		if (this.blockId == 0) {
			this.markDead();
		} else {
			this.prevX = this.x;
			this.prevY = this.y;
			this.prevZ = this.z;
			this.timeFalling++;
			this.velocityY -= 0.04F;
			this.move(this.velocityX, this.velocityY, this.velocityZ);
			this.velocityX *= 0.98F;
			this.velocityY *= 0.98F;
			this.velocityZ *= 0.98F;
			int i = MathHelper.floor(this.x);
			int j = MathHelper.floor(this.y);
			int k = MathHelper.floor(this.z);
			if (this.world.getBlockId(i, j, k) == this.blockId) {
				this.world.setBlock(i, j, k, 0);
			}

			if (this.onGround) {
				this.velocityX *= 0.7F;
				this.velocityZ *= 0.7F;
				this.velocityY *= -0.5;
				this.markDead();
				if ((
						!this.world.canPlace(this.blockId, i, j, k, true, 1) || SandBlock.canFallThrough(this.world, i, j - 1, k) || !this.world.setBlock(i, j, k, this.blockId)
					)
					&& !this.world.isRemote) {
					this.dropItem(this.blockId, 1);
				}
			} else if (this.timeFalling > 100 && !this.world.isRemote) {
				this.dropItem(this.blockId, 1);
				this.markDead();
			}
		}
	}

	@Override
	protected void writeNbt(NbtCompound nbt) {
		nbt.putByte("Tile", (byte)this.blockId);
	}

	@Override
	protected void readNbt(NbtCompound nbt) {
		this.blockId = nbt.getByte("Tile") & 255;
	}

	@Environment(EnvType.CLIENT)
	@Override
	public float getShadowRadius() {
		return 0.0F;
	}

	@Environment(EnvType.CLIENT)
	public World getWorld() {
		return this.world;
	}
}
