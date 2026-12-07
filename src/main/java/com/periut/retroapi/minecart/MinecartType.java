package com.periut.retroapi.minecart;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.ornithemc.osl.core.api.util.NamespacedIdentifier;

/**
 * One registered minecart kind: its id, entity class, world+pos factory and (once bound) the item that
 * places it and that it drops. Created by {@link MinecartTypes#register}.
 */
public final class MinecartType {

	/** Builds a cart at a position. Matches {@link com.periut.retroapi.entity.client.EntityFactory}'s shape. */
	@FunctionalInterface
	public interface CartFactory {
		RetroMinecart create(World world, double x, double y, double z);
	}

	private final NamespacedIdentifier id;
	private final Class<? extends RetroMinecart> cartClass;
	private final CartFactory factory;
	private Item item;
	private int itemMeta;

	MinecartType(NamespacedIdentifier id, Class<? extends RetroMinecart> cartClass, CartFactory factory) {
		this.id = id;
		this.cartClass = cartClass;
		this.factory = factory;
	}

	public NamespacedIdentifier getId() { return id; }
	public Class<? extends RetroMinecart> getCartClass() { return cartClass; }
	public CartFactory getFactory() { return factory; }
	/** The bound item, or {@code null}. Held by reference so RetroAPI's id remapping is irrelevant. */
	public Item getItem() { return item; }
	public int getItemMeta() { return itemMeta; }
	public boolean hasItem() { return item != null; }

	void bindItem(Item item, int itemMeta) {
		this.item = item;
		this.itemMeta = itemMeta;
	}

	/** A fresh one-count stack of this cart's item, or {@code null} if none is bound. */
	public ItemStack createItemStack() {
		return hasItem() ? new ItemStack(item, 1, itemMeta) : null;
	}

	/** Builds the cart entity (not yet spawned). */
	public RetroMinecart create(World world, double x, double y, double z) {
		return factory.create(world, x, y, z);
	}

	@Override
	public String toString() {
		return "MinecartType[" + id + "]";
	}
}
