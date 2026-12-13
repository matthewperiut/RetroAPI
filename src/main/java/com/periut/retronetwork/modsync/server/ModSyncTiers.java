package com.periut.retronetwork.modsync.server;

import com.periut.retronetwork.modsync.ModSyncConfig;
import net.minecraft.entity.player.ServerPlayerEntity;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Distance tiers for server-to-client updates (Options &gt; RetroNetwork Mod Packets &gt; Distance Tiers): how
 * many ticks may pass between two updates of one thing to one watcher at a given distance. Near: every
 * tick; past the near radius every Mid Interval ticks; past the mid radius every Far Interval ticks.
 *
 * <p>Also the public seam for mods that send their own positional updates ({@link #allowPipeItem}).
 * Server thread only.
 */
public final class ModSyncTiers {
	private ModSyncTiers() {}

	/** Ticks between block entity updates for a watcher {@code distSq} blocks squared away; 1 with tiers off. */
	public static int blockEntityInterval(double distSq) {
		ModSyncConfig.Server c = ModSyncConfig.SERVER;
		if (!Boolean.TRUE.equals(c.tiers)) {
			return 1;
		}
		return tier(distSq, 1, val(c.midInterval, 4), val(c.farInterval, 15));
	}

	static int tier(double distSq, int near, int mid, int far) {
		ModSyncConfig.Server c = ModSyncConfig.SERVER;
		double n = val(c.nearRadius, 32);
		if (distSq <= n * n) {
			return near;
		}
		double m = Math.max(n, val(c.midRadius, 64));
		return distSq <= m * m ? mid : far;
	}

	private static int val(Integer v, int def) {
		return v == null || v < 1 ? def : v;
	}

	/** Each player's pipe items: item id to the server tick of the last update sent. */
	private static final Map<ServerPlayerEntity, Map<Integer, Integer>> PIPE = new WeakHashMap<>();
	private static int lastPrune;

	/**
	 * Whether a BuildCraft pipe item update for the pipe at (x, y, z) goes to {@code player}. Always for an item
	 * the player has not been sent (the client could not show it otherwise) and within the near radius; further
	 * out, one item's corrections at most every Pipe Mid / Pipe Far Interval ticks. The client keeps moving
	 * the item through the pipes in between, as it does between the server's own updates.
	 */
	public static boolean allowPipeItem(ServerPlayerEntity player, int x, int y, int z, int itemId) {
		ModSyncConfig.Server c = ModSyncConfig.SERVER;
		if (!Boolean.TRUE.equals(c.pipeItemTiers)) {
			return true;
		}
		int now = BlockEntitySyncQueue.tick;
		prune(now);
		double dx = player.x - (x + 0.5), dy = player.y - (y + 0.5), dz = player.z - (z + 0.5);
		int interval = tier(dx * dx + dy * dy + dz * dz, 1, val(c.pipeMidInterval, 40), val(c.pipeFarInterval, 120));
		Map<Integer, Integer> sent = PIPE.computeIfAbsent(player, p -> new HashMap<>());
		Integer last = sent.get(itemId);
		if (last != null && interval > 1 && now - last < interval) {
			return false;
		}
		sent.put(itemId, now);
		return true;
	}

	/** Forgets items not updated for a minute (gone, or in a chest): a later one with the id is sent as new. */
	private static void prune(int now) {
		if (now - lastPrune < 1200) {
			return;
		}
		lastPrune = now;
		for (Map<Integer, Integer> m : PIPE.values()) {
			for (Iterator<Integer> it = m.values().iterator(); it.hasNext(); ) {
				if (now - it.next() > 1200) {
					it.remove();
				}
			}
		}
	}
}
