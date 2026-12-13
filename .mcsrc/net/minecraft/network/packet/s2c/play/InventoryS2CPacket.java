package net.minecraft.network.packet.s2c.play;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.item.ItemStack;
import net.minecraft.network.NetworkHandler;
import net.minecraft.network.packet.Packet;

public class InventoryS2CPacket extends Packet {
	public int syncId;
	public ItemStack[] contents;

	public InventoryS2CPacket() {
	}

	@Environment(EnvType.SERVER)
	public InventoryS2CPacket(int syncId, List<ItemStack> contents) {
		this.syncId = syncId;
		this.contents = new ItemStack[contents.size()];

		for (int i = 0; i < this.contents.length; i++) {
			ItemStack itemStack = (ItemStack)contents.get(i);
			this.contents[i] = itemStack == null ? null : itemStack.copy();
		}
	}

	@Override
	public void read(DataInputStream stream) {
		this.syncId = stream.readByte();
		int i = stream.readShort();
		this.contents = new ItemStack[i];

		for (int j = 0; j < i; j++) {
			int k = stream.readShort();
			if (k >= 0) {
				int l = stream.readByte();
				int m = stream.readShort();
				this.contents[j] = new ItemStack(k, l, m);
			}
		}
	}

	@Override
	public void write(DataOutputStream stream) {
		stream.writeByte(this.syncId);
		stream.writeShort(this.contents.length);

		for (int i = 0; i < this.contents.length; i++) {
			if (this.contents[i] == null) {
				stream.writeShort(-1);
			} else {
				stream.writeShort((short)this.contents[i].itemId);
				stream.writeByte((byte)this.contents[i].count);
				stream.writeShort((short)this.contents[i].getDamage());
			}
		}
	}

	@Override
	public void apply(NetworkHandler networkHandler) {
		networkHandler.onInventory(this);
	}

	@Override
	public int size() {
		return 3 + this.contents.length * 5;
	}
}
