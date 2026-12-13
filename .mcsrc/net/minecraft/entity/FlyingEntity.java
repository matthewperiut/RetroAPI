package net.minecraft.entity;

import net.minecraft.block.Block;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

public class FlyingEntity extends LivingEntity {
	public FlyingEntity(World world) {
		super(world);
	}

	@Override
	protected void onLanding(float fallDistance) {
	}

	@Override
	public void travel(float x, float z) {
		if (this.isSubmergedInWater()) {
			this.moveNonSolid(x, z, 0.02F);
			this.move(this.velocityX, this.velocityY, this.velocityZ);
			this.velocityX *= 0.8F;
			this.velocityY *= 0.8F;
			this.velocityZ *= 0.8F;
		} else if (this.isTouchingLava()) {
			this.moveNonSolid(x, z, 0.02F);
			this.move(this.velocityX, this.velocityY, this.velocityZ);
			this.velocityX *= 0.5;
			this.velocityY *= 0.5;
			this.velocityZ *= 0.5;
		} else {
			float f = 0.91F;
			if (this.onGround) {
				f = 0.54600006F;
				int i = this.world.getBlockId(MathHelper.floor(this.x), MathHelper.floor(this.boundingBox.minY) - 1, MathHelper.floor(this.z));
				if (i > 0) {
					f = Block.BLOCKS[i].slipperiness * 0.91F;
				}
			}

			float g = 0.16277136F / (f * f * f);
			this.moveNonSolid(x, z, this.onGround ? 0.1F * g : 0.02F);
			f = 0.91F;
			if (this.onGround) {
				f = 0.54600006F;
				int j = this.world.getBlockId(MathHelper.floor(this.x), MathHelper.floor(this.boundingBox.minY) - 1, MathHelper.floor(this.z));
				if (j > 0) {
					f = Block.BLOCKS[j].slipperiness * 0.91F;
				}
			}

			this.move(this.velocityX, this.velocityY, this.velocityZ);
			this.velocityX *= f;
			this.velocityY *= f;
			this.velocityZ *= f;
		}

		this.lastWalkAnimationSpeed = this.walkAnimationSpeed;
		double d = this.x - this.prevX;
		double e = this.z - this.prevZ;
		float h = MathHelper.sqrt(d * d + e * e) * 4.0F;
		if (h > 1.0F) {
			h = 1.0F;
		}

		this.walkAnimationSpeed = this.walkAnimationSpeed + (h - this.walkAnimationSpeed) * 0.4F;
		this.walkAnimationProgress = this.walkAnimationProgress + this.walkAnimationSpeed;
	}

	@Override
	public boolean isOnLadder() {
		return false;
	}
}
