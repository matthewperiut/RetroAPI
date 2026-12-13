package net.minecraft.network.packet.s2c.play;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.network.NetworkHandler;
import net.minecraft.network.packet.Packet;

public class IncreaseStatS2CPacket extends Packet {
	public int statId;
	public int amount;

	public IncreaseStatS2CPacket() {
	}

	@Environment(EnvType.SERVER)
	public IncreaseStatS2CPacket(int statId, int amount) {
		this.statId = statId;
		this.amount = amount;
	}

	@Override
	public void apply(NetworkHandler networkHandler) {
		networkHandler.onIncreaseStat(this);
	}

	@Override
	public void read(DataInputStream stream) {
		this.statId = stream.readInt();
		this.amount = stream.readByte();
	}

	@Override
	public void write(DataOutputStream stream) {
		stream.writeInt(this.statId);
		stream.writeByte(this.amount);
	}

	@Override
	public int size() {
		return 6;
	}
}
