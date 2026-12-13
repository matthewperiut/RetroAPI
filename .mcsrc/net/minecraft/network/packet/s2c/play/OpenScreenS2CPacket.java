package net.minecraft.network.packet.s2c.play;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.network.NetworkHandler;
import net.minecraft.network.packet.Packet;

public class OpenScreenS2CPacket extends Packet {
	public int syncId;
	public int screenHandlerId;
	public String name;
	public int size;

	public OpenScreenS2CPacket() {
	}

	@Environment(EnvType.SERVER)
	public OpenScreenS2CPacket(int syncId, int screenHandlerId, String name, int size) {
		this.syncId = syncId;
		this.screenHandlerId = screenHandlerId;
		this.name = name;
		this.size = size;
	}

	@Override
	public void apply(NetworkHandler networkHandler) {
		networkHandler.onOpenScreen(this);
	}

	@Override
	public void read(DataInputStream stream) {
		this.syncId = stream.readByte();
		this.screenHandlerId = stream.readByte();
		this.name = stream.readUTF();
		this.size = stream.readByte();
	}

	@Override
	public void write(DataOutputStream stream) {
		stream.writeByte(this.syncId);
		stream.writeByte(this.screenHandlerId);
		stream.writeUTF(this.name);
		stream.writeByte(this.size);
	}

	@Override
	public int size() {
		return 3 + this.name.length();
	}
}
