package net.minecraft.entity.mob;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.Monster;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;

public class SlimeEntity extends LivingEntity implements Monster {
	public float stretch;
	public float lastStretch;
	private int ticksUntilJump = 0;

	public SlimeEntity(World world) {
		super(world);
		this.texture = "/mob/slime.png";
		int i = 1 << this.random.nextInt(3);
		this.standingEyeHeight = 0.0F;
		this.ticksUntilJump = this.random.nextInt(20) + 10;
		this.setSize(i);
	}

	@Override
	protected void initDataTracker() {
		super.initDataTracker();
		this.dataTracker.startTracking(16, new Byte((byte)1));
	}

	public void setSize(int size) {
		this.dataTracker.set(16, new Byte((byte)size));
		this.setBoundingBoxSpacing(0.6F * size, 0.6F * size);
		this.health = size * size;
		this.setPosition(this.x, this.y, this.z);
	}

	public int getSize() {
		return this.dataTracker.getByte(16);
	}

	@Override
	public void writeNbt(NbtCompound nbt) {
		super.writeNbt(nbt);
		nbt.putInt("Size", this.getSize() - 1);
	}

	@Override
	public void readNbt(NbtCompound nbt) {
		super.readNbt(nbt);
		this.setSize(nbt.getInt("Size") + 1);
	}

	@Override
	public void tick() {
		this.lastStretch = this.stretch;
		int i1 = this.onGround;
		super.tick();
		if (this.onGround && i1 == 0) {
			int j = this.getSize();

			for (int k = 0; k < j * 8; k++) {
				float f = this.random.nextFloat() * (float) Math.PI * 2.0F;
				float g = this.random.nextFloat() * 0.5F + 0.5F;
				float h = MathHelper.sin(f) * j * 0.5F * g;
				float i7 = MathHelper.cos(f) * j * 0.5F * g;
				this.world.addParticle("slime", this.x + h, this.boundingBox.minY, this.z + i7, 0.0, 0.0, 0.0);
			}

			if (j > 2) {
				this.world.playSound(this, "mob.slime", this.getSoundVolume(), ((this.random.nextFloat() - this.random.nextFloat()) * 0.2F + 1.0F) / 0.8F);
			}

			this.stretch = -0.5F;
		}

		this.stretch *= 0.6F;
	}

	@Override
	protected void tickLiving() {
		this.tryDespawn();
		PlayerEntity playerEntity = this.world.getClosestPlayer(this, 16.0);
		if (playerEntity != null) {
			this.lookAt(playerEntity, 10.0F, 20.0F);
		}

		if (this.onGround && this.ticksUntilJump-- <= 0) {
			this.ticksUntilJump = this.random.nextInt(20) + 10;
			if (playerEntity != null) {
				this.ticksUntilJump /= 3;
			}

			this.jumping = true;
			if (this.getSize() > 1) {
				this.world.playSound(this, "mob.slime", this.getSoundVolume(), ((this.random.nextFloat() - this.random.nextFloat()) * 0.2F + 1.0F) * 0.8F);
			}

			this.stretch = 1.0F;
			this.sidewaysSpeed = 1.0F - this.random.nextFloat() * 2.0F;
			this.forwardSpeed = 1 * this.getSize();
		} else {
			this.jumping = false;
			if (this.onGround) {
				this.sidewaysSpeed = this.forwardSpeed = 0.0F;
			}
		}
	}

	@Override
	public void markDead() {
		int i = this.getSize();
		if (!this.world.isRemote && i > 1 && this.health == 0) {
			for (int j = 0; j < 4; j++) {
				float f = (j % 2 - 0.5F) * i / 4.0F;
				float g = (j / 2 - 0.5F) * i / 4.0F;
				SlimeEntity slimeEntity = new SlimeEntity(this.world);
				slimeEntity.setSize(i / 2);
				slimeEntity.setPositionAndAnglesKeepPrevAngles(this.x + f, this.y + 0.5, this.z + g, this.random.nextFloat() * 360.0F, 0.0F);
				this.world.spawnEntity(slimeEntity);
			}
		}

		super.markDead();
	}

	@Override
	public void onPlayerInteraction(PlayerEntity player) {
		int i = this.getSize();
		if (i > 1 && this.canSee(player) && this.getDistance(player) < 0.6 * i && player.damage(this, i)) {
			this.world.playSound(this, "mob.slimeattack", 1.0F, (this.random.nextFloat() - this.random.nextFloat()) * 0.2F + 1.0F);
		}
	}

	@Override
	protected String getHurtSound() {
		return "mob.slime";
	}

	@Override
	protected String getDeathSound() {
		return "mob.slime";
	}

	@Override
	protected int getDroppedItemId() {
		return this.getSize() == 1 ? Item.SLIMEBALL.id : 0;
	}

	@Override
	public boolean canSpawn() {
		Chunk chunk = this.world.getChunkFromPos(MathHelper.floor(this.x), MathHelper.floor(this.z));
		return (this.getSize() == 1 || this.world.difficulty > 0)
			&& this.random.nextInt(10) == 0
			&& chunk.getSlimeRandom(987234911L).nextInt(10) == 0
			&& this.y < 16.0;
	}

	@Override
	protected float getSoundVolume() {
		return 0.6F;
	}
}
