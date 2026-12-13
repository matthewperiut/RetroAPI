package net.minecraft.network.packet.s2c.play;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.network.NetworkHandler;
import net.minecraft.network.packet.Packet;

public class EntityStatusS2CPacket extends Packet {
	public int id;
	public byte status;

	public EntityStatusS2CPacket() {
	}

	@Environment(EnvType.SERVER)
	public EntityStatusS2CPacket(int entityId, byte status) {
		this.id = entityId;
		this.status = (byte)status;
	}

	@Override
	public void read(DataInputStream stream) {
		this.id = stream.readInt();
		this.status = stream.readByte();
	}

	@Override
	public void write(DataOutputStream stream) {
		stream.writeInt(this.id);
		stream.writeByte(this.status);
	}

	@Override
	public void apply(NetworkHandler networkHandler) {
		networkHandler.onEntityStatus(this);
	}

	@Override
	public int size() {
		return 5;
	}
}
