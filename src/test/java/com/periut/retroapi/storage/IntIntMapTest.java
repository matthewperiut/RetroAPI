package com.periut.retroapi.storage;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/** Offline check: IntIntMap against HashMap over random puts, removes and reads. Run by `check`. */
public final class IntIntMapTest {
	public static void main(String[] args) {
		Random random = new Random(42);
		for (int round = 0; round < 20; round++) {
			IntIntMap map = new IntIntMap();
			Map<Integer, Integer> truth = new HashMap<>();
			int range = round < 10 ? 64 : 32768;   // small range forces collisions, runs and gap closing
			for (int op = 0; op < 50_000; op++) {
				int key = random.nextInt(range);
				switch (random.nextInt(4)) {
					case 0, 1 -> {
						int value = random.nextInt();
						check(map.set(key, value) == (truth.put(key, value) == null), "set");
					}
					case 2 -> check(map.delete(key) == (truth.remove(key) != null), "delete");
					default -> {
						check(map.has(key) == truth.containsKey(key), "has");
						check(map.get(key, -7) == truth.getOrDefault(key, -7), "get");
					}
				}
				check(map.size() == truth.size(), "size");
			}
			check(new HashMap<>(map).equals(truth), "entrySet");
			check(map.countValues(v -> (v & 1) == 0) == (int) truth.values().stream().filter(v -> (v & 1) == 0).count(), "countValues");
			check(map.remove((Object) (-1)) == null && map.getOrDefault(-1, 5) == 5, "boxed view");
		}
		System.out.println("IntIntMapTest: PASS");
	}

	private static void check(boolean ok, String what) {
		if (!ok) {
			throw new AssertionError(what);
		}
	}
}
