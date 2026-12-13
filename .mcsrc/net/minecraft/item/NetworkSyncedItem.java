package net.minecraft.item;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.Packet;
import net.minecraft.world.World;

public class NetworkSyncedItem extends Item {
	protected NetworkSyncedItem(int i) {
		super(i);
	}

	@Environment(EnvType.SERVER)
	@Override
	public boolean isNetworkSynced() {
		return true;
	}

	@Environment(EnvType.SERVER)
	public Packet getUpdatePacket(ItemStack stack, World world, PlayerEntity player) {
		return null;
	}
}
