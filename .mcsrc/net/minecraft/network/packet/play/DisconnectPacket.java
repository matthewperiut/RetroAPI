package net.minecraft.network.packet.play;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import net.minecraft.network.NetworkHandler;
import net.minecraft.network.packet.Packet;

public class DisconnectPacket extends Packet {
	public String reason;

	public DisconnectPacket() {
	}

	public DisconnectPacket(String reason) {
		this.reason = reason;
	}

	@Override
	public void read(DataInputStream stream) {
		this.reason = readString(stream, 100);
	}

	@Override
	public void write(DataOutputStream stream) {
		writeString(this.reason, stream);
	}

	@Override
	public void apply(NetworkHandler networkHandler) {
		networkHandler.onDisconnect(this);
	}

	@Override
	public int size() {
		return this.reason.length();
	}
}
