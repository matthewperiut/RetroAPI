package com.periut.retroapi.energy;

import java.util.HashMap;
import java.util.Map;

/**
 * Per-mod conversion between a mod's native energy unit and E, the unit of {@link EnergyStorage}.
 *
 * <p>E is defined as IC2 EU. Each other mod multiplies its energy into E when it crosses the API:
 * {@code E = native * multiplier}. Values come from PowerConverters' {@code PowerConverters.cfg}:
 * <ul>
 *   <li>{@code "ic2"}: 1.0 (EU is E)</li>
 *   <li>{@code "bc"}: 2.5 (BuildCraft MJ; "one BC MJ is worth 2.5 IC2 EUs")</li>
 *   <li>{@code "ee"}: 1.0 (EE2; placeholder, no established ratio, revisit)</li>
 * </ul>
 * All three are pre-registered. Other mods call {@link #register} once from {@code initRetro()}.
 *
 * <p><b>Rounding:</b> both directions round <em>down</em> (floor), so a conversion never creates
 * energy: {@code toE("bc", 5) == 12} (12.5 floored), {@code fromE("bc", 12) == 4} (4.8 floored). A mod
 * that converts in small packets loses the fractions; keep a remainder if that matters.
 *
 * <p>Unknown mod ids throw {@link IllegalArgumentException}, never a silent 1.0.
 */
public final class EnergyUnits {
	/** IC2 EU: the definition of E. */
	public static final String IC2 = "ic2";
	/** BuildCraft MJ. */
	public static final String BUILDCRAFT = "bc";
	/** EE2 energy. Placeholder ratio: none is established. */
	public static final String EE = "ee";

	private static final Map<String, Double> MULTIPLIERS = new HashMap<>();

	static {
		register(IC2, 1.0);
		register(BUILDCRAFT, 2.5);
		register(EE, 1.0);
	}

	private EnergyUnits() {
	}

	/**
	 * Declares how many E one native unit of {@code modId} is worth. Registering the same value again is
	 * allowed; a different value for an id that already has one throws {@link IllegalStateException}.
	 *
	 * @throws IllegalArgumentException if the multiplier is not a finite number above 0
	 */
	public static synchronized void register(String modId, double multiplier) {
		if (modId == null || modId.isEmpty()) {
			throw new IllegalArgumentException("Energy unit mod id must not be empty");
		}
		if (!(multiplier > 0) || Double.isInfinite(multiplier)) {
			throw new IllegalArgumentException("Energy multiplier for '" + modId + "' must be finite and > 0: " + multiplier);
		}
		Double old = MULTIPLIERS.putIfAbsent(modId, multiplier);
		if (old != null && old != multiplier) {
			throw new IllegalStateException("Energy multiplier for '" + modId + "' is already " + old
				+ ", cannot change it to " + multiplier);
		}
	}

	/** The registered multiplier (E per native unit). Throws for an unknown mod id. */
	public static synchronized double multiplier(String modId) {
		Double multiplier = MULTIPLIERS.get(modId);
		if (multiplier == null) {
			throw new IllegalArgumentException("No energy multiplier registered for mod id '" + modId
				+ "'; call EnergyUnits.register(modId, multiplier) from initRetro()");
		}
		return multiplier;
	}

	/** Native amount to E, rounded down. Throws for an unknown mod id. */
	public static long toE(String modId, long nativeAmount) {
		return (long) Math.floor(nativeAmount * multiplier(modId));
	}

	/** E to native amount, rounded down. Throws for an unknown mod id. */
	public static long fromE(String modId, long e) {
		return (long) Math.floor(e / multiplier(modId));
	}
}
