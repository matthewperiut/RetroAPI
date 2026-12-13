package net.minecraft.network.packet.play;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import net.minecraft.network.NetworkHandler;
import net.minecraft.network.packet.Packet;

public class PlayerRespawnPacket extends Packet {
	public byte dimensionRawId;

	public PlayerRespawnPacket() {
	}

	public PlayerRespawnPacket(byte dimension) {
		this.dimensionRawId = (byte)dimension;
	}

	@Override
	public void apply(NetworkHandler networkHandler) {
		networkHandler.onPlayerRespawn(this);
	}

	@Override
	public void read(DataInputStream stream) {
		this.dimensionRawId = stream.readByte();
	}

	@Override
	public void write(DataOutputStream stream) {
		stream.writeByte(this.dimensionRawId);
	}

	@Override
	public int size() {
		return 1;
	}
}
