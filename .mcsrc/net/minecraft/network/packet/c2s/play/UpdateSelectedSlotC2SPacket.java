package net.minecraft.network.packet.c2s.play;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.network.NetworkHandler;
import net.minecraft.network.packet.Packet;

public class UpdateSelectedSlotC2SPacket extends Packet {
	public int selectedSlot;

	public UpdateSelectedSlotC2SPacket() {
	}

	@Environment(EnvType.CLIENT)
	public UpdateSelectedSlotC2SPacket(int selectedSlot) {
		this.selectedSlot = selectedSlot;
	}

	@Override
	public void read(DataInputStream stream) {
		this.selectedSlot = stream.readShort();
	}

	@Override
	public void write(DataOutputStream stream) {
		stream.writeShort(this.selectedSlot);
	}

	@Override
	public void apply(NetworkHandler networkHandler) {
		networkHandler.onUpdateSelectedSlot(this);
	}

	@Override
	public int size() {
		return 2;
	}
}
