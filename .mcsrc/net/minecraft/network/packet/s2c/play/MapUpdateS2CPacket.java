package net.minecraft.network.packet.s2c.play;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.network.NetworkHandler;
import net.minecraft.network.packet.Packet;

public class MapUpdateS2CPacket extends Packet {
	public short itemRawId;
	public short id;
	public byte[] updateData;

	public MapUpdateS2CPacket() {
		this.worldPacket = true;
	}

	@Environment(EnvType.SERVER)
	public MapUpdateS2CPacket(short itemRawId, short id, byte[] updateData) {
		this.worldPacket = true;
		this.itemRawId = (short)itemRawId;
		this.id = (short)id;
		this.updateData = updateData;
	}

	@Override
	public void read(DataInputStream stream) {
		this.itemRawId = stream.readShort();
		this.id = stream.readShort();
		this.updateData = new byte[stream.readByte() & 0xFF];
		stream.readFully(this.updateData);
	}

	@Override
	public void write(DataOutputStream stream) {
		stream.writeShort(this.itemRawId);
		stream.writeShort(this.id);
		stream.writeByte(this.updateData.length);
		stream.write(this.updateData);
	}

	@Override
	public void apply(NetworkHandler networkHandler) {
		networkHandler.onMapUpdate(this);
	}

	@Override
	public int size() {
		return 4 + this.updateData.length;
	}
}
