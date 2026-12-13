package net.minecraft.client.network;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.util.Session;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.ClientPlayerEntity;
import net.minecraft.network.packet.c2s.play.ClientCommandC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket;
import net.minecraft.network.packet.play.ChatMessagePacket;
import net.minecraft.network.packet.play.EntityAnimationPacket;
import net.minecraft.network.packet.play.PlayerMoveFullPacket;
import net.minecraft.network.packet.play.PlayerMoveLookAndOnGroundPacket;
import net.minecraft.network.packet.play.PlayerMovePacket;
import net.minecraft.network.packet.play.PlayerMovePositionAndOnGroundPacket;
import net.minecraft.network.packet.play.PlayerRespawnPacket;
import net.minecraft.network.packet.s2c.play.CloseScreenS2CPacket;
import net.minecraft.stat.Stat;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

@Environment(EnvType.CLIENT)
public class MultiplayerClientPlayerEntity extends ClientPlayerEntity {
	public ClientNetworkHandler networkHandler;
	private int ticksSinceSendInventory = 0;
	private boolean f_66908748 = false;
	private double sentX;
	private double sentMinY;
	private double sentY;
	private double sentZ;
	private float sentYaw;
	private float sentPitch;
	private boolean sentOnGround = false;
	private boolean sentSneaking = false;
	private int ticksSinceSendOnGround = 0;

	public MultiplayerClientPlayerEntity(Minecraft minecraft, World world, Session session, ClientNetworkHandler networkHandler) {
		super(minecraft, world, session, 0);
		this.networkHandler = networkHandler;
	}

	@Override
	public boolean damage(Entity damageSource, int amount) {
		return false;
	}

	@Override
	public void heal(int amount) {
	}

	@Override
	public void tick() {
		if (this.world.isPosLoaded(MathHelper.floor(this.x), 64, MathHelper.floor(this.z))) {
			super.tick();
			this.sendMovement();
		}
	}

	public void sendMovement() {
		if (this.ticksSinceSendInventory++ == 20) {
			this.sendInventory();
			this.ticksSinceSendInventory = 0;
		}

		int i1 = this.isSneaking();
		if (i1 != this.sentSneaking) {
			if (i1 != 0) {
				this.networkHandler.sendPacket(new ClientCommandC2SPacket(this, 1));
			} else {
				this.networkHandler.sendPacket(new ClientCommandC2SPacket(this, 2));
			}

			this.sentSneaking = (boolean)i1;
		}

		double d = this.x - this.sentX;
		double e = this.boundingBox.minY - this.sentMinY;
		double f = this.y - this.sentY;
		double g = this.z - this.sentZ;
		double h = this.yaw - this.sentYaw;
		double i7 = this.pitch - this.sentPitch;
		int j = e == 0.0 && f == 0.0 && d == 0.0 && g == 0.0 ? 0 : 1;
		int k = h == 0.0 && i7 == 0.0 ? 0 : 1;
		if (this.vehicle != null) {
			if (k != 0) {
				this.networkHandler.sendPacket(new PlayerMovePositionAndOnGroundPacket(this.velocityX, -999.0, -999.0, this.velocityZ, this.onGround));
			} else {
				this.networkHandler.sendPacket(new PlayerMoveFullPacket(this.velocityX, -999.0, -999.0, this.velocityZ, this.yaw, this.pitch, this.onGround));
			}

			j = 0;
		} else if (j != 0 && k != 0) {
			this.networkHandler.sendPacket(new PlayerMoveFullPacket(this.x, this.boundingBox.minY, this.y, this.z, this.yaw, this.pitch, this.onGround));
			this.ticksSinceSendOnGround = 0;
		} else if (j != 0) {
			this.networkHandler.sendPacket(new PlayerMovePositionAndOnGroundPacket(this.x, this.boundingBox.minY, this.y, this.z, this.onGround));
			this.ticksSinceSendOnGround = 0;
		} else if (k != 0) {
			this.networkHandler.sendPacket(new PlayerMoveLookAndOnGroundPacket(this.yaw, this.pitch, this.onGround));
			this.ticksSinceSendOnGround = 0;
		} else {
			this.networkHandler.sendPacket(new PlayerMovePacket(this.onGround));
			if (this.sentOnGround == this.onGround && this.ticksSinceSendOnGround <= 200) {
				this.ticksSinceSendOnGround++;
			} else {
				this.ticksSinceSendOnGround = 0;
			}
		}

		this.sentOnGround = this.onGround;
		if (j != 0) {
			this.sentX = this.x;
			this.sentMinY = this.boundingBox.minY;
			this.sentY = this.y;
			this.sentZ = this.z;
		}

		if (k != 0) {
			this.sentYaw = this.yaw;
			this.sentPitch = this.pitch;
		}
	}

	@Override
	public void dropSelectedItem() {
		this.networkHandler.sendPacket(new PlayerActionC2SPacket(4, 0, 0, 0, 0));
	}

	private void sendInventory() {
	}

	@Override
	protected void spawnItem(ItemEntity itemEntity) {
	}

	@Override
	public void sendChatMessage(String message) {
		this.networkHandler.sendPacket(new ChatMessagePacket(message));
	}

	@Override
	public void swingHand() {
		super.swingHand();
		this.networkHandler.sendPacket(new EntityAnimationPacket(this, 1));
	}

	@Override
	public void respawn() {
		this.sendInventory();
		this.networkHandler.sendPacket(new PlayerRespawnPacket((byte)this.dimensionId));
	}

	@Override
	protected void applyDamage(int amount) {
		this.health -= amount;
	}

	@Override
	public void closeHandledScreen() {
		this.networkHandler.sendPacket(new CloseScreenS2CPacket(this.currentScreenHandler.syncId));
		this.inventory.setCursorStack(null);
		super.closeHandledScreen();
	}

	@Override
	public void damageTo(int health) {
		if (this.f_66908748) {
			super.damageTo(health);
		} else {
			this.health = health;
			this.f_66908748 = true;
		}
	}

	@Override
	public void increaseStat(Stat stat, int amount) {
		if (stat != null) {
			if (stat.localOnly) {
				super.increaseStat(stat, amount);
			}
		}
	}

	public void handleIncreaseStat(Stat stat, int amount) {
		if (stat != null) {
			if (!stat.localOnly) {
				super.increaseStat(stat, amount);
			}
		}
	}
}
