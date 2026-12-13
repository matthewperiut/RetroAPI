package com.periut.retroapi.itemgroup;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Offline check of {@link ItemGroupPlacement}: runs land after their anchor, mods on one anchor sort by
 * modId, a missing anchor goes last, and the result does not depend on the order mods registered in.
 * Plain {@code main}, no game. Items are strings; an item's key is its first letter.
 */
public final class ItemGroupPlacementTest {

	private static int checks;

	private static void check(String name, boolean ok) {
		checks++;
		if (!ok) {
			System.err.println("FAIL: " + name);
			System.exit(1);
		}
	}

	private static final List<String> BASE = Arrays.asList("A", "B", "C", "D");

	private static List<String> place(List<ItemGroupPlacement.Run<String>> runs) {
		return ItemGroupPlacement.place(BASE, s -> (long) s.charAt(0), runs);
	}

	private static ItemGroupPlacement.Run<String> run(String mod, Character anchor, String... items) {
		return new ItemGroupPlacement.Run<>(mod, anchor == null ? null : (long) anchor.charValue(),
			new ArrayList<>(Arrays.asList(items)));
	}

	public static void main(String[] args) {
		// one run goes straight after its anchor
		check("after anchor", place(List.of(run("ic2", 'B', "i1", "i2"))).equals(
			List.of("A", "B", "i1", "i2", "C", "D")));

		// two mods on one anchor: modId order, not registration order; each keeps its own order
		check("modId order on one anchor", place(List.of(
			run("redpower", 'B', "r1", "r2"), run("ic2", 'B', "i2", "i1"))).equals(
			List.of("A", "B", "i2", "i1", "r1", "r2", "C", "D")));

		// the same mod adding twice to one anchor keeps call order
		check("same mod keeps call order", place(List.of(
			run("ic2", 'B', "i2"), run("ic2", 'B', "i1"))).equals(
			List.of("A", "B", "i2", "i1", "C", "D")));

		// anchor at the last slot, and a run anchored to a different slot each
		check("anchor on last slot", place(List.of(run("ic2", 'D', "i1"))).equals(
			List.of("A", "B", "C", "D", "i1")));
		check("different anchors", place(List.of(run("ic2", 'A', "i1"), run("bc", 'C', "b1"))).equals(
			List.of("A", "i1", "B", "C", "b1", "D")));

		// a missing anchor and a null anchor both go to the end, in modId order
		check("missing anchor to end", place(List.of(
			run("ic2", 'Z', "i1"), run("bc", null, "b1"), run("bc", 'Q', "b2"))).equals(
			List.of("A", "B", "C", "D", "b1", "b2", "i1")));

		// first match wins when two base entries share an anchor's key
		List<String> dup = ItemGroupPlacement.place(Arrays.asList("B", "Bx", "C"), s -> (long) s.charAt(0),
			List.of(run("ic2", 'B', "i1")));
		check("first match", dup.equals(List.of("B", "i1", "Bx", "C")));

		// no runs: the base comes back unchanged, and the base list is not modified
		check("no runs", place(List.of()).equals(BASE) && BASE.size() == 4);

		// a run anchored on another run's entry goes after that entry (chains resolve in rounds)
		check("chained anchor", place(List.of(
			run("bc", 'i', "b1"), run("ic2", 'B', "i1"))).equals(
			List.of("A", "B", "i1", "b1", "C", "D")));

		// anchors that point at each other never resolve: both go to the end, in modId order
		check("cycle goes to end", place(List.of(
			run("ic2", 'y', "x1"), run("bc", 'x', "y1"))).equals(
			List.of("A", "B", "C", "D", "y1", "x1")));

		// load order: every registration order of the same three runs gives the same tab
		List<ItemGroupPlacement.Run<String>> three = List.of(
			run("ic2", 'B', "i1"), run("bc", 'B', "b1", "b2"), run("redpower", 'C', "r1"));
		List<String> expected = place(three);
		check("expected shape", expected.equals(List.of("A", "B", "b1", "b2", "i1", "C", "r1", "D")));
		for (int a = 0; a < 3; a++) {
			for (int b = 0; b < 3; b++) {
				for (int c = 0; c < 3; c++) {
					if (a == b || b == c || a == c) {
						continue;
					}
					List<ItemGroupPlacement.Run<String>> order = List.of(three.get(a), three.get(b), three.get(c));
					check("order independent " + a + b + c, place(order).equals(expected));
				}
			}
		}

		System.out.println("ItemGroupPlacementTest: " + checks + " checks passed");
	}
}
