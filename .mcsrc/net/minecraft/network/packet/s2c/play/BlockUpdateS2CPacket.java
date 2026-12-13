package net.minecraft.network.packet.s2c.play;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.network.NetworkHandler;
import net.minecraft.network.packet.Packet;
import net.minecraft.world.World;

public class BlockUpdateS2CPacket extends Packet {
	public int x;
	public int y;
	public int z;
	public int blockRawId;
	public int blockMetadata;

	public BlockUpdateS2CPacket() {
		this.worldPacket = true;
	}

	@Environment(EnvType.SERVER)
	public BlockUpdateS2CPacket(int x, int y, int z, World world) {
		this.worldPacket = true;
		this.x = x;
		this.y = y;
		this.z = z;
		this.blockRawId = world.getBlockId(x, y, z);
		this.blockMetadata = world.getBlockMeta(x, y, z);
	}

	@Override
	public void read(DataInputStream stream) {
		this.x = stream.readInt();
		this.y = stream.read();
		this.z = stream.readInt();
		this.blockRawId = stream.read();
		this.blockMetadata = stream.read();
	}

	@Override
	public void write(DataOutputStream stream) {
		stream.writeInt(this.x);
		stream.write(this.y);
		stream.writeInt(this.z);
		stream.write(this.blockRawId);
		stream.write(this.blockMetadata);
	}

	@Override
	public void apply(NetworkHandler networkHandler) {
		networkHandler.onBlockUpdate(this);
	}

	@Override
	public int size() {
		return 11;
	}
}
