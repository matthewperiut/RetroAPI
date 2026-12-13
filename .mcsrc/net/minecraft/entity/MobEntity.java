package net.minecraft.entity;

import net.minecraft.entity.ai.pathing.Path;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public class MobEntity extends LivingEntity {
	private Path path;
	protected Entity target;
	protected boolean movementBlocked = false;

	public MobEntity(World world) {
		super(world);
	}

	protected boolean isMovementBlocked() {
		return false;
	}

	@Override
	protected void tickLiving() {
		this.movementBlocked = this.isMovementBlocked();
		float f1 = 16.0F;
		if (this.target == null) {
			this.target = this.getTargetInRange();
			if (this.target != null) {
				this.path = this.world.findPath(this, this.target, f1);
			}
		} else if (!this.target.isAlive()) {
			this.target = null;
		} else {
			float g2 = this.target.getDistance(this);
			if (this.canSee(this.target)) {
				this.attack(this.target, g2);
			} else {
				this.resetAttack(this.target, g2);
			}
		}

		if (this.movementBlocked || this.target == null || this.path != null && this.random.nextInt(20) != 0) {
			if (!this.movementBlocked && (this.path == null && this.random.nextInt(80) == 0 || this.random.nextInt(80) == 0)) {
				this.pathingUpdate();
			}
		} else {
			this.path = this.world.findPath(this, this.target, f1);
		}

		int i3 = MathHelper.floor(this.boundingBox.minY + 0.5);
		int j4 = this.isSubmergedInWater();
		int k = this.isTouchingLava();
		this.pitch = 0.0F;
		if (this.path != null && this.random.nextInt(100) != 0) {
			Vec3d vec3d6 = this.path.getNodePosition(this);
			double d = this.width * 2.0F;

			while (vec3d6 != null && vec3d6.squaredDistanceTo(this.x, vec3d6.y, this.z) < d * d) {
				this.path.next();
				if (this.path.isFinished()) {
					vec3d6 = null;
					this.path = null;
				} else {
					vec3d6 = this.path.getNodePosition(this);
				}
			}

			this.jumping = false;
			if (vec3d6 != null) {
				double e = vec3d6.x - this.x;
				double f11 = vec3d6.z - this.z;
				double g12 = vec3d6.y - i3;
				float h13 = (float)(Math.atan2(f11, e) * 180.0 / (float) Math.PI) - 90.0F;
				float i14 = h13 - this.yaw;
				this.forwardSpeed = this.movementSpeed;

				while (i14 < -180.0F) {
					i14 += 360.0F;
				}

				while (i14 >= 180.0F) {
					i14 -= 360.0F;
				}

				if (i14 > 30.0F) {
					i14 = 30.0F;
				}

				if (i14 < -30.0F) {
					i14 = -30.0F;
				}

				this.yaw += i14;
				if (this.movementBlocked && this.target != null) {
					double h15 = this.target.x - this.x;
					double i16 = this.target.z - this.z;
					float j17 = this.yaw;
					this.yaw = (float)(Math.atan2(i16, h15) * 180.0 / (float) Math.PI) - 90.0F;
					i14 = (j17 - this.yaw + 90.0F) * (float) Math.PI / 180.0F;
					this.sidewaysSpeed = -MathHelper.sin(i14) * this.forwardSpeed * 1.0F;
					this.forwardSpeed = MathHelper.cos(i14) * this.forwardSpeed * 1.0F;
				}

				if (g12 > 0.0) {
					this.jumping = true;
				}
			}

			if (this.target != null) {
				this.lookAt(this.target, 30.0F, 30.0F);
			}

			if (this.horizontalCollision && !this.hasPath()) {
				this.jumping = true;
			}

			if (this.random.nextFloat() < 0.8F && (j4 != 0 || k != 0)) {
				this.jumping = true;
			}
		} else {
			super.tickLiving();
			this.path = null;
		}
	}

	protected void pathingUpdate() {
		int i = 0;
		int j = -1;
		int k = -1;
		int l = -1;
		float f = -99999.0F;

		for (int m = 0; m < 10; m++) {
			int n = MathHelper.floor(this.x + this.random.nextInt(13) - 6.0);
			int o = MathHelper.floor(this.y + this.random.nextInt(7) - 3.0);
			int p = MathHelper.floor(this.z + this.random.nextInt(13) - 6.0);
			float g = this.getPathfindingFavor(n, o, p);
			if (g > f) {
				f = g;
				j = n;
				k = o;
				l = p;
				i = 1;
			}
		}

		if (i != 0) {
			this.path = this.world.findPath(this, j, k, l, 10.0F);
		}
	}

	protected void attack(Entity other, float distance) {
	}

	protected void resetAttack(Entity other, float distance) {
	}

	protected float getPathfindingFavor(int x, int y, int z) {
		return 0.0F;
	}

	protected Entity getTargetInRange() {
		return null;
	}

	@Override
	public boolean canSpawn() {
		int i = MathHelper.floor(this.x);
		int j = MathHelper.floor(this.boundingBox.minY);
		int k = MathHelper.floor(this.z);
		return super.canSpawn() && this.getPathfindingFavor(i, j, k) >= 0.0F;
	}

	public boolean hasPath() {
		return this.path != null;
	}

	public void setPath(Path path) {
		this.path = path;
	}

	public Entity getTarget() {
		return this.target;
	}

	public void setTarget(Entity target) {
		this.target = target;
	}
}
