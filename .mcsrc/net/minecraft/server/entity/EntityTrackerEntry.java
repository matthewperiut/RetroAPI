package net.minecraft.server.entity;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.FallingBlockEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnableEntity;
import net.minecraft.entity.TntEntity;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.decoration.painting.PaintingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.entity.projectile.FireballEntity;
import net.minecraft.entity.projectile.FishingBobberEntity;
import net.minecraft.entity.projectile.thrown.EggEntity;
import net.minecraft.entity.projectile.thrown.SnowballEntity;
import net.minecraft.entity.vehicle.BoatEntity;
import net.minecraft.entity.vehicle.MinecartEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.EntityDestroyS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityEquipmentUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityMoveRelativeS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityPositionS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityRotateAndMoveRelativeS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityRotateS2CPacket;
import net.minecraft.network.packet.s2c.play.EntitySpawnS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityTrackerUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.ItemEntitySpawnS2CPacket;
import net.minecraft.network.packet.s2c.play.LivingEntitySpawnS2CPacket;
import net.minecraft.network.packet.s2c.play.PaintingEntitySpawnS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerSleepUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerSpawnS2CPacket;
import net.minecraft.util.math.MathHelper;

@Environment(EnvType.SERVER)
public class EntityTrackerEntry {
	public Entity currentTrackedEntity;
	public int trackedDistance;
	public int trackingFrequency;
	public int lastX;
	public int lastY;
	public int lastZ;
	public int lastYaw;
	public int lastPitch;
	public double velocityX;
	public double velocityY;
	public double velocityZ;
	public int ticks = 0;
	private double x;
	private double y;
	private double z;
	private boolean isInitialized = false;
	private boolean alwaysUpdateVelocity;
	private int ticksSinceLastDismount = 0;
	public boolean newPlayerDataUpdated = false;
	public Set<ServerPlayerEntity> listeners = new HashSet<>();

	public EntityTrackerEntry(Entity entity, int trackedDistance, int trackedFrequency, boolean alwaysUpdateVelocity) {
		this.currentTrackedEntity = entity;
		this.trackedDistance = trackedDistance;
		this.trackingFrequency = trackedFrequency;
		this.alwaysUpdateVelocity = (boolean)alwaysUpdateVelocity;
		this.lastX = MathHelper.floor(entity.x * 32.0);
		this.lastY = MathHelper.floor(entity.y * 32.0);
		this.lastZ = MathHelper.floor(entity.z * 32.0);
		this.lastYaw = MathHelper.floor(entity.yaw * 256.0F / 360.0F);
		this.lastPitch = MathHelper.floor(entity.pitch * 256.0F / 360.0F);
	}

	@Override
	public boolean equals(Object object) {
		return object instanceof EntityTrackerEntry ? ((EntityTrackerEntry)object).currentTrackedEntity.id == this.currentTrackedEntity.id : false;
	}

	@Override
	public int hashCode() {
		return this.currentTrackedEntity.id;
	}

	public void notifyNewLocation(List<PlayerEntity> players) {
		this.newPlayerDataUpdated = false;
		if (!this.isInitialized || this.currentTrackedEntity.getSquaredDistance(this.x, this.y, this.z) > 16.0) {
			this.x = this.currentTrackedEntity.x;
			this.y = this.currentTrackedEntity.y;
			this.z = this.currentTrackedEntity.z;
			this.isInitialized = true;
			this.newPlayerDataUpdated = true;
			this.updateListeners(players);
		}

		this.ticksSinceLastDismount++;
		if (++this.ticks % this.trackingFrequency == 0) {
			int i = MathHelper.floor(this.currentTrackedEntity.x * 32.0);
			int j = MathHelper.floor(this.currentTrackedEntity.y * 32.0);
			int k = MathHelper.floor(this.currentTrackedEntity.z * 32.0);
			int l = MathHelper.floor(this.currentTrackedEntity.yaw * 256.0F / 360.0F);
			int m = MathHelper.floor(this.currentTrackedEntity.pitch * 256.0F / 360.0F);
			int n = i - this.lastX;
			int o = j - this.lastY;
			int p = k - this.lastZ;
			Object object10 = null;
			int q = Math.abs(i) < 8 && Math.abs(j) < 8 && Math.abs(k) < 8 ? 0 : 1;
			int r = Math.abs(l - this.lastYaw) < 8 && Math.abs(m - this.lastPitch) < 8 ? 0 : 1;
			if (n < -128 || n >= 128 || o < -128 || o >= 128 || p < -128 || p >= 128 || this.ticksSinceLastDismount > 400) {
				this.ticksSinceLastDismount = 0;
				this.currentTrackedEntity.x = i / 32.0;
				this.currentTrackedEntity.y = j / 32.0;
				this.currentTrackedEntity.z = k / 32.0;
				object10 = new EntityPositionS2CPacket(this.currentTrackedEntity.id, i, j, k, (byte)l, (byte)m);
			} else if (q != 0 && r != 0) {
				object10 = new EntityRotateAndMoveRelativeS2CPacket(this.currentTrackedEntity.id, (byte)n, (byte)o, (byte)p, (byte)l, (byte)m);
			} else if (q != 0) {
				object10 = new EntityMoveRelativeS2CPacket(this.currentTrackedEntity.id, (byte)n, (byte)o, (byte)p);
			} else if (r != 0) {
				object10 = new EntityRotateS2CPacket(this.currentTrackedEntity.id, (byte)l, (byte)m);
			}

			if (this.alwaysUpdateVelocity) {
				double d = this.currentTrackedEntity.velocityX - this.velocityX;
				double e = this.currentTrackedEntity.velocityY - this.velocityY;
				double f = this.currentTrackedEntity.velocityZ - this.velocityZ;
				double g = 0.02;
				double h = d * d + e * e + f * f;
				if (h > g * g
					|| h > 0.0 && this.currentTrackedEntity.velocityX == 0.0 && this.currentTrackedEntity.velocityY == 0.0 && this.currentTrackedEntity.velocityZ == 0.0) {
					this.velocityX = this.currentTrackedEntity.velocityX;
					this.velocityY = this.currentTrackedEntity.velocityY;
					this.velocityZ = this.currentTrackedEntity.velocityZ;
					this.sendToListeners(new EntityVelocityUpdateS2CPacket(this.currentTrackedEntity.id, this.velocityX, this.velocityY, this.velocityZ));
				}
			}

			if (object10 != null) {
				this.sendToListeners((Packet)object10);
			}

			DataTracker dataTracker = this.currentTrackedEntity.getDataTracker();
			if (dataTracker.isDirty()) {
				this.sendToAround(new EntityTrackerUpdateS2CPacket(this.currentTrackedEntity.id, dataTracker));
			}

			if (q != 0) {
				this.lastX = i;
				this.lastY = j;
				this.lastZ = k;
			}

			if (r != 0) {
				this.lastYaw = l;
				this.lastPitch = m;
			}
		}

		if (this.currentTrackedEntity.velocityModified) {
			this.sendToAround(new EntityVelocityUpdateS2CPacket(this.currentTrackedEntity));
			this.currentTrackedEntity.velocityModified = false;
		}
	}

	public void sendToListeners(Packet packet) {
		for (ServerPlayerEntity serverPlayerEntity : this.listeners) {
			serverPlayerEntity.networkHandler.sendPacket(packet);
		}
	}

	public void sendToAround(Packet packet) {
		this.sendToListeners(packet);
		if (this.currentTrackedEntity instanceof ServerPlayerEntity) {
			((ServerPlayerEntity)this.currentTrackedEntity).networkHandler.sendPacket(packet);
		}
	}

	public void notifyEntityRemoved() {
		this.sendToListeners(new EntityDestroyS2CPacket(this.currentTrackedEntity.id));
	}

	public void notifyEntityRemoved(ServerPlayerEntity player) {
		if (this.listeners.contains(player)) {
			this.listeners.remove(player);
		}
	}

	public void updateListener(ServerPlayerEntity player) {
		if (player != this.currentTrackedEntity) {
			double d = player.x - this.lastX / 32;
			double e = player.z - this.lastZ / 32;
			if (d >= -this.trackedDistance && d <= this.trackedDistance && e >= -this.trackedDistance && e <= this.trackedDistance) {
				if (!this.listeners.contains(player)) {
					this.listeners.add(player);
					player.networkHandler.sendPacket(this.createAddEntityPacket());
					if (this.alwaysUpdateVelocity) {
						player.networkHandler
							.sendPacket(
								new EntityVelocityUpdateS2CPacket(
									this.currentTrackedEntity.id, this.currentTrackedEntity.velocityX, this.currentTrackedEntity.velocityY, this.currentTrackedEntity.velocityZ
								)
							);
					}

					ItemStack[] itemStacks = this.currentTrackedEntity.getEquipment();
					if (itemStacks != null) {
						for (int i = 0; i < itemStacks.length; i++) {
							player.networkHandler.sendPacket(new EntityEquipmentUpdateS2CPacket(this.currentTrackedEntity.id, i, itemStacks[i]));
						}
					}

					if (this.currentTrackedEntity instanceof PlayerEntity) {
						PlayerEntity playerEntity = (PlayerEntity)this.currentTrackedEntity;
						if (playerEntity.isSleeping()) {
							player.networkHandler
								.sendPacket(
									new PlayerSleepUpdateS2CPacket(
										this.currentTrackedEntity,
										0,
										MathHelper.floor(this.currentTrackedEntity.x),
										MathHelper.floor(this.currentTrackedEntity.y),
										MathHelper.floor(this.currentTrackedEntity.z)
									)
								);
						}
					}
				}
			} else if (this.listeners.contains(player)) {
				this.listeners.remove(player);
				player.networkHandler.sendPacket(new EntityDestroyS2CPacket(this.currentTrackedEntity.id));
			}
		}
	}

	public void updateListeners(List<PlayerEntity> players) {
		for (int i = 0; i < players.size(); i++) {
			this.updateListener((ServerPlayerEntity)players.get(i));
		}
	}

	private Packet createAddEntityPacket() {
		if (this.currentTrackedEntity instanceof ItemEntity) {
			ItemEntity itemEntity = (ItemEntity)this.currentTrackedEntity;
			ItemEntitySpawnS2CPacket itemEntitySpawnS2CPacket = new ItemEntitySpawnS2CPacket(itemEntity);
			itemEntity.x = itemEntitySpawnS2CPacket.x / 32.0;
			itemEntity.y = itemEntitySpawnS2CPacket.y / 32.0;
			itemEntity.z = itemEntitySpawnS2CPacket.z / 32.0;
			return itemEntitySpawnS2CPacket;
		}

		if (this.currentTrackedEntity instanceof ServerPlayerEntity) {
			return new PlayerSpawnS2CPacket((PlayerEntity)this.currentTrackedEntity);
		}

		if (this.currentTrackedEntity instanceof MinecartEntity) {
			MinecartEntity minecartEntity = (MinecartEntity)this.currentTrackedEntity;
			if (minecartEntity.type == 0) {
				return new EntitySpawnS2CPacket(this.currentTrackedEntity, 10);
			}

			if (minecartEntity.type == 1) {
				return new EntitySpawnS2CPacket(this.currentTrackedEntity, 11);
			}

			if (minecartEntity.type == 2) {
				return new EntitySpawnS2CPacket(this.currentTrackedEntity, 12);
			}
		}

		if (this.currentTrackedEntity instanceof BoatEntity) {
			return new EntitySpawnS2CPacket(this.currentTrackedEntity, 1);
		}

		if (this.currentTrackedEntity instanceof SpawnableEntity) {
			return new LivingEntitySpawnS2CPacket((LivingEntity)this.currentTrackedEntity);
		}

		if (this.currentTrackedEntity instanceof FishingBobberEntity) {
			return new EntitySpawnS2CPacket(this.currentTrackedEntity, 90);
		}

		if (this.currentTrackedEntity instanceof ArrowEntity) {
			LivingEntity livingEntity = ((ArrowEntity)this.currentTrackedEntity).owner;
			return new EntitySpawnS2CPacket(this.currentTrackedEntity, 60, livingEntity != null ? livingEntity.id : this.currentTrackedEntity.id);
		}

		if (this.currentTrackedEntity instanceof SnowballEntity) {
			return new EntitySpawnS2CPacket(this.currentTrackedEntity, 61);
		}

		if (this.currentTrackedEntity instanceof FireballEntity) {
			FireballEntity fireballEntity = (FireballEntity)this.currentTrackedEntity;
			EntitySpawnS2CPacket entitySpawnS2CPacket = new EntitySpawnS2CPacket(this.currentTrackedEntity, 63, ((FireballEntity)this.currentTrackedEntity).owner.id);
			entitySpawnS2CPacket.velocityX = (int)(fireballEntity.powerX * 8000.0);
			entitySpawnS2CPacket.velocityY = (int)(fireballEntity.powerY * 8000.0);
			entitySpawnS2CPacket.velocityZ = (int)(fireballEntity.powerZ * 8000.0);
			return entitySpawnS2CPacket;
		}

		if (this.currentTrackedEntity instanceof EggEntity) {
			return new EntitySpawnS2CPacket(this.currentTrackedEntity, 62);
		}

		if (this.currentTrackedEntity instanceof TntEntity) {
			return new EntitySpawnS2CPacket(this.currentTrackedEntity, 50);
		}

		if (this.currentTrackedEntity instanceof FallingBlockEntity) {
			FallingBlockEntity fallingBlockEntity = (FallingBlockEntity)this.currentTrackedEntity;
			if (fallingBlockEntity.blockId == Block.SAND.id) {
				return new EntitySpawnS2CPacket(this.currentTrackedEntity, 70);
			}

			if (fallingBlockEntity.blockId == Block.GRAVEL.id) {
				return new EntitySpawnS2CPacket(this.currentTrackedEntity, 71);
			}
		}

		if (this.currentTrackedEntity instanceof PaintingEntity) {
			return new PaintingEntitySpawnS2CPacket((PaintingEntity)this.currentTrackedEntity);
		} else {
			throw new IllegalArgumentException("Don't know how to add " + this.currentTrackedEntity.getClass() + "!");
		}
	}

	public void removeListener(ServerPlayerEntity player) {
		if (this.listeners.contains(player)) {
			this.listeners.remove(player);
			player.networkHandler.sendPacket(new EntityDestroyS2CPacket(this.currentTrackedEntity.id));
		}
	}
}
