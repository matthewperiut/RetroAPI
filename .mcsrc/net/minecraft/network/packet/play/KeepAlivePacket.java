package net.minecraft.network.packet.play;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import net.minecraft.network.NetworkHandler;
import net.minecraft.network.packet.Packet;

public class KeepAlivePacket extends Packet {
	@Override
	public void apply(NetworkHandler networkHandler) {
	}

	@Override
	public void read(DataInputStream stream) {
	}

	@Override
	public void write(DataOutputStream stream) {
	}

	@Override
	public int size() {
		return 0;
	}
}
