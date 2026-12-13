package net.minecraft.network.packet.s2c.play;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.util.HashSet;
import java.util.Set;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.network.NetworkHandler;
import net.minecraft.network.packet.Packet;
import net.minecraft.util.math.BlockPos;

public class ExplosionS2CPacket extends Packet {
	public double x;
	public double y;
	public double z;
	public float radius;
	public Set<BlockPos> affectedBlocks;

	public ExplosionS2CPacket() {
	}

	@Environment(EnvType.SERVER)
	public ExplosionS2CPacket(double x, double y, double z, float radius, Set<BlockPos> affectedBlocks) {
		this.x = x;
		this.y = y;
		this.z = z;
		this.radius = radius;
		this.affectedBlocks = new HashSet<>(affectedBlocks);
	}

	@Override
	public void read(DataInputStream stream) {
		this.x = stream.readDouble();
		this.y = stream.readDouble();
		this.z = stream.readDouble();
		this.radius = stream.readFloat();
		int i = stream.readInt();
		this.affectedBlocks = new HashSet<>();
		int j = (int)this.x;
		int k = (int)this.y;
		int l = (int)this.z;

		for (int m = 0; m < i; m++) {
			int n = stream.readByte() + j;
			int o = stream.readByte() + k;
			int p = stream.readByte() + l;
			this.affectedBlocks.add(new BlockPos(n, o, p));
		}
	}

	@Override
	public void write(DataOutputStream stream) {
		stream.writeDouble(this.x);
		stream.writeDouble(this.y);
		stream.writeDouble(this.z);
		stream.writeFloat(this.radius);
		stream.writeInt(this.affectedBlocks.size());
		int i = (int)this.x;
		int j = (int)this.y;
		int k = (int)this.z;

		for (BlockPos blockPos : this.affectedBlocks) {
			int l = blockPos.x - i;
			int m = blockPos.y - j;
			int n = blockPos.z - k;
			stream.writeByte(l);
			stream.writeByte(m);
			stream.writeByte(n);
		}
	}

	@Override
	public void apply(NetworkHandler networkHandler) {
		networkHandler.onExplosion(this);
	}

	@Override
	public int size() {
		return 32 + this.affectedBlocks.size() * 3;
	}
}
