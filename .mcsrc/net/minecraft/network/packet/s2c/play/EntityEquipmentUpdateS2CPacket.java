package net.minecraft.network.packet.s2c.play;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.item.ItemStack;
import net.minecraft.network.NetworkHandler;
import net.minecraft.network.packet.Packet;

public class EntityEquipmentUpdateS2CPacket extends Packet {
	public int id;
	public int slot;
	public int itemRawId;
	public int itemDamage;

	public EntityEquipmentUpdateS2CPacket() {
	}

	@Environment(EnvType.SERVER)
	public EntityEquipmentUpdateS2CPacket(int id, int slot, ItemStack itemStack) {
		this.id = id;
		this.slot = slot;
		if (itemStack == null) {
			this.itemRawId = -1;
			this.itemDamage = 0;
		} else {
			this.itemRawId = itemStack.itemId;
			this.itemDamage = itemStack.getDamage();
		}
	}

	@Override
	public void read(DataInputStream stream) {
		this.id = stream.readInt();
		this.slot = stream.readShort();
		this.itemRawId = stream.readShort();
		this.itemDamage = stream.readShort();
	}

	@Override
	public void write(DataOutputStream stream) {
		stream.writeInt(this.id);
		stream.writeShort(this.slot);
		stream.writeShort(this.itemRawId);
		stream.writeShort(this.itemDamage);
	}

	@Override
	public void apply(NetworkHandler networkHandler) {
		networkHandler.onEntityEquipmentUpdate(this);
	}

	@Override
	public int size() {
		return 8;
	}
}
