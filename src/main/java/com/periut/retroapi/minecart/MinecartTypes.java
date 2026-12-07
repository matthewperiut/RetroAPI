package com.periut.retroapi.minecart;

import com.periut.retroapi.entity.EntityRegistration;
import com.periut.retroapi.entity.RetroEntities;
import com.periut.retroapi.entity.client.EntityFactory;
import net.minecraft.entity.Entity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.ornithemc.osl.core.api.util.NamespacedIdentifier;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Minecart registry. Replaces Forge's {@code MinecraftForge.registerMinecart(Class, ItemStack)},
 * {@code getItemForCart} and {@code getCartClassForItem}.
 *
 * <pre>{@code
 * // in initRetro()
 * MinecartType basic = MinecartTypes.register(id("cart_basic"), EntityCartBasic.class, EntityCartBasic::new);
 * Item item = RetroItemAccess.of(new RetroMinecartItem(RetroItemAccess.AUTO_ID, basic))
 *     .texture(id("cart_basic")).register(id("cart_basic"));
 * // RetroMinecartItem binds itself; any other item: MinecartTypes.bindItem(basic, someItem, meta)
 * }</pre>
 *
 * <p>The cart class must also have a public {@code (World)} constructor: vanilla's entity loader uses it
 * when reading the cart back from a save.
 */
public final class MinecartTypes {
	private MinecartTypes() {}

	private static final Map<NamespacedIdentifier, MinecartType> BY_ID = new LinkedHashMap<>();
	private static final Map<Class<?>, MinecartType> BY_CLASS = new HashMap<>();
	private static final Map<ItemKey, MinecartType> BY_ITEM = new HashMap<>();

	private record ItemKey(Item item, int meta) {}

	/**
	 * Registers a cart type and its entity through {@link RetroEntities}, with vanilla minecart tracking
	 * (160 blocks, every 5 ticks, send velocity).
	 */
	public static MinecartType register(NamespacedIdentifier id, Class<? extends RetroMinecart> cartClass,
			MinecartType.CartFactory factory) {
		MinecartType type = registerTypeOnly(id, cartClass, factory);
		RetroEntities.register(id, cartClass)
			.factory((EntityFactory) factory::create)
			.tracking(160, 5, EntityRegistration.SEND_VELOCITY_TRUE);
		return type;
	}

	/** Registry bookkeeping without touching the vanilla entity registry (used directly by the offline test). */
	static MinecartType registerTypeOnly(NamespacedIdentifier id, Class<? extends RetroMinecart> cartClass,
			MinecartType.CartFactory factory) {
		if (BY_ID.containsKey(id)) {
			throw new IllegalStateException("Duplicate minecart type " + id);
		}
		if (BY_CLASS.containsKey(cartClass)) {
			throw new IllegalStateException("Cart class " + cartClass.getName() + " already registered as " + BY_CLASS.get(cartClass));
		}
		MinecartType type = new MinecartType(id, cartClass, factory);
		BY_ID.put(id, type);
		BY_CLASS.put(cartClass, type);
		return type;
	}

	/** Binds the item (+ meta) that places this type and that the cart drops. Forge's registerMinecart. */
	public static void bindItem(MinecartType type, Item item, int meta) {
		if (type.hasItem()) {
			BY_ITEM.remove(new ItemKey(type.getItem(), type.getItemMeta()));
		}
		type.bindItem(item, meta);
		BY_ITEM.put(new ItemKey(item, meta), type);
	}

	public static MinecartType get(NamespacedIdentifier id) {
		return BY_ID.get(id);
	}

	/** The exact type for this cart class, or {@code null}. */
	public static MinecartType get(Class<?> cartClass) {
		return BY_CLASS.get(cartClass);
	}

	/** The type of a cart entity, or {@code null} for vanilla and unregistered carts. */
	public static MinecartType of(Entity cart) {
		return cart == null ? null : BY_CLASS.get(cart.getClass());
	}

	/** Forge's {@code getCartClassForItem}: the type an item stack places, or {@code null}. */
	public static MinecartType forItem(ItemStack stack) {
		return stack == null ? null : forItem(stack.getItem(), stack.getDamage());
	}

	public static MinecartType forItem(Item item, int meta) {
		return item == null ? null : BY_ITEM.get(new ItemKey(item, meta));
	}

	/** Forge's {@code getItemForCart}: a fresh stack of the cart's item, or {@code null}. */
	public static ItemStack getItemForCart(Entity cart) {
		MinecartType type = of(cart);
		return type == null ? null : type.createItemStack();
	}

	public static Collection<MinecartType> all() {
		return Collections.unmodifiableCollection(BY_ID.values());
	}
}
