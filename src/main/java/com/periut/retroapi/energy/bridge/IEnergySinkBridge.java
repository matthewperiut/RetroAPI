package com.periut.retroapi.energy.bridge;

import com.periut.retroapi.util.RetroDirection;

/**
 * Shape of IC2 1.103 {@code ic2.api.IEnergySink} (+ {@code IEnergyAcceptor}), for a block entity that
 * takes energy. Implement on the block entity and register its block with {@link BridgeRegistry#register}.
 *
 * <p>Differences from IC2: the emitter argument is gone (the pusher may not be an IC2 tile) and the
 * side is a {@link RetroDirection}: the sink's own face that energy enters through. IC2's
 * {@code Direction} maps as XN=WEST, XP=EAST, YN=DOWN, YP=UP, ZN=NORTH, ZP=SOUTH.
 *
 * <p>IC2 has no dry run, so a simulated {@code insert} on the bridged storage is an upper bound: it
 * reports what {@link #demandsEnergy} and {@link #getMaxSafeInput} allow, not what
 * {@link #injectEnergy} would really keep.
 */
public interface IEnergySinkBridge extends BridgedEnergy {
	/** Whether energy may enter through {@code side}. IC2: {@code acceptsEnergyFrom(emitter, dir)}. */
	boolean acceptsEnergyFrom(RetroDirection side);

	/** Whether the sink wants energy right now. */
	boolean demandsEnergy();

	/**
	 * Delivers {@code amount} native units through {@code side} ({@code null} when the caller asked
	 * {@link com.periut.retroapi.energy.EnergyLookup} for the whole storage).
	 *
	 * @return the amount <b>not</b> accepted (IC2 semantics: 0 means all of it was taken)
	 */
	int injectEnergy(RetroDirection side, int amount);

	/**
	 * The largest packet the sink takes without harm (IC2 machines explode above their tier's
	 * voltage). The bridge never offers more than this in one {@code insert}. Not in IC2 1.103.
	 */
	default int getMaxSafeInput() {
		return Integer.MAX_VALUE;
	}
}
