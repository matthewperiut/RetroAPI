package net.minecraft.network.packet.s2c.play;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.network.NetworkHandler;
import net.minecraft.network.packet.Packet;

public class WorldEventS2CPacket extends Packet {
	public int eventId;
	public int data;
	public int x;
	public int y;
	public int z;

	public WorldEventS2CPacket() {
	}

	@Environment(EnvType.SERVER)
	public WorldEventS2CPacket(int eventId, int x, int y, int z, int data) {
		this.eventId = eventId;
		this.x = x;
		this.y = y;
		this.z = z;
		this.data = data;
	}

	@Override
	public void read(DataInputStream stream) {
		this.eventId = stream.readInt();
		this.x = stream.readInt();
		this.y = stream.readByte();
		this.z = stream.readInt();
		this.data = stream.readInt();
	}

	@Override
	public void write(DataOutputStream stream) {
		stream.writeInt(this.eventId);
		stream.writeInt(this.x);
		stream.writeByte(this.y);
		stream.writeInt(this.z);
		stream.writeInt(this.data);
	}

	@Override
	public void apply(NetworkHandler networkHandler) {
		networkHandler.onWorldEvent(this);
	}

	@Override
	public int size() {
		return 20;
	}
}
