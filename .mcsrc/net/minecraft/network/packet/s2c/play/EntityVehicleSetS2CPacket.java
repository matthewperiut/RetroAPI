package net.minecraft.network.packet.s2c.play;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.Entity;
import net.minecraft.network.NetworkHandler;
import net.minecraft.network.packet.Packet;

public class EntityVehicleSetS2CPacket extends Packet {
	public int id;
	public int vehicleId;

	public EntityVehicleSetS2CPacket() {
	}

	@Environment(EnvType.SERVER)
	public EntityVehicleSetS2CPacket(Entity entity, Entity vehicle) {
		this.id = entity.id;
		this.vehicleId = vehicle != null ? vehicle.id : -1;
	}

	@Override
	public int size() {
		return 8;
	}

	@Override
	public void read(DataInputStream stream) {
		this.id = stream.readInt();
		this.vehicleId = stream.readInt();
	}

	@Override
	public void write(DataOutputStream stream) {
		stream.writeInt(this.id);
		stream.writeInt(this.vehicleId);
	}

	@Override
	public void apply(NetworkHandler networkHandler) {
		networkHandler.onEntityVehicleSet(this);
	}
}
