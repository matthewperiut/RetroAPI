package net.minecraft.network.packet.s2c.play;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

public class EntityRotateS2CPacket extends EntityS2CPacket {
	public EntityRotateS2CPacket() {
		this.rotate = true;
	}

	@Environment(EnvType.SERVER)
	public EntityRotateS2CPacket(int entityId, byte yaw, byte pitch) {
		super(entityId);
		this.yaw = (byte)yaw;
		this.pitch = (byte)pitch;
		this.rotate = true;
	}

	@Override
	public void read(DataInputStream stream) {
		super.read(stream);
		this.yaw = stream.readByte();
		this.pitch = stream.readByte();
	}

	@Override
	public void write(DataOutputStream stream) {
		super.write(stream);
		stream.writeByte(this.yaw);
		stream.writeByte(this.pitch);
	}

	@Override
	public int size() {
		return 6;
	}
}
