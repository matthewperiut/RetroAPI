package com.periut.retronetwork.playerlist.server;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import com.periut.retroapi.entrypoint.RetroServerModInitializer;
import com.periut.retronetwork.playerlist.PlayerListChannels;
import com.periut.retronetwork.stats.server.ServerTickStats;

import net.minecraft.server.MinecraftServer;
import net.minecraft.entity.player.ServerPlayerEntity;

import net.ornithemc.osl.networking.api.server.ServerPlayNetworking;

/**
 * Dedicated server half of the Tab list: times a probe round trip per player and sends everyone the names and
 * pings. Only players whose client registered the channels are sent anything.
 */
public final class PlayerListServer implements RetroServerModInitializer {

	private static final int INTERVAL_TICKS = 40;

	/**
	 * Ping by player name (ms, mean of the last {@link #SAMPLES} round trips, like the F3 ping), written by the
	 * reader threads, read by the tick thread. Was an EMA of {@code (old * 3 + now) / 4} in whole ms, which took
	 * ~10 probes (20 s) to come down after a spike.
	 */
	private static final Map<String, Integer> PINGS = new ConcurrentHashMap<>();
	private static final int SAMPLES = 4;
	/** Last round trips (ns) by name, slot {@code SAMPLES} counting them. */
	private static final Map<String, long[]> RECENT = new ConcurrentHashMap<>();
	private static volatile boolean dirty;

	private static final Set<String> ANNOUNCED = new HashSet<>();
	private static int lastSignature = -1;
	private static int ticks;

	@Override
	public void initRetroServer() {
		ServerPlayNetworking.registerListener(PlayerListChannels.ECHO, (context, buffer) -> {
			long stamp = buffer.readLong();
			com.periut.retronetwork.debug.NetTrace.handled(true, "list_echo", stamp);
			long rtt = System.nanoTime() - stamp;
			String name = context.player().name;
			long[] ring = RECENT.computeIfAbsent(name, n -> new long[SAMPLES + 1]);
			int ping;
			synchronized (ring) {
				ring[(int) (ring[SAMPLES]++ % SAMPLES)] = rtt;
				int n = (int) Math.min(ring[SAMPLES], SAMPLES);
				long sum = 0;
				for (int i = 0; i < n; i++) sum += ring[i];
				ping = (int) Math.min(Short.MAX_VALUE, Math.round(sum / (double) n / 1.0e6));
			}
			Integer old = PINGS.put(name, ping);
			if (old == null || old != ping) dirty = true;
		});
	}

	/** Called at the end of every server tick. */
	public static void tick(MinecraftServer server) {
		List<ServerPlayerEntity> players = server.playerManager.players;
		int signature = players.size();
		boolean fresh = false;
		for (ServerPlayerEntity player : players) {
			signature = signature * 31 + player.name.hashCode();
			if (ServerPlayNetworking.isPlayReady(player, PlayerListChannels.LIST) && ANNOUNCED.add(player.name)) fresh = true;
		}
		boolean due = ++ticks % INTERVAL_TICKS == 0;
		boolean list = due || fresh || signature != lastSignature || dirty;
		if (!list) return;
		dirty = false;
		lastSignature = signature;
		Set<String> names = new HashSet<>();
		for (ServerPlayerEntity player : players) names.add(player.name);
		ANNOUNCED.retainAll(names);
		PINGS.keySet().retainAll(names);
		RECENT.keySet().retainAll(names);
		final long now = System.nanoTime();
		for (ServerPlayerEntity player : players) {
			if (!ServerPlayNetworking.isPlayReady(player, PlayerListChannels.LIST)) continue;
			if (due || fresh) ServerPlayNetworking.send(player, PlayerListChannels.PROBE, out -> out.writeLong(now));
			ServerPlayNetworking.send(player, PlayerListChannels.LIST, out -> {
				out.writeFloat(ServerTickStats.avgMspt);
				out.writeFloat(ServerTickStats.tps);
				out.writeInt(players.size());
				for (ServerPlayerEntity other : players) {
					out.writeString(other.name);
					out.writeShort(PINGS.getOrDefault(other.name, -1));
				}
			});
		}
	}
}
