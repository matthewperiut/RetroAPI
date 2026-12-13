package net.minecraft.network.packet.s2c.play;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.network.NetworkHandler;
import net.minecraft.network.packet.Packet;

public class WorldTimeUpdateS2CPacket extends Packet {
	public long time;

	public WorldTimeUpdateS2CPacket() {
	}

	@Environment(EnvType.SERVER)
	public WorldTimeUpdateS2CPacket(long time) {
		this.time = time;
	}

	@Override
	public void read(DataInputStream stream) {
		this.time = stream.readLong();
	}

	@Override
	public void write(DataOutputStream stream) {
		stream.writeLong(this.time);
	}

	@Override
	public void apply(NetworkHandler networkHandler) {
		networkHandler.onWorldTimeUpdate(this);
	}

	@Override
	public int size() {
		return 8;
	}
}
