package net.minecraft.network.packet.play;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

public class PlayerMovePositionAndOnGroundPacket extends PlayerMovePacket {
	public PlayerMovePositionAndOnGroundPacket() {
		this.changePosition = true;
	}

	@Environment(EnvType.CLIENT)
	public PlayerMovePositionAndOnGroundPacket(double x, double y, double eyeHeight, double z, boolean onGround) {
		this.x = x;
		this.y = y;
		this.eyeHeight = eyeHeight;
		this.z = z;
		this.onGround = (boolean)onGround;
		this.changePosition = true;
	}

	@Override
	public void read(DataInputStream stream) {
		this.x = stream.readDouble();
		this.y = stream.readDouble();
		this.eyeHeight = stream.readDouble();
		this.z = stream.readDouble();
		super.read(stream);
	}

	@Override
	public void write(DataOutputStream stream) {
		stream.writeDouble(this.x);
		stream.writeDouble(this.y);
		stream.writeDouble(this.eyeHeight);
		stream.writeDouble(this.z);
		super.write(stream);
	}

	@Override
	public int size() {
		return 33;
	}
}
