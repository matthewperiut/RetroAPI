package net.minecraft.network.packet.c2s.play;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.network.NetworkHandler;
import net.minecraft.network.packet.Packet;

public class PlayerInputC2SPacket extends Packet {
	private float sideways;
	private float forward;
	private boolean jumping;
	private boolean sneaking;
	private float pitch;
	private float yaw;

	@Override
	public void read(DataInputStream stream) {
		this.sideways = stream.readFloat();
		this.forward = stream.readFloat();
		this.pitch = stream.readFloat();
		this.yaw = stream.readFloat();
		this.jumping = stream.readBoolean();
		this.sneaking = stream.readBoolean();
	}

	@Override
	public void write(DataOutputStream stream) {
		stream.writeFloat(this.sideways);
		stream.writeFloat(this.forward);
		stream.writeFloat(this.pitch);
		stream.writeFloat(this.yaw);
		stream.writeBoolean(this.jumping);
		stream.writeBoolean(this.sneaking);
	}

	@Override
	public void apply(NetworkHandler networkHandler) {
		networkHandler.onPlayerInput(this);
	}

	@Override
	public int size() {
		return 18;
	}

	@Environment(EnvType.SERVER)
	public float getSideways() {
		return this.sideways;
	}

	@Environment(EnvType.SERVER)
	public float getPitch() {
		return this.pitch;
	}

	@Environment(EnvType.SERVER)
	public float getForward() {
		return this.forward;
	}

	@Environment(EnvType.SERVER)
	public float getYaw() {
		return this.yaw;
	}

	@Environment(EnvType.SERVER)
	public boolean isJumping() {
		return this.jumping;
	}

	@Environment(EnvType.SERVER)
	public boolean isSneaking() {
		return this.sneaking;
	}
}
