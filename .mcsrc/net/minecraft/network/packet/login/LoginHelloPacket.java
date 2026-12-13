package net.minecraft.network.packet.login;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.network.NetworkHandler;
import net.minecraft.network.packet.Packet;

public class LoginHelloPacket extends Packet {
	public int protocolVersion;
	public String username;
	public long worldSeed;
	public byte dimensionId;

	public LoginHelloPacket() {
	}

	@Environment(EnvType.CLIENT)
	public LoginHelloPacket(String username, int protocolVersion) {
		this.username = username;
		this.protocolVersion = protocolVersion;
	}

	@Environment(EnvType.SERVER)
	public LoginHelloPacket(String username, int protocolVersion, long worldSeed, byte dimensionId) {
		this.username = username;
		this.protocolVersion = protocolVersion;
		this.worldSeed = worldSeed;
		this.dimensionId = (byte)dimensionId;
	}

	@Override
	public void read(DataInputStream stream) {
		this.protocolVersion = stream.readInt();
		this.username = readString(stream, 16);
		this.worldSeed = stream.readLong();
		this.dimensionId = stream.readByte();
	}

	@Override
	public void write(DataOutputStream stream) {
		stream.writeInt(this.protocolVersion);
		writeString(this.username, stream);
		stream.writeLong(this.worldSeed);
		stream.writeByte(this.dimensionId);
	}

	@Override
	public void apply(NetworkHandler networkHandler) {
		networkHandler.onHello(this);
	}

	@Override
	public int size() {
		return 4 + this.username.length() + 4 + 5;
	}
}
