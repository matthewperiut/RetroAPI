package net.minecraft.network.packet.s2c.play;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

public class EntityMoveRelativeS2CPacket extends EntityS2CPacket {
	public EntityMoveRelativeS2CPacket() {
	}

	@Environment(EnvType.SERVER)
	public EntityMoveRelativeS2CPacket(int entityId, byte deltaX, byte deltaY, byte deltaZ) {
		super(entityId);
		this.deltaX = (byte)deltaX;
		this.deltaY = (byte)deltaY;
		this.deltaZ = (byte)deltaZ;
	}

	@Override
	public void read(DataInputStream stream) {
		super.read(stream);
		this.deltaX = stream.readByte();
		this.deltaY = stream.readByte();
		this.deltaZ = stream.readByte();
	}

	@Override
	public void write(DataOutputStream stream) {
		super.write(stream);
		stream.writeByte(this.deltaX);
		stream.writeByte(this.deltaY);
		stream.writeByte(this.deltaZ);
	}

	@Override
	public int size() {
		return 7;
	}
}
