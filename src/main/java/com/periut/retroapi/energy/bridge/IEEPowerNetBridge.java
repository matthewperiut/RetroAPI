package com.periut.retroapi.energy.bridge;

import com.periut.retroapi.util.RetroDirection;

/**
 * Shape of EE2 1.4.6.5 {@code ee.IEEPowerNet} (collectors, relays, condensers, DM/RM furnaces), receive
 * side only. EE's {@code byte} side is the receiver's face that touches the sender, so it maps to
 * {@link RetroDirection#fromFace}; here it is passed as a {@link RetroDirection}.
 *
 * <p>Not in the shape: {@code sendEnergy}/{@code sendAllPackets} (the source's own push loop; push to
 * non-EE neighbours with {@link BridgeRegistry#push}) and {@code passEnergy} (unused, returns false in EE).
 *
 * <p>EE2 uses a placeholder multiplier of 1.0 (EnergyUnits), since no established ratio exists.
 * Revisit when the EE port is written.
 */
public interface IEEPowerNetBridge extends BridgedEnergy {
	/**
	 * Offers {@code amount} native units through {@code side}. All or nothing.
	 *
	 * @param doIt false = only ask; true = take it (EE's own flag, the inverse of {@code simulate})
	 * @return whether the amount is (or would be) taken
	 */
	boolean receiveEnergy(int amount, RetroDirection side, boolean doIt);

	/**
	 * Extra native units an EE sender adds when sending to this tile (relays). EE-to-EE only: the
	 * bridge never adds it, so energy entering from another mod gets no relay bonus.
	 */
	int relayBonus();
}
