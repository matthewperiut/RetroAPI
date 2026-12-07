package com.periut.retroapi.energy.bridge;

/**
 * Port of BuildCraft 2.2.14 {@code buildcraft.api.PowerProvider}: the buffer a {@link IPowerReceptorBridge}
 * holds, in native MJ. Fields and methods keep BC's names and integer maths.
 *
 * <p>Not ported: {@code update(receptor)}'s latency timer and the periodic power loss
 * ({@code configurePowerPerdition}); the receptor's own tick does those. NBT is the receptor's job.
 */
public class PowerProviderBridge {
	public int latency;
	public int minEnergyReceived;
	public int maxEnergyReceived;
	public int maxEnergyStored;
	public int minActivationEnergy;
	public int energyStored = 0;

	public void configure(int latency, int minEnergyReceived, int maxEnergyReceived, int minActivationEnergy, int maxStoredEnergy) {
		this.latency = latency;
		this.minEnergyReceived = minEnergyReceived;
		this.maxEnergyReceived = maxEnergyReceived;
		this.maxEnergyStored = maxStoredEnergy;
		this.minActivationEnergy = minActivationEnergy;
	}

	/** Whether the receptor takes energy now. BC default: always. */
	public boolean preConditions(IPowerReceptorBridge receptor) {
		return true;
	}

	/** BC semantics: nothing if below {@code min}; else everything up to {@code max}. */
	public int useEnergy(int min, int max, boolean doUse) {
		int result = 0;
		if (energyStored >= min) {
			result = Math.min(energyStored, max);
			if (doUse) {
				energyStored -= result;
			}
		}
		return result;
	}

	/** Adds MJ, clamped to {@link #maxEnergyStored}. As in BC the overflow is lost. */
	public void receiveEnergy(int quantity) {
		energyStored = Math.min(energyStored + quantity, maxEnergyStored);
	}
}
