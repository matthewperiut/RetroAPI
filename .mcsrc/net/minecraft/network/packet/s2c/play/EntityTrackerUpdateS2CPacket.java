package net.minecraft.network.packet.s2c.play;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.DataTrackerEntry;
import net.minecraft.network.NetworkHandler;
import net.minecraft.network.packet.Packet;

public class EntityTrackerUpdateS2CPacket extends Packet {
	public int id;
	private List<DataTrackerEntry> trackedValues;

	public EntityTrackerUpdateS2CPacket() {
	}

	@Environment(EnvType.SERVER)
	public EntityTrackerUpdateS2CPacket(int entityId, DataTracker dataTracker) {
		this.id = entityId;
		this.trackedValues = dataTracker.getDirtyEntries();
	}

	@Override
	public void read(DataInputStream stream) {
		this.id = stream.readInt();
		this.trackedValues = DataTracker.readEntries(stream);
	}

	@Override
	public void write(DataOutputStream stream) {
		stream.writeInt(this.id);
		DataTracker.writeEntries(this.trackedValues, stream);
	}

	@Override
	public void apply(NetworkHandler networkHandler) {
		networkHandler.onEntityTrackerUpdate(this);
	}

	@Override
	public int size() {
		return 5;
	}

	@Environment(EnvType.CLIENT)
	public List<DataTrackerEntry> getTrackedValues() {
		return this.trackedValues;
	}
}
