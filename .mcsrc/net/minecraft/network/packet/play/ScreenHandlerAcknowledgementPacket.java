package net.minecraft.network.packet.play;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import net.minecraft.network.NetworkHandler;
import net.minecraft.network.packet.Packet;

public class ScreenHandlerAcknowledgementPacket extends Packet {
	public int syncId;
	public short actionType;
	public boolean accepted;

	public ScreenHandlerAcknowledgementPacket() {
	}

	public ScreenHandlerAcknowledgementPacket(int syncId, short actionType, boolean accepter) {
		this.syncId = syncId;
		this.actionType = (short)actionType;
		this.accepted = (boolean)accepter;
	}

	@Override
	public void apply(NetworkHandler networkHandler) {
		networkHandler.onScreenHandlerAcknowledgement(this);
	}

	@Override
	public void read(DataInputStream stream) {
		this.syncId = stream.readByte();
		this.actionType = stream.readShort();
		this.accepted = stream.readByte() != 0;
	}

	@Override
	public void write(DataOutputStream stream) {
		stream.writeByte(this.syncId);
		stream.writeShort(this.actionType);
		stream.writeByte(this.accepted ? 1 : 0);
	}

	@Override
	public int size() {
		return 4;
	}
}
