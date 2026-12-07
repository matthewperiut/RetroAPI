package com.periut.retroapi.energy.bridge;

/**
 * Shape of IC2 1.103 {@code ic2.api.IEnergyStorage} (BatBox, MFE, MFSU). Optional: when a bridged
 * block entity also implements this, its {@code EnergyStorage} reports {@code getAmount} and
 * {@code getCapacity} from it (converted to E, rounded down). Otherwise both read 0.
 */
public interface IEnergyStorageBridge extends BridgedEnergy {
	/** Stored energy, native units. */
	int getStored();

	/** Capacity, native units. */
	int getCapacity();

	/** Output packet size, native units. */
	int getOutput();
}
