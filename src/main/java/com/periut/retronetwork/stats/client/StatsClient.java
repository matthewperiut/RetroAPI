package com.periut.retronetwork.stats.client;

import com.periut.retroapi.entrypoint.RetroClientModInitializer;
import com.periut.retronetwork.NetConfig;
import com.periut.retronetwork.stats.StatsChannels;

import net.ornithemc.osl.networking.api.client.ClientPlayNetworking;

/**
 * Client half of the lag display: pings the server about once a second while F3 is shown and keeps the latest
 * answer. Everything is hidden unless the server answered a ping recently, so a vanilla server shows nothing.
 */
public final class StatsClient implements RetroClientModInitializer {

	private static final long INTERVAL_NANOS = 1_000_000_000L;
	private static final long STALE_NANOS = 5_000_000_000L;
	private static final int SAMPLES = 4;

	private static final float[] PINGS = new float[SAMPLES];
	private static int pingCount, pingIndex;
	private static volatile long lastPong;
	private static volatile float avgMspt, maxMspt, tps;
	/** Server response time: how long this player's packets last waited for the server's main thread; -1 unknown. */
	private static volatile float responseAvg = -1F, responseMax = -1F;
	private static long lastPing;

	@Override
	public void initRetroClient() {
		ClientPlayNetworking.registerListener(StatsChannels.PONG, (context, buffer) -> {
			long sent = buffer.readLong();
			com.periut.retronetwork.debug.NetTrace.handled(false, "stats_pong", sent);
			float avg = buffer.readFloat(), max = buffer.readFloat(), rate = buffer.readFloat();
			long now = System.nanoTime();
			synchronized (PINGS) {
				PINGS[pingIndex] = (now - sent) / 1.0e6F;
				pingIndex = (pingIndex + 1) % SAMPLES;
				if (pingCount < SAMPLES) pingCount++;
			}
			// Older servers end the pong here.
			if (buffer.readableBytes() >= 8) {
				float responseAvg = buffer.readFloat(), responseMax = buffer.readFloat();
				if (responseAvg >= 0F) {
					StatsClient.responseAvg = responseAvg;
					StatsClient.responseMax = responseMax;
				}
			}
			avgMspt = avg;
			maxMspt = max;
			tps = rate;
			lastPong = now;
		});
	}

	public static boolean enabled() {
		return Boolean.TRUE.equals(NetConfig.DISPLAY.showNetworkStats);
	}

	/** Called every frame while F3 is up. Sends the next ping when due; false when the server does not speak this. */
	public static boolean poll() {
		if (!enabled() || !ClientPlayNetworking.isPlayReady(StatsChannels.PING)) return false;
		long now = System.nanoTime();
		if (now - lastPing >= INTERVAL_NANOS) {
			lastPing = now;
			ClientPlayNetworking.send(StatsChannels.PING, buffer -> buffer.writeLong(now));
		}
		return lastPong != 0 && now - lastPong < STALE_NANOS;
	}

	public static float ping() {
		synchronized (PINGS) {
			float sum = 0;
			for (int i = 0; i < pingCount; i++) sum += PINGS[i];
			return pingCount == 0 ? 0 : sum / pingCount;
		}
	}

	public static float responseAvg() {
		return responseAvg;
	}

	public static float responseMax() {
		return responseMax;
	}

	public static float avgMspt() {
		return avgMspt;
	}

	public static float maxMspt() {
		return maxMspt;
	}

	public static float tps() {
		return tps;
	}
}
