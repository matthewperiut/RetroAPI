package com.periut.retroapi.client.input;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.IntPredicate;

/**
 * Keys a mod is using right now, so mods polling the keyboard for their own keys can leave them alone:
 * Clad Blocks' shape picker takes Shift+Z and Shift+X while it is up, and Rei's Minimap then ignores them.
 */
public final class RetroKeyClaims {
	private static final List<IntPredicate> CLAIMS = new CopyOnWriteArrayList<>();

	private RetroKeyClaims() {
	}

	/** Registers a test for whether this mod is using a key code at the moment. */
	public static void register(IntPredicate claimed) {
		CLAIMS.add(claimed);
	}

	/** Whether any mod is using this key code at the moment; a mod polling it should read it as up. */
	public static boolean isClaimed(int key) {
		for (IntPredicate claim : CLAIMS) {
			if (claim.test(key)) {
				return true;
			}
		}
		return false;
	}
}
