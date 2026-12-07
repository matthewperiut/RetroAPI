package com.periut.retroapi.registry.test;

import com.periut.retroapi.commands.test.Tests;
import com.periut.retroapi.registry.IdRemap;
import net.minecraft.item.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Offline checks for {@link IdRemap#fix}: one ItemStack object held in several places (a content field,
 * every recipe cell using it) must move exactly once per pass, even when the table chains (A-&gt;B, B-&gt;C)
 * or swaps (A&lt;-&gt;B). Only {@code new ItemStack(int, int, int)} is touched: no static game init.
 */
public final class IdRemapTest {
	private IdRemapTest() {}

	public static void run() {
		Tests.group("idremap: chained table");
		IdRemap chain = new IdRemap();
		chain.record(300, 301);
		chain.record(301, 302);
		chain.record(400, 400); // a no-op record is not a change
		Tests.eq("size ignores no-op", 2, chain.size());
		Tests.eq("map follows one step only", 301, chain.map(300));
		Tests.eq("map of unmoved id", 7, chain.map(7));

		ItemStack shared = new ItemStack(300, 1, 0);
		ItemStack other = new ItemStack(301, 1, 0);
		ItemStack[] grid = {shared, null, shared, other, shared};
		Tests.eq("array: each object counted once", 2, chain.fix(grid));
		Tests.eq("shared stack moved once, not along the chain", 301, shared.itemId);
		Tests.eq("distinct stack at the middle id moved", 302, other.itemId);
		Tests.check("refixing the same stack is a no-op", !chain.fix(shared));
		Tests.eq("still one step", 301, shared.itemId);

		List<Object> list = new ArrayList<>(Arrays.asList(shared, "not a stack", null, other));
		Tests.eq("list of already-fixed stacks", 0, chain.fix(list));
		Tests.check("null is safe", !chain.fix((ItemStack) null));
		Tests.eq("null array is safe", 0, chain.fix((ItemStack[]) null));

		Tests.group("idremap: swap");
		IdRemap swap = new IdRemap();
		swap.record(500, 501);
		swap.record(501, 500);
		ItemStack a = new ItemStack(500, 3, 2);
		ItemStack b = new ItemStack(501, 1, 0);
		swap.fix(new ItemStack[]{a, b, a, b});
		Tests.eq("a swapped once", 501, a.itemId);
		Tests.eq("b swapped once", 500, b.itemId);
		Tests.eq("count/meta untouched", 3 * 100 + 2, a.count * 100 + a.getDamage());

		Tests.group("idremap: successive passes");
		// A later pass (joining a server after opening a world) is a new IdRemap and may move it again.
		IdRemap second = new IdRemap();
		second.record(301, 310);
		Tests.check("second pass moves a stack the first pass fixed", second.fix(shared));
		Tests.eq("second pass result", 310, shared.itemId);
		Tests.check("empty remap", new IdRemap().isEmpty());
	}
}
