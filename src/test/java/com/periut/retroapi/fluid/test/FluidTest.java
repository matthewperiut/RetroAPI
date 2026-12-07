package com.periut.retroapi.fluid.test;

import com.periut.retroapi.fluid.FluidVariant;
import com.periut.retroapi.fluid.SingleFluidStorage;
import net.ornithemc.osl.core.api.util.NamespacedIdentifiers;

/**
 * Offline check of the fluid storage contract. Plain {@code main}, no game classes touched (FluidVariant
 * and SingleFluidStorage never load Block/Item). Exits non-zero on the first failure.
 */
public final class FluidTest {

	private static int checks;

	private static void check(String name, boolean ok) {
		checks++;
		if (!ok) {
			System.err.println("FAIL: " + name);
			System.exit(1);
		}
	}

	public static void main(String[] args) {
		FluidVariant water = FluidVariant.of(NamespacedIdentifiers.from("minecraft", "water"));
		FluidVariant water2 = FluidVariant.of(NamespacedIdentifiers.from("minecraft", "water"));
		FluidVariant oil = FluidVariant.of(NamespacedIdentifiers.from("test", "oil"));
		FluidVariant water3 = FluidVariant.of(NamespacedIdentifiers.from("minecraft", "water"), 3);

		// variant equality
		check("equal ids are equal", water.equals(water2) && water.hashCode() == water2.hashCode());
		check("different ids differ", !water.equals(oil));
		check("meta participates", !water.equals(water3));
		check("of(null) is BLANK", FluidVariant.of(null) == FluidVariant.BLANK && FluidVariant.BLANK.isBlank());

		SingleFluidStorage tank = new SingleFluidStorage(1000);

		// simulate does not mutate
		check("simulated insert reports", tank.insert(water, 400, true) == 400);
		check("simulated insert left tank empty", tank.getAmount() == 0 && tank.getVariant().isBlank());

		// insert clamps to capacity
		check("insert 400", tank.insert(water, 400, false) == 400);
		check("insert clamps", tank.insert(water, 900, false) == 600);
		check("full", tank.getAmount() == 1000 && tank.getVariant().equals(water));
		check("insert into full", tank.insert(water, 1, false) == 0);

		// refuses another variant while holding one
		SingleFluidStorage half = new SingleFluidStorage(1000);
		half.insert(water, 500, false);
		check("refuses other variant", half.insert(oil, 100, false) == 0 && half.getAmount() == 500);
		check("refuses extracting other variant", half.extract(oil, 100, false) == 0);
		check("refuses blank", half.insert(FluidVariant.BLANK, 100, false) == 0);

		// extract: simulate, clamp, empty resets variant
		check("simulated extract reports", tank.extract(water, 300, true) == 300 && tank.getAmount() == 1000);
		check("extract 300", tank.extract(water, 300, false) == 300 && tank.getAmount() == 700);
		check("extract clamps", tank.extract(water, 5000, false) == 700 && tank.getAmount() == 0);
		check("empty resets variant", tank.getVariant().isBlank());
		check("empty accepts new variant", tank.insert(oil, 10, false) == 10 && tank.getVariant().equals(oil));
		check("non-positive amounts move nothing", tank.insert(oil, -5, false) == 0 && tank.extract(oil, 0, false) == 0);

		System.out.println("fluid: PASS (" + checks + " checks)");
	}
}
