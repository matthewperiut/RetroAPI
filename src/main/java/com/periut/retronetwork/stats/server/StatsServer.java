package com.periut.retronetwork.stats.server;

import com.periut.retroapi.entrypoint.RetroServerModInitializer;
import com.periut.retronetwork.stats.StatsChannels;
import com.periut.retronetwork.transport.NetConnection;

import net.ornithemc.osl.networking.api.server.ServerPlayNetworking;

/**
 * Dedicated server half: answers each ping at once, on the reader thread, with the echoed time, the server's tick
 * figures and this player's server response time.
 */
public final class StatsServer implements RetroServerModInitializer {

	@Override
	public void initRetroServer() {
		ServerPlayNetworking.registerListener(StatsChannels.PING, (context, buffer) -> {
			final long clientNanos = buffer.readLong();
			com.periut.retronetwork.debug.NetTrace.handled(true, "stats_ping", clientNanos);
			if (!ServerPlayNetworking.isPlayReady(context.player(), StatsChannels.PONG)) return;
			final float[] response = ((NetConnection) context.player().networkHandler.connection).retronetwork$responseTimes().take();
			ServerPlayNetworking.send(context.player(), StatsChannels.PONG, out -> {
				out.writeLong(clientNanos);
				out.writeFloat(ServerTickStats.avgMspt);
				out.writeFloat(ServerTickStats.maxMspt);
				out.writeFloat(ServerTickStats.tps);
				out.writeFloat(response[0]);
				out.writeFloat(response[1]);
			});
		});
	}
}
