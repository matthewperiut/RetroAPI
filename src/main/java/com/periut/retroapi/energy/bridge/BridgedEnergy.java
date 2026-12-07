package com.periut.retroapi.energy.bridge;

import com.periut.retroapi.energy.EnergyUnits;

/**
 * Base of every bridge interface: names the native unit, so {@link BridgeRegistry} can convert with
 * {@link EnergyUnits}. Return {@link EnergyUnits#IC2} ({@code "ic2"}), {@link EnergyUnits#BUILDCRAFT}
 * ({@code "bc"}) or an id the mod registered with {@link EnergyUnits#register}. An unregistered id throws
 * {@link IllegalArgumentException} the first time energy crosses.
 */
public interface BridgedEnergy {
	/** The {@link EnergyUnits} id of this tile's native energy unit. */
	String modId();
}
