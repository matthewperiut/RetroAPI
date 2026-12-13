package net.minecraft.network.packet.s2c.play;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.network.NetworkHandler;
import net.minecraft.network.packet.Packet;

public class EntityDestroyS2CPacket extends Packet {
	public int id;

	public EntityDestroyS2CPacket() {
	}

	@Environment(EnvType.SERVER)
	public EntityDestroyS2CPacket(int id) {
		this.id = id;
	}

	@Override
	public void read(DataInputStream stream) {
		this.id = stream.readInt();
	}

	@Override
	public void write(DataOutputStream stream) {
		stream.writeInt(this.id);
	}

	@Override
	public void apply(NetworkHandler networkHandler) {
		networkHandler.onEntityDestroy(this);
	}

	@Override
	public int size() {
		return 4;
	}
}
