package net.minecraft.network.packet.s2c.play;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import net.minecraft.network.NetworkHandler;
import net.minecraft.network.packet.Packet;

public class CloseScreenS2CPacket extends Packet {
	public int syncId;

	public CloseScreenS2CPacket() {
	}

	public CloseScreenS2CPacket(int syncId) {
		this.syncId = syncId;
	}

	@Override
	public void apply(NetworkHandler networkHandler) {
		networkHandler.onCloseScreen(this);
	}

	@Override
	public void read(DataInputStream stream) {
		this.syncId = stream.readByte();
	}

	@Override
	public void write(DataOutputStream stream) {
		stream.writeByte(this.syncId);
	}

	@Override
	public int size() {
		return 1;
	}
}
