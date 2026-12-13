package com.periut.retronetwork.sync;

import io.netty.buffer.ByteBuf;

import net.minecraft.item.ItemStack;

/** Stack encoding for {@link SyncChannels#CLICK}: what {@code ItemStack.areEqual} compares, nothing more. */
public final class ClickWire {

	private ClickWire() {}

	public static void write(ByteBuf buf, ItemStack stack) {
		if (stack == null) {
			buf.writeShort(-1);
		} else {
			buf.writeShort(stack.itemId);
			buf.writeByte(stack.count);
			buf.writeShort(stack.getDamage());
		}
	}

	public static ItemStack read(ByteBuf buf) {
		int id = buf.readShort();
		if (id < 0) return null;
		int count = buf.readByte();
		int damage = buf.readShort();
		return new ItemStack(id, count, damage);
	}
}
