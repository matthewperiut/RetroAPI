package com.periut.retroapi.fluid.test;

import com.periut.retroapi.register.block.RetroTexture;
import com.periut.retroapi.register.block.RetroTextures;
import net.ornithemc.osl.core.api.util.NamespacedIdentifiers;

import java.util.HashSet;
import java.util.Set;

/**
 * Offline check of flowing-liquid sprite allocation: vanilla's liquid renderer samples the 2x2 atlas
 * block N, N+1, N+16, N+17 for a flowing surface, so those four slots must belong to the liquid and no
 * plain sprite may land in them. Plain {@code main}; exits non-zero on the first failure.
 */
public final class FluidTextureSlotTest {

	private static int checks;

	private static void check(String name, boolean ok) {
		checks++;
		if (!ok) {
			System.err.println("FAIL: " + name);
			System.exit(1);
		}
	}

	public static void main(String[] args) {
		Set<Integer> plain = new HashSet<>();
		Set<Integer> owned = new HashSet<>();
		// Interleave plain sprites with flowing ones, from every starting column, so a flowing sprite is
		// requested at column 15 and next to an earlier block's reserved row.
		for (int round = 0; round < 40; round++) {
			for (int i = 0; i < round % 17; i++) {
				RetroTexture t = RetroTextures.addBlockTexture(NamespacedIdentifiers.from("t", "p" + round + "_" + i));
				check("plain slot unique " + t.id, plain.add(t.id) && !owned.contains(t.id));
			}
			RetroTexture flow = RetroTextures.addFlowingLiquidTexture(NamespacedIdentifiers.from("t", "f" + round));
			int n = flow.id;
			check("flowing sprite is flagged", RetroTextures.isFlowingLiquidTexture(flow));
			check("flowing sprite not in last column (" + n + ")", n % 16 != 15);
			for (int s : new int[]{n, n + 1, n + 16, n + 17}) {
				check("2x2 slot " + s + " free of plain sprites", !plain.contains(s));
				check("2x2 slot " + s + " not shared", owned.add(s));
			}
		}
		// Plain sprites allocated after all that still avoid every reserved slot.
		for (int i = 0; i < 200; i++) {
			RetroTexture t = RetroTextures.addBlockTexture(NamespacedIdentifiers.from("t", "late" + i));
			check("late plain slot " + t.id + " avoids liquid blocks", !owned.contains(t.id) && plain.add(t.id));
		}
		check("plain sprite is not flagged",
			!RetroTextures.isFlowingLiquidTexture(RetroTextures.addBlockTexture(NamespacedIdentifiers.from("t", "x"))));
		System.out.println("FluidTextureSlotTest: " + checks + " checks passed");
	}
}
