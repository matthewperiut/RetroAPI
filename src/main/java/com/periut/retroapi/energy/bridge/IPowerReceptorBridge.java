package com.periut.retroapi.energy.bridge;

/**
 * Shape of BuildCraft 2.2.14 {@code buildcraft.api.IPowerReceptor}. Energy arrives in the
 * {@link #getPowerProvider() provider}; BC engines push into it, and so does any E source through the
 * bridged {@code EnergyStorage}, which follows the Energy Link's rule: nothing below
 * {@code minEnergyReceived}, at most {@code min(maxEnergyReceived, room left)} per insert.
 *
 * <p>{@code setPowerProvider} is not part of the shape; set the field in the constructor.
 */
public interface IPowerReceptorBridge extends BridgedEnergy {
	/** The receptor's buffer, or null if it takes no power right now. */
	PowerProviderBridge getPowerProvider();

	/** Called by the receptor's own tick when enough energy is stored. */
	void doWork();

	/** MJ the receptor would like, used by BC pipes. 0 = no request. */
	int powerRequest();
}
