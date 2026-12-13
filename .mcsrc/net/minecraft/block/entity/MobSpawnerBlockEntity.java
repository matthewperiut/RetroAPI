package net.minecraft.block.entity;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.EntityRegistry;
import net.minecraft.entity.LivingEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.Box;

public class MobSpawnerBlockEntity extends BlockEntity {
	public int spawnDelay = -1;
	private String spawnedEntityId;
	public double rotation;
	public double lastRotation = 0.0;

	public MobSpawnerBlockEntity() {
		this.spawnedEntityId = "Pig";
		this.spawnDelay = 20;
	}

	@Environment(EnvType.CLIENT)
	public String getSpawnedEntityId() {
		return this.spawnedEntityId;
	}

	public void setSpawnedEntityId(String spawnedEntityId) {
		this.spawnedEntityId = spawnedEntityId;
	}

	public boolean isPlayerInRange() {
		return this.world.getClosestPlayer(this.x + 0.5, this.y + 0.5, this.z + 0.5, 16.0) != null;
	}

	@Override
	public void tick() {
		this.lastRotation = this.rotation;
		if (this.isPlayerInRange()) {
			double d = this.x + this.world.random.nextFloat();
			double e = this.y + this.world.random.nextFloat();
			double f = this.z + this.world.random.nextFloat();
			this.world.addParticle("smoke", d, e, f, 0.0, 0.0, 0.0);
			this.world.addParticle("flame", d, e, f, 0.0, 0.0, 0.0);

			for (this.rotation = this.rotation + 1000.0F / (this.spawnDelay + 200.0F); this.rotation > 360.0; this.lastRotation -= 360.0) {
				this.rotation -= 360.0;
			}

			if (!this.world.isRemote) {
				if (this.spawnDelay == -1) {
					this.resetDelay();
				}

				if (this.spawnDelay > 0) {
					this.spawnDelay--;
					return;
				}

				int i4 = 4;

				for (int j = 0; j < i4; j++) {
					LivingEntity livingEntity = (LivingEntity)EntityRegistry.create(this.spawnedEntityId, this.world);
					if (livingEntity == null) {
						return;
					}

					int k = this.world
						.collectEntitiesByClass(livingEntity.getClass(), Box.createCached(this.x, this.y, this.z, this.x + 1, this.y + 1, this.z + 1).expand(8.0, 4.0, 8.0))
						.size();
					if (k >= 6) {
						this.resetDelay();
						return;
					}

					if (livingEntity != null) {
						double g = this.x + (this.world.random.nextDouble() - this.world.random.nextDouble()) * 4.0;
						double h = this.y + this.world.random.nextInt(3) - 1;
						double i10 = this.z + (this.world.random.nextDouble() - this.world.random.nextDouble()) * 4.0;
						livingEntity.setPositionAndAnglesKeepPrevAngles(g, h, i10, this.world.random.nextFloat() * 360.0F, 0.0F);
						if (livingEntity.canSpawn()) {
							this.world.spawnEntity(livingEntity);

							for (int l = 0; l < 20; l++) {
								d = this.x + 0.5 + (this.world.random.nextFloat() - 0.5) * 2.0;
								e = this.y + 0.5 + (this.world.random.nextFloat() - 0.5) * 2.0;
								f = this.z + 0.5 + (this.world.random.nextFloat() - 0.5) * 2.0;
								this.world.addParticle("smoke", d, e, f, 0.0, 0.0, 0.0);
								this.world.addParticle("flame", d, e, f, 0.0, 0.0, 0.0);
							}

							livingEntity.animateSpawn();
							this.resetDelay();
						}
					}
				}
			}

			super.tick();
		}
	}

	private void resetDelay() {
		this.spawnDelay = 200 + this.world.random.nextInt(600);
	}

	@Override
	public void readNbt(NbtCompound nbt) {
		super.readNbt(nbt);
		this.spawnedEntityId = nbt.getString("EntityId");
		this.spawnDelay = nbt.getShort("Delay");
	}

	@Override
	public void writeNbt(NbtCompound nbt) {
		super.writeNbt(nbt);
		nbt.putString("EntityId", this.spawnedEntityId);
		nbt.putShort("Delay", (short)this.spawnDelay);
	}
}
