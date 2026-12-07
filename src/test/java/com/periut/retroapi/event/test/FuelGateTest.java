package com.periut.retroapi.event.test;

import com.periut.retroapi.commands.test.Tests;
import com.periut.retroapi.mixin.RetroAPIMixinPlugin;

import java.lang.reflect.Field;

/**
 * Offline check that the furnace fuel mixin (the FuelLookup / addFuel path) is applied both with and
 * without StationAPI. The in-furnace behaviour itself needs a running game and is not covered here.
 */
public final class FuelGateTest {
	private FuelGateTest() {}

	public static void run() throws Exception {
		Tests.group("fuel gate");
		String furnace = "com.periut.retroapi.mixin.recipe.FurnaceBlockEntityMixin";
		RetroAPIMixinPlugin plugin = new RetroAPIMixinPlugin();
		Field present = RetroAPIMixinPlugin.class.getDeclaredField("stationAPIPresent");
		present.setAccessible(true);
		for (boolean stapi : new boolean[] {false, true}) {
			present.setBoolean(plugin, stapi);
			Tests.check("FurnaceBlockEntityMixin applies (stationapi=" + stapi + ")",
				plugin.shouldApplyMixin("net.minecraft.block.entity.FurnaceBlockEntity", furnace));
		}
		present.setBoolean(plugin, true);
		Tests.check("sanity: a StationAPI-disabled mixin is still off under StationAPI",
			!plugin.shouldApplyMixin("x", "com.periut.retroapi.mixin.register.ItemStackMixin"));
	}
}
