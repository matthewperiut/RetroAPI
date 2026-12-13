package net.minecraft.network.packet.play;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

public class PlayerMoveLookAndOnGroundPacket extends PlayerMovePacket {
	public PlayerMoveLookAndOnGroundPacket() {
		this.changeLook = true;
	}

	@Environment(EnvType.CLIENT)
	public PlayerMoveLookAndOnGroundPacket(float yaw, float pitch, boolean onGround) {
		this.yaw = yaw;
		this.pitch = pitch;
		this.onGround = (boolean)onGround;
		this.changeLook = true;
	}

	@Override
	public void read(DataInputStream stream) {
		this.yaw = stream.readFloat();
		this.pitch = stream.readFloat();
		super.read(stream);
	}

	@Override
	public void write(DataOutputStream stream) {
		stream.writeFloat(this.yaw);
		stream.writeFloat(this.pitch);
		super.write(stream);
	}

	@Override
	public int size() {
		return 9;
	}
}
