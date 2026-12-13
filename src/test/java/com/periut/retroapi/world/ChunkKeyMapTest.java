package com.periut.retroapi.world;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Random;

/** Offline check: ChunkKeyMap against HashMap over random puts, removes, reads and iterator removes. Run by `check`. */
public final class ChunkKeyMapTest {
	public static void main(String[] args) {
		Random random = new Random(7);
		for (int round = 0; round < 20; round++) {
			ChunkKeyMap<String> map = new ChunkKeyMap<>();
			Map<Integer, String> truth = new HashMap<>();
			int span = round < 10 ? 4 : 64;   // small span: dense keys, long runs, many gap closes
			for (int op = 0; op < 50_000; op++) {
				int x = random.nextInt(2 * span) - span, z = random.nextInt(2 * span) - span;
				int key = (x < 0 ? Integer.MIN_VALUE : 0) | (x & 32767) << 16 | (z < 0 ? 32768 : 0) | z & 32767;
				switch (random.nextInt(5)) {
					case 0, 1 -> {
						String v = "c" + op;
						check(java.util.Objects.equals(map.put((Integer) key, v), truth.put(key, v)), "put");
					}
					case 2 -> check(java.util.Objects.equals(map.remove((Object) key), truth.remove(key)), "remove");
					case 3 -> {
						check(map.containsKey(key) == truth.containsKey(key), "containsKey");
						check(java.util.Objects.equals(map.get((Object) key), truth.get(key)), "get");
						check(java.util.Objects.equals(map.get((Object) key), truth.get(key)), "get (cached)");
					}
					default -> {
						if (random.nextInt(500) == 0) {
							// remove about a third through the iterator, as vanilla's unload pass might
							for (Iterator<Map.Entry<Integer, String>> it = map.entrySet().iterator(); it.hasNext(); ) {
								Map.Entry<Integer, String> e = it.next();
								if (random.nextInt(3) == 0) {
									it.remove();
									truth.remove(e.getKey());
								}
							}
						}
					}
				}
				check(map.size() == truth.size(), "size");
			}
			check(new HashMap<>(map).equals(truth), "entrySet");
			check(map.values().size() == truth.size(), "values");
		}
		System.out.println("ChunkKeyMapTest: PASS");
	}

	private static void check(boolean ok, String what) {
		if (!ok) {
			throw new AssertionError(what);
		}
	}
}
