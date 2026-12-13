package net.minecraft.network.packet.s2c.play;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

public class EntityRotateAndMoveRelativeS2CPacket extends EntityS2CPacket {
	public EntityRotateAndMoveRelativeS2CPacket() {
		this.rotate = true;
	}

	@Environment(EnvType.SERVER)
	public EntityRotateAndMoveRelativeS2CPacket(int entityId, byte deltaX, byte deltaY, byte deltaZ, byte yaw, byte pitch) {
		super(entityId);
		this.deltaX = (byte)deltaX;
		this.deltaY = (byte)deltaY;
		this.deltaZ = (byte)deltaZ;
		this.yaw = (byte)yaw;
		this.pitch = (byte)pitch;
		this.rotate = true;
	}

	@Override
	public void read(DataInputStream stream) {
		super.read(stream);
		this.deltaX = stream.readByte();
		this.deltaY = stream.readByte();
		this.deltaZ = stream.readByte();
		this.yaw = stream.readByte();
		this.pitch = stream.readByte();
	}

	@Override
	public void write(DataOutputStream stream) {
		super.write(stream);
		stream.writeByte(this.deltaX);
		stream.writeByte(this.deltaY);
		stream.writeByte(this.deltaZ);
		stream.writeByte(this.yaw);
		stream.writeByte(this.pitch);
	}

	@Override
	public int size() {
		return 9;
	}
}
