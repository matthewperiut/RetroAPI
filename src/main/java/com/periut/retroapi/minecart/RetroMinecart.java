package com.periut.retroapi.minecart;

import net.minecraft.block.Block;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.vehicle.MinecartEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

/**
 * Base class for modded minecarts. Out of the box it is a vanilla rideable minecart ({@code type == 0}):
 * same physics, rendering ({@code MinecartEntityRenderer} via superclass fallback), interaction and save
 * format. Differences:
 * <ul>
 *   <li>rail blocks implementing {@link RailHook} are called each tick while it is on them;</li>
 *   <li>when broken it drops its {@link MinecartType}'s item instead of a plain minecart.</li>
 * </ul>
 * Subclasses need a public {@code (World)} constructor (save loading) and register with
 * {@link MinecartTypes#register}. Override {@code interact(PlayerEntity)} for Forge's
 * {@code onMinecartInteract}-style behaviour.
 */
public class RetroMinecart extends MinecartEntity {

	public RetroMinecart(World world) {
		super(world);
	}

	/** Same placement as vanilla's {@code MinecartItem}: pass the rail block centre. */
	public RetroMinecart(World world, double x, double y, double z) {
		super(world, x, y, z, 0);
	}

	/** This cart's registered type, or {@code null} if its class was never registered. */
	public MinecartType getMinecartType() {
		return MinecartTypes.of(this);
	}

	/** Forge's {@code getCartItem}: a stack of the item that places this cart, or {@code null}. */
	public ItemStack getCartItem() {
		MinecartType type = getMinecartType();
		return type == null ? null : type.createItemStack();
	}

	/** Swaps vanilla's hard-coded {@code Item.MINECART} drop for this type's item. Other drops are untouched. */
	@Override
	public ItemEntity dropItem(int id, int amount, float yOffset) {
		if (id == Item.MINECART.id) {
			ItemStack stack = getCartItem();
			if (stack != null) {
				stack.count = amount;
				return this.dropItem(stack, yOffset);
			}
		}
		return super.dropItem(id, amount, yOffset);
	}

	/**
	 * Called by the movement mixin with the rail position under this cart. Returns true if a hook ran.
	 * Vanilla carts are rejected before anything is read.
	 */
	public static boolean dispatchRailHook(MinecartEntity cart, int x, int y, int z) {
		if (!(cart instanceof RetroMinecart retro)) {
			return false;
		}
		int id = cart.world.getBlockId(x, y, z);
		if (id > 0 && id < Block.BLOCKS.length && Block.BLOCKS[id] instanceof RailHook hook) {
			hook.onCartOnRail(retro, x, y, z);
			return true;
		}
		return false;
	}
}
