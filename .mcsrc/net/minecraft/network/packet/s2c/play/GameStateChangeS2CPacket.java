package net.minecraft.network.packet.s2c.play;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.network.NetworkHandler;
import net.minecraft.network.packet.Packet;

public class GameStateChangeS2CPacket extends Packet {
	public static final String[] REASONS = new String[]{"tile.bed.notValid", null, null};
	public int reason;

	public GameStateChangeS2CPacket() {
	}

	@Environment(EnvType.SERVER)
	public GameStateChangeS2CPacket(int reason) {
		this.reason = reason;
	}

	@Override
	public void read(DataInputStream stream) {
		this.reason = stream.readByte();
	}

	@Override
	public void write(DataOutputStream stream) {
		stream.writeByte(this.reason);
	}

	@Override
	public void apply(NetworkHandler networkHandler) {
		networkHandler.onGameStateChange(this);
	}

	@Override
	public int size() {
		return 1;
	}
}
