package net.minecraft.network.packet.handshake;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import net.minecraft.network.NetworkHandler;
import net.minecraft.network.packet.Packet;

public class HandshakePacket extends Packet {
	public String name;

	public HandshakePacket() {
	}

	public HandshakePacket(String name) {
		this.name = name;
	}

	@Override
	public void read(DataInputStream stream) {
		this.name = readString(stream, 32);
	}

	@Override
	public void write(DataOutputStream stream) {
		writeString(this.name, stream);
	}

	@Override
	public void apply(NetworkHandler networkHandler) {
		networkHandler.onHandshake(this);
	}

	@Override
	public int size() {
		return 4 + this.name.length() + 4;
	}
}
