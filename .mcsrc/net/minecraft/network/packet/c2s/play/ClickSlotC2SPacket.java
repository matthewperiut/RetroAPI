package net.minecraft.network.packet.c2s.play;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.item.ItemStack;
import net.minecraft.network.NetworkHandler;
import net.minecraft.network.packet.Packet;

public class ClickSlotC2SPacket extends Packet {
	public int syncId;
	public int slot;
	public int button;
	public short actionType;
	public ItemStack stack;
	public boolean holdingShift;

	public ClickSlotC2SPacket() {
	}

	@Environment(EnvType.CLIENT)
	public ClickSlotC2SPacket(int syncId, int slot, int button, boolean holdingShift, ItemStack stack, short actionType) {
		this.syncId = syncId;
		this.slot = slot;
		this.button = button;
		this.stack = stack;
		this.actionType = (short)actionType;
		this.holdingShift = (boolean)holdingShift;
	}

	@Override
	public void apply(NetworkHandler networkHandler) {
		networkHandler.onClickSlot(this);
	}

	@Override
	public void read(DataInputStream stream) {
		this.syncId = stream.readByte();
		this.slot = stream.readShort();
		this.button = stream.readByte();
		this.actionType = stream.readShort();
		this.holdingShift = stream.readBoolean();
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
		stream.writeByte(this.button);
		stream.writeShort(this.actionType);
		stream.writeBoolean(this.holdingShift);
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
		return 11;
	}
}
