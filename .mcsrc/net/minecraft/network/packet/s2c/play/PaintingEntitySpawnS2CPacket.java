package net.minecraft.network.packet.s2c.play;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import net.minecraft.entity.decoration.painting.PaintingEntity;
import net.minecraft.entity.decoration.painting.PaintingVariants;
import net.minecraft.network.NetworkHandler;
import net.minecraft.network.packet.Packet;

public class PaintingEntitySpawnS2CPacket extends Packet {
	public int id;
	public int x;
	public int y;
	public int z;
	public int facing;
	public String variant;

	public PaintingEntitySpawnS2CPacket() {
	}

	public PaintingEntitySpawnS2CPacket(PaintingEntity paintingEntity) {
		this.id = paintingEntity.id;
		this.x = paintingEntity.attachmentX;
		this.y = paintingEntity.attachmentY;
		this.z = paintingEntity.attachmentZ;
		this.facing = paintingEntity.facing;
		this.variant = paintingEntity.variant.id;
	}

	@Override
	public void read(DataInputStream stream) {
		this.id = stream.readInt();
		this.variant = readString(stream, PaintingVariants.LONGEST_NAME_LENGTH);
		this.x = stream.readInt();
		this.y = stream.readInt();
		this.z = stream.readInt();
		this.facing = stream.readInt();
	}

	@Override
	public void write(DataOutputStream stream) {
		stream.writeInt(this.id);
		writeString(this.variant, stream);
		stream.writeInt(this.x);
		stream.writeInt(this.y);
		stream.writeInt(this.z);
		stream.writeInt(this.facing);
	}

	@Override
	public void apply(NetworkHandler networkHandler) {
		networkHandler.onPaintingEntitySpawn(this);
	}

	@Override
	public int size() {
		return 24;
	}
}
