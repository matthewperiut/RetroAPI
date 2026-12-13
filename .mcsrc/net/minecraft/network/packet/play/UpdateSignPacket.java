package net.minecraft.network.packet.play;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import net.minecraft.network.NetworkHandler;
import net.minecraft.network.packet.Packet;

public class UpdateSignPacket extends Packet {
	public int x;
	public int y;
	public int z;
	public String[] text;

	public UpdateSignPacket() {
		this.worldPacket = true;
	}

	public UpdateSignPacket(int x, int y, int z, String[] text) {
		this.worldPacket = true;
		this.x = x;
		this.y = y;
		this.z = z;
		this.text = text;
	}

	@Override
	public void read(DataInputStream stream) {
		this.x = stream.readInt();
		this.y = stream.readShort();
		this.z = stream.readInt();
		this.text = new String[4];

		for (int i = 0; i < 4; i++) {
			this.text[i] = readString(stream, 15);
		}
	}

	@Override
	public void write(DataOutputStream stream) {
		stream.writeInt(this.x);
		stream.writeShort(this.y);
		stream.writeInt(this.z);

		for (int i = 0; i < 4; i++) {
			writeString(this.text[i], stream);
		}
	}

	@Override
	public void apply(NetworkHandler networkHandler) {
		networkHandler.handleUpdateSign(this);
	}

	@Override
	public int size() {
		int i = 0;

		for (int j = 0; j < 4; j++) {
			i += this.text[j].length();
		}

		return i;
	}
}
