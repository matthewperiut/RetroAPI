package com.periut.retroapi.minecart;

import net.minecraft.entity.vehicle.MinecartEntity;
import net.minecraft.item.ItemStack;
import net.ornithemc.osl.core.api.util.NamespacedIdentifier;
import net.ornithemc.osl.core.api.util.NamespacedIdentifiers;

/**
 * Offline check of the minecart registry. Plain {@code main}, no running game and no mixins, so it uses
 * {@link MinecartTypes#registerTypeOnly} (skips the vanilla entity registry accessor) and a null world.
 * Exits non-zero on the first failure.
 */
public final class MinecartTest {

	private static int checks;

	private static void check(String name, boolean ok) {
		checks++;
		if (!ok) {
			System.err.println("FAIL: " + name);
			System.exit(1);
		}
	}

	static final class TestCart extends RetroMinecart {
		TestCart(net.minecraft.world.World world) { super(world); }
	}

	public static void main(String[] args) throws Exception {
		// Initialise Block before Item, as the game does; Item-first deadlocks on Achievements' static stacks.
		Class.forName("net.minecraft.block.Block");
		NamespacedIdentifier id = NamespacedIdentifiers.from("test", "cart");
		MinecartType type = MinecartTypes.registerTypeOnly(id, TestCart.class, (w, x, y, z) -> new TestCart(w));

		// registration
		check("get by id", MinecartTypes.get(id) == type);
		check("get by class", MinecartTypes.get(TestCart.class) == type);
		check("no item yet", !type.hasItem() && type.createItemStack() == null);
		boolean dup = false;
		try {
			MinecartTypes.registerTypeOnly(id, TestCart.class, (w, x, y, z) -> new TestCart(w));
		} catch (IllegalStateException e) {
			dup = true;
		}
		check("duplicate id rejected", dup);

		// cart -> type, factory builds the registered class
		RetroMinecart cart = type.create(null, 0, 0, 0);
		check("factory builds TestCart", cart instanceof TestCart);
		check("cart knows its type", cart.getMinecartType() == type && MinecartTypes.of(cart) == type);

		// item round-trip: type -> item stack -> type, and cart -> item -> type
		RetroMinecartItem item = new RetroMinecartItem(3500, type);
		check("item binds itself", type.getItem() == item && item.getCartType() == type);
		ItemStack stack = type.createItemStack();
		check("stack is the item", stack != null && stack.itemId == item.id && stack.count == 1 && stack.getDamage() == 0);
		check("stack -> type", MinecartTypes.forItem(stack) == type);
		check("cart -> item -> type", MinecartTypes.forItem(cart.getCartItem()) == type);
		check("other meta -> none", MinecartTypes.forItem(new ItemStack(item, 1, 3)) == null);

		// vanilla carts: no type, no item, rail hook never touches them (null world would NPE if it read it)
		MinecartEntity vanilla = new MinecartEntity(null);
		check("vanilla cart has no type", MinecartTypes.of(vanilla) == null && MinecartTypes.getItemForCart(vanilla) == null);
		check("rail hook skips vanilla cart", !RetroMinecart.dispatchRailHook(vanilla, 0, 64, 0));

		System.out.println("MinecartTest: " + checks + " checks passed");
	}
}
