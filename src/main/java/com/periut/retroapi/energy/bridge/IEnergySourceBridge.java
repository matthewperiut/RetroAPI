package com.periut.retroapi.energy.bridge;

import com.periut.retroapi.util.RetroDirection;

/**
 * Shape of IC2 1.103 {@code ic2.api.IEnergySource} (+ {@code IEnergyEmitter}). A source pushes with
 * {@link BridgeRegistry#emitEnergyFrom}, the stand-in for {@code EnergyNet.emitEnergyFrom}; nothing
 * pulls from it (push-based contract), so the bridged storage of a pure source accepts nothing.
 */
public interface IEnergySourceBridge extends BridgedEnergy {
	/** Whether energy may leave through {@code side}, the source's own face. */
	boolean emitsEnergyTo(RetroDirection side);

	/** The largest packet this source emits, in native units. */
	int getMaxEnergyOutput();
}
