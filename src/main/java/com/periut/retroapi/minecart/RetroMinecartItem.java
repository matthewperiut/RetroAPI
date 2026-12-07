package com.periut.retroapi.minecart;

import net.minecraft.block.RailBlock;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.MinecartItem;
import net.minecraft.world.World;

/**
 * Item that places a {@link MinecartType}'s cart on a rail, like vanilla's {@code MinecartItem}.
 * Binds itself to the type (meta 0) on construction. Register it like any item:
 * {@code RetroItemAccess.of(new RetroMinecartItem(RetroItemAccess.AUTO_ID, type)).texture(..).register(..)}.
 */
public class RetroMinecartItem extends MinecartItem {
	private final MinecartType cartType;

	public RetroMinecartItem(int id, MinecartType cartType) {
		super(id, 0);
		this.cartType = cartType;
		MinecartTypes.bindItem(cartType, this, 0);
	}

	public MinecartType getCartType() {
		return cartType;
	}

	@Override
	public boolean useOnBlock(ItemStack stack, PlayerEntity user, World world, int x, int y, int z, int side) {
		if (!RailBlock.isRail(world.getBlockId(x, y, z))) {
			return false;
		}
		if (!world.isRemote) {
			world.spawnEntity(cartType.create(world, x + 0.5F, y + 0.5F, z + 0.5F));
		}
		stack.count--;
		return true;
	}
}
