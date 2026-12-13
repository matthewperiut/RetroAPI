package net.minecraft.network.packet.s2c.play;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.network.NetworkHandler;
import net.minecraft.network.packet.Packet;

public class PlayerSpawnPositionS2CPacket extends Packet {
	public int x;
	public int y;
	public int z;

	public PlayerSpawnPositionS2CPacket() {
	}

	@Environment(EnvType.SERVER)
	public PlayerSpawnPositionS2CPacket(int x, int y, int z) {
		this.x = x;
		this.y = y;
		this.z = z;
	}

	@Override
	public void read(DataInputStream stream) {
		this.x = stream.readInt();
		this.y = stream.readInt();
		this.z = stream.readInt();
	}

	@Override
	public void write(DataOutputStream stream) {
		stream.writeInt(this.x);
		stream.writeInt(this.y);
		stream.writeInt(this.z);
	}

	@Override
	public void apply(NetworkHandler networkHandler) {
		networkHandler.onPlayerSpawnPosition(this);
	}

	@Override
	public int size() {
		return 12;
	}
}
