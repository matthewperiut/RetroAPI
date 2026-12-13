package net.minecraft.network.packet.s2c.play;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.network.NetworkHandler;
import net.minecraft.network.packet.Packet;

public class EntityS2CPacket extends Packet {
	public int id;
	public byte deltaX;
	public byte deltaY;
	public byte deltaZ;
	public byte yaw;
	public byte pitch;
	public boolean rotate = false;

	public EntityS2CPacket() {
	}

	@Environment(EnvType.SERVER)
	public EntityS2CPacket(int entityId) {
		this.id = entityId;
	}

	@Override
	public void read(DataInputStream stream) {
		this.id = stream.readInt();
	}

	@Override
	public void write(DataOutputStream stream) {
		stream.writeInt(this.id);
	}

	@Override
	public void apply(NetworkHandler networkHandler) {
		networkHandler.onEntity(this);
	}

	@Override
	public int size() {
		return 4;
	}
}
