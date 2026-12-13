package net.minecraft.network.packet.s2c.play;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.EntityRegistry;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.DataTrackerEntry;
import net.minecraft.network.NetworkHandler;
import net.minecraft.network.packet.Packet;
import net.minecraft.util.math.MathHelper;

public class LivingEntitySpawnS2CPacket extends Packet {
	public int id;
	public byte entityType;
	public int x;
	public int y;
	public int z;
	public byte yaw;
	public byte pitch;
	private DataTracker dataTracker;
	private List<DataTrackerEntry> trackedValues;

	public LivingEntitySpawnS2CPacket() {
	}

	public LivingEntitySpawnS2CPacket(LivingEntity livingEntity) {
		this.id = livingEntity.id;
		this.entityType = (byte)EntityRegistry.getRawId(livingEntity);
		this.x = MathHelper.floor(livingEntity.x * 32.0);
		this.y = MathHelper.floor(livingEntity.y * 32.0);
		this.z = MathHelper.floor(livingEntity.z * 32.0);
		this.yaw = (byte)(livingEntity.yaw * 256.0F / 360.0F);
		this.pitch = (byte)(livingEntity.pitch * 256.0F / 360.0F);
		this.dataTracker = livingEntity.getDataTracker();
	}

	@Override
	public void read(DataInputStream stream) {
		this.id = stream.readInt();
		this.entityType = stream.readByte();
		this.x = stream.readInt();
		this.y = stream.readInt();
		this.z = stream.readInt();
		this.yaw = stream.readByte();
		this.pitch = stream.readByte();
		this.trackedValues = DataTracker.readEntries(stream);
	}

	@Override
	public void write(DataOutputStream stream) {
		stream.writeInt(this.id);
		stream.writeByte(this.entityType);
		stream.writeInt(this.x);
		stream.writeInt(this.y);
		stream.writeInt(this.z);
		stream.writeByte(this.yaw);
		stream.writeByte(this.pitch);
		this.dataTracker.writeAllEntries(stream);
	}

	@Override
	public void apply(NetworkHandler networkHandler) {
		networkHandler.onLivingEntitySpawn(this);
	}

	@Override
	public int size() {
		return 20;
	}

	@Environment(EnvType.CLIENT)
	public List<DataTrackerEntry> getTrackedValues() {
		return this.trackedValues;
	}
}
