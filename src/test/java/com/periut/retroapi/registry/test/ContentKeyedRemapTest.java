package com.periut.retroapi.registry.test;

import com.periut.retroapi.energy.EnergyLookup;
import com.periut.retroapi.fluid.RetroFluid;
import com.periut.retroapi.oredict.OreDictionary;
import com.periut.retroapi.redstone.RedstoneConnect;
import com.periut.retroapi.redstone.RedstoneConnectable;
import com.periut.retroapi.network.RetroWire;
import com.periut.retroapi.registry.IdRemap;
import com.periut.retroapi.registry.TakenIdsTest;
import com.periut.retroapi.registry.event.IdRemapCallback;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.item.ItemStack;
import net.ornithemc.osl.core.api.util.NamespacedIdentifiers;

/**
 * Offline check that id-keyed registries follow a block when a world's id map moves it (PARITY_QUEUE Q212).
 * The move is what {@code IdAssigner.remapBlock} does to the lookup tables ({@code Block.BLOCKS} slot and
 * {@code block.id}), followed by the parts of {@link IdRemap#apply} that need no running game: the ore
 * dictionary sweep and {@link IdRemapCallback}.
 */
public final class ContentKeyedRemapTest {
	private static int checks;

	private static void check(String name, boolean ok) {
		checks++;
		if (!ok) {
			throw new AssertionError(name);
		}
	}

	private static void vanillaReasons() {
		check("one line", RetroWire.vanillaReason("Missing:\nmod_A 1\nmod_B 2").equals("Missing: mod_A 1, mod_B 2"));
		String many = RetroWire.vanillaReason("Missing:" + "\nmod_SomethingLong 1.7.3".repeat(9));
		check("the rest is counted", many.length() <= 100 && many.endsWith(" and 6 more"));
		check("cut", RetroWire.vanillaReason("x".repeat(300)).length() == 100);
	}

	public static void main(String[] args) {
		final int oldId = 200, newId = 201, rawOld = 210, rawNew = 211;
		Block block = new Block(oldId, Material.STONE);

		EnergyLookup.Provider provider = (world, x, y, z, side) -> null;
		EnergyLookup.register(oldId, provider);
		RedstoneConnectable connectable = (view, x, y, z, side) -> true;
		RedstoneConnect.register(oldId, connectable);
		RedstoneConnectable raw = (view, x, y, z, side) -> false;
		RedstoneConnect.register(rawOld, raw); // nothing at this id yet: kept as a bare number
		RetroFluid fluid = RetroFluid.register(NamespacedIdentifiers.from("test", "goo"), oldId, oldId);
		OreDictionary.register("blockGoo", oldId);

		// Simulated world remap: oldId -> newId.
		Block.BLOCKS[oldId] = null;
		Block.BLOCKS[newId] = block;
		block.id = newId;
		IdRemap remap = new IdRemap();
		remap.record(oldId, newId);
		remap.record(rawOld, rawNew);
		OreDictionary.remap(remap);
		IdRemapCallback.EVENT.invoker().onIdsRemapped(remap);

		check("energy provider found at new id", EnergyLookup.hasProvider(newId));
		check("energy provider gone from old id", !EnergyLookup.hasProvider(oldId));
		check("redstone check at new id", RedstoneConnect.get(newId) == connectable);
		check("redstone check gone from old id", RedstoneConnect.get(oldId) == null);
		check("raw-id entry moved", RedstoneConnect.get(rawNew) == raw && RedstoneConnect.get(rawOld) == null);
		check("fluid by new block id", RetroFluid.byBlockId(newId) == fluid);
		check("fluid gone from old block id", RetroFluid.byBlockId(oldId) == null);
		check("fluid reports current still id", fluid.getStillBlockId() == newId && fluid.getFlowingBlockId() == newId);
		ItemStack ore = OreDictionary.getOres("blockGoo").get(0);
		check("ore entry repointed", ore.itemId == newId);
		check("ore names by new id", OreDictionary.getOreNames(new ItemStack(newId, 1, 0)).contains("blockGoo"));
		check("ore names not by old id", OreDictionary.getOreNames(new ItemStack(oldId, 1, 0)).isEmpty());

		TakenIdsTest.run();
		vanillaReasons();
		System.out.println("ContentKeyedRemapTest: PASS (" + checks + " checks)");
	}
}
