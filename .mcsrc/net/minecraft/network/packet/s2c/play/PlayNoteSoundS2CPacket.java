package net.minecraft.network.packet.s2c.play;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.network.NetworkHandler;
import net.minecraft.network.packet.Packet;

public class PlayNoteSoundS2CPacket extends Packet {
	public int x;
	public int y;
	public int z;
	public int instrument;
	public int pitch;

	public PlayNoteSoundS2CPacket() {
	}

	@Environment(EnvType.SERVER)
	public PlayNoteSoundS2CPacket(int x, int y, int z, int instrument, int pitch) {
		this.x = x;
		this.y = y;
		this.z = z;
		this.instrument = instrument;
		this.pitch = pitch;
	}

	@Override
	public void read(DataInputStream stream) {
		this.x = stream.readInt();
		this.y = stream.readShort();
		this.z = stream.readInt();
		this.instrument = stream.read();
		this.pitch = stream.read();
	}

	@Override
	public void write(DataOutputStream stream) {
		stream.writeInt(this.x);
		stream.writeShort(this.y);
		stream.writeInt(this.z);
		stream.write(this.instrument);
		stream.write(this.pitch);
	}

	@Override
	public void apply(NetworkHandler networkHandler) {
		networkHandler.onPlayNoteSound(this);
	}

	@Override
	public int size() {
		return 12;
	}
}
