package com.periut.retroapi.energy.test;

import com.periut.retroapi.energy.EnergyStorage;
import com.periut.retroapi.energy.EnergyUnits;
import com.periut.retroapi.energy.base.LimitingEnergyStorage;
import com.periut.retroapi.energy.base.SimpleEnergyStorage;

/**
 * Offline energy-API checks (no Minecraft classes): clamping, simulate, unit conversion.
 * Run with {@code ./gradlew energyTest} (also part of {@code check}).
 */
public final class EnergyTest {
	private static int checks = 0;

	public static void main(String[] args) {
		// insert clamps to maxInsert, then to remaining capacity
		SimpleEnergyStorage s = new SimpleEnergyStorage(100, 30, 20);
		eq(30, s.insert(50, false), "insert clamps to maxInsert");
		eq(30, s.getAmount(), "amount after insert");
		s.amount = 90;
		eq(10, s.insert(30, false), "insert clamps to capacity");
		eq(0, s.insert(30, false), "full storage accepts nothing");
		eq(100, s.getAmount(), "amount at capacity");

		// extract clamps to maxExtract, then to stored amount
		eq(20, s.extract(50, false), "extract clamps to maxExtract");
		s.amount = 5;
		eq(5, s.extract(20, false), "extract clamps to amount");
		eq(0, s.extract(20, false), "empty storage gives nothing");

		// simulate reports but never mutates
		s.amount = 50;
		eq(30, s.insert(100, true), "simulated insert reports");
		eq(20, s.extract(100, true), "simulated extract reports");
		eq(50, s.getAmount(), "simulate does not mutate");

		// onChanged fires only on real moves
		int[] changes = {0};
		SimpleEnergyStorage hooked = new SimpleEnergyStorage(10, 10, 10) {
			@Override
			protected void onChanged() {
				changes[0]++;
			}
		};
		hooked.insert(5, true);
		hooked.insert(0, false);
		eq(0, changes[0], "onChanged skipped for simulate/zero");
		hooked.insert(5, false);
		eq(1, changes[0], "onChanged on real insert");

		// limiting wrapper and EMPTY
		eq(7, new LimitingEnergyStorage(new SimpleEnergyStorage(100, 100, 100), 7, 0).insert(50, false), "limiting insert");
		eq(0, EnergyStorage.EMPTY.insert(50, false), "EMPTY accepts nothing");
		throwsIae(() -> s.insert(-1, false), "negative amount rejected");

		// units: E = native * multiplier, rounded down
		eq(12, EnergyUnits.toE("bc", 5), "bc 5 MJ -> 12 E (12.5 floored)");
		eq(7, EnergyUnits.toE("ic2", 7), "ic2 7 EU -> 7 E");
		eq(4, EnergyUnits.fromE("bc", 12), "12 E -> 4 MJ (4.8 floored)");
		eq(7, EnergyUnits.fromE("ic2", 7), "7 E -> 7 EU");
		throwsIae(() -> EnergyUnits.toE("nope", 1), "unknown mod id fails loud");

		System.out.println("EnergyTest: all " + checks + " checks passed");
		BridgeTest.main(args);
	}

	private static void eq(long expected, long actual, String what) {
		checks++;
		if (expected != actual) {
			throw new AssertionError(what + ": expected " + expected + ", got " + actual);
		}
	}

	private static void throwsIae(Runnable r, String what) {
		checks++;
		try {
			r.run();
		} catch (IllegalArgumentException expected) {
			return;
		}
		throw new AssertionError(what + ": expected IllegalArgumentException");
	}
}
