package net.minecraft.network.packet.s2c.play;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.network.NetworkHandler;
import net.minecraft.network.packet.Packet;

public class ChunkStatusUpdateS2CPacket extends Packet {
	public int x;
	public int z;
	public boolean load;

	public ChunkStatusUpdateS2CPacket() {
		this.worldPacket = false;
	}

	@Environment(EnvType.SERVER)
	public ChunkStatusUpdateS2CPacket(int x, int z, boolean load) {
		this.worldPacket = false;
		this.x = x;
		this.z = z;
		this.load = (boolean)load;
	}

	@Override
	public void read(DataInputStream stream) {
		this.x = stream.readInt();
		this.z = stream.readInt();
		this.load = stream.read() != 0;
	}

	@Override
	public void write(DataOutputStream stream) {
		stream.writeInt(this.x);
		stream.writeInt(this.z);
		stream.write(this.load ? 1 : 0);
	}

	@Override
	public void apply(NetworkHandler networkHandler) {
		networkHandler.onChunkStatusUpdate(this);
	}

	@Override
	public int size() {
		return 9;
	}
}
