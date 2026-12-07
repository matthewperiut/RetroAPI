package com.periut.retroapi.peripheral;

/**
 * Something a computer mod can attach to and call by method name. RetroAPI's neutral form of
 * ComputerCraft 1.41's {@code IPeripheral}: the computer mod owns the Lua side, attach/detach and
 * any per-computer context; RetroAPI only carries the method table between mods.
 */
public interface Peripheral {
	/** The peripheral type, such as {@code "monitor"} or {@code "sensor"} (CC's {@code peripheral.getType}). */
	String getType();

	/** The names of the callable methods. The order is stable for the life of the peripheral. */
	String[] getMethodNames();

	/**
	 * Calls one method. Arguments and results are plain Java values (Boolean, Double, String, Map, null).
	 *
	 * @throws Exception to report an error back to the caller (CC turns it into a Lua error)
	 */
	Object[] callMethod(String method, Object[] args) throws Exception;
}
