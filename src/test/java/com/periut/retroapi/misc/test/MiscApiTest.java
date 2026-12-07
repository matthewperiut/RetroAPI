package com.periut.retroapi.misc.test;

import com.periut.retroapi.commands.test.Tests;
import com.periut.retroapi.oredict.OreDictionary;
import com.periut.retroapi.peripheral.Peripheral;
import com.periut.retroapi.peripheral.PeripheralLookup;
import com.periut.retroapi.redstone.RedstoneConnect;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

/**
 * Offline checks for the ore dictionary, redstone-connect registry and peripheral lookup. Only
 * {@code new ItemStack(int, int, int)} and an unconstructed {@link World} are touched: no static game init.
 */
public final class MiscApiTest {
	private MiscApiTest() {}

	public static void run() {
		Tests.group("oredict");
		List<String> heard = new ArrayList<>();
		OreDictionary.register("ingotCopper", 300);
		OreDictionary.addListener((name, stack) -> heard.add(name + "=" + stack.itemId + ":" + stack.getDamage()));
		OreDictionary.register("oreCopper", 140, 1);
		OreDictionary.register("ingotCopper", new ItemStack(301, 64, 0));
		Tests.eq("listener replays then hears", List.of("ingotCopper=300:0", "oreCopper=140:1", "ingotCopper=301:0"), heard);
		Tests.eq("getOres count", 2, OreDictionary.getOres("ingotCopper").size());
		Tests.eq("getOres stack count normalised", 1, OreDictionary.getOres("ingotCopper").get(1).count);
		Tests.eq("getOres unknown is empty", 0, OreDictionary.getOres("ingotNope").size());
		Tests.eq("names by stack", List.of("oreCopper"), OreDictionary.getOreNames(new ItemStack(140, 5, 1)));
		Tests.eq("meta must match", List.of(), OreDictionary.getOreNames(new ItemStack(140, 1, 0)));
		OreDictionary.getOres("ingotCopper").get(0).itemId = 999;
		Tests.eq("getOres returns copies", 300, OreDictionary.getOres("ingotCopper").get(0).itemId);

		Tests.group("redstone");
		RedstoneConnect.register(200, (view, x, y, z, side) -> true);
		Tests.check("registered block connects", RedstoneConnect.get(200) != null
			&& RedstoneConnect.get(200).canConnectRedstone(null, 0, 0, 0, 1));
		Tests.check("unregistered block falls to vanilla", RedstoneConnect.get(201) == null);
		Tests.throwsError("double register", IllegalStateException.class, () -> RedstoneConnect.register(200, (v, x, y, z, s) -> false));

		Tests.group("peripheral");
		World world = unconstructedWorld(); // getBlockId at y = -1 is 0 without touching chunks
		Tests.check("unregistered lookup is null", PeripheralLookup.find(world, 0, -1, 0, null) == null);
		Peripheral p = new Peripheral() {
			public String getType() { return "test"; }
			public String[] getMethodNames() { return new String[]{"ping"}; }
			public Object[] callMethod(String method, Object[] args) { return new Object[]{"pong"}; }
		};
		PeripheralLookup.register(0, (w, x, y, z, side) -> p);
		Tests.check("registered lookup finds it", PeripheralLookup.find(world, 0, -1, 0, null) == p);
	}

	private static World unconstructedWorld() {
		try {
			Field f = Class.forName("sun.misc.Unsafe").getDeclaredField("theUnsafe");
			f.setAccessible(true);
			sun.misc.Unsafe unsafe = (sun.misc.Unsafe) f.get(null);
			return (World) unsafe.allocateInstance(World.class);
		} catch (ReflectiveOperationException e) {
			throw new RuntimeException(e);
		}
	}
}
