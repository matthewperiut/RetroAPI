package net.minecraft.network.packet.c2s.play;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.network.NetworkHandler;
import net.minecraft.network.packet.Packet;

public class PlayerInteractEntityC2SPacket extends Packet {
	public int playerId;
	public int entityId;
	public int isLeftClick;

	public PlayerInteractEntityC2SPacket() {
	}

	@Environment(EnvType.CLIENT)
	public PlayerInteractEntityC2SPacket(int playerId, int entityId, int isLeftClick) {
		this.playerId = playerId;
		this.entityId = entityId;
		this.isLeftClick = isLeftClick;
	}

	@Override
	public void read(DataInputStream stream) {
		this.playerId = stream.readInt();
		this.entityId = stream.readInt();
		this.isLeftClick = stream.readByte();
	}

	@Override
	public void write(DataOutputStream stream) {
		stream.writeInt(this.playerId);
		stream.writeInt(this.entityId);
		stream.writeByte(this.isLeftClick);
	}

	@Override
	public void apply(NetworkHandler networkHandler) {
		networkHandler.handleInteractEntity(this);
	}

	@Override
	public int size() {
		return 9;
	}
}
