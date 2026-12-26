package com.periut.retroapi.registry;

import com.periut.retroapi.registry.event.UnknownIdCallback;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.item.Item;
import net.ornithemc.osl.core.api.util.NamespacedIdentifier;
import net.ornithemc.osl.core.api.util.NamespacedIdentifiers;

/** Numbers beside mods that chose their own. Run by {@code contentKeyedRemapTest}. */
public final class TakenIdsTest {
	private static void check(String name, boolean ok) {
		if (!ok) throw new AssertionError(name);
	}

	public static void run() {
		NamespacedIdentifier name = NamespacedIdentifiers.from("test", "ours"), late = NamespacedIdentifiers.from("test", "late");
		Block ours = new Block(230, Material.STONE);
		new Block(220, Material.STONE); // a mod with a number of its own, added after the world was made
		RetroRegistry.registerBlock(new BlockRegistration(name, ours, null));
		IdMap map = new IdMap();
		map.putBlockId(name, 220);
		map.putItemId(name, 220);
		IdAssigner.yieldTakenIds(map);
		check("a number other content holds is given up", map.getBlockId(name) == null && map.getItemId(name) == null);
		map.putBlockId(name, 230);
		map.putItemId(name, 231);
		IdAssigner.yieldTakenIds(map);
		check("its own and free ones stay", map.getBlockId(name) == 230 && map.getItemId(name) == 231);

		StandInItem.hold(400);
		check("an unknown number is held", Item.ITEMS[400] instanceof StandInItem);
		Item apple = Item.ITEMS[260];
		StandInItem.hold(260);
		StandInItem.clear();
		check("only stand-ins go", Item.ITEMS[400] == null && Item.ITEMS[260] == apple && apple != null);

		UnknownIdCallback.EVENT.register(id -> {
			if (id.equals(late)) RetroRegistry.registerBlock(new BlockRegistration(late, Block.STONE, null));
		});
		check("registered when asked for", RetroRegistry.getBlockById(late).getBlock() == Block.STONE);
		check("a typed name with metadata is no error", RetroRegistry.getItemByStringId("minecraft:wool:14") == null);
		check("nobody knows it", RetroRegistry.getBlockById(NamespacedIdentifiers.from("test", "none")) == null);
	}
}
