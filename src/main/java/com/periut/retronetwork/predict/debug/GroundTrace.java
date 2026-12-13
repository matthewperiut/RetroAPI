package com.periut.retronetwork.predict.debug;

import com.periut.retronetwork.predict.RetroPredict;

import net.minecraft.entity.passive.ChickenEntity;
import net.minecraft.world.World;

import java.util.Locale;

/**
 * Debug, inert unless {@code -Dretronetwork.groundtrace=<sp|host:port>}: logs every chicken's onGround and wing
 * spread each tick, {@code [GT-S]} from the authoritative world and {@code [GT-C]} from the client's (see
 * {@link GroundTraceClient}), to compare remote mobs' onGround with the server's.
 */
public final class GroundTrace {

	private GroundTrace() {}

	public static final String TARGET = System.getProperty("retronetwork.groundtrace");
	public static final boolean ACTIVE = TARGET != null;

	public static void log(String side, World world) {
		for (Object o : world.entities) {
			if (o instanceof ChickenEntity c) {
				RetroPredict.LOGGER.info(String.format(Locale.ROOT, "[GT-%s] w%d e%d og=%b x=%.3f y=%.3f z=%.3f wing=%.3f",
					side, world.getTime(), c.id, c.onGround, c.x, c.boundingBox.minY, c.z, c.maxWingDeviation));
			}
		}
	}
}
