package net.minecraft.network.packet.s2c.play;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.item.ItemStack;
import net.minecraft.network.NetworkHandler;
import net.minecraft.network.packet.Packet;

public class ScreenHandlerSlotUpdateS2CPacket extends Packet {
	public int syncId;
	public int slot;
	public ItemStack stack;

	public ScreenHandlerSlotUpdateS2CPacket() {
	}

	@Environment(EnvType.SERVER)
	public ScreenHandlerSlotUpdateS2CPacket(int syncId, int slot, ItemStack stack) {
		this.syncId = syncId;
		this.slot = slot;
		this.stack = stack == null ? stack : stack.copy();
	}

	@Override
	public void apply(NetworkHandler networkHandler) {
		networkHandler.onScreenHandlerSlotUpdate(this);
	}

	@Override
	public void read(DataInputStream stream) {
		this.syncId = stream.readByte();
		this.slot = stream.readShort();
		int i = stream.readShort();
		if (i >= 0) {
			int j = stream.readByte();
			int k = stream.readShort();
			this.stack = new ItemStack(i, j, k);
		} else {
			this.stack = null;
		}
	}

	@Override
	public void write(DataOutputStream stream) {
		stream.writeByte(this.syncId);
		stream.writeShort(this.slot);
		if (this.stack == null) {
			stream.writeShort(-1);
		} else {
			stream.writeShort(this.stack.itemId);
			stream.writeByte(this.stack.count);
			stream.writeShort(this.stack.getDamage());
		}
	}

	@Override
	public int size() {
		return 8;
	}
}
