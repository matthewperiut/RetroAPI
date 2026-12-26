package com.periut.retronetwork.warm.server;

import com.periut.retroapi.entrypoint.RetroServerModInitializer;
import com.periut.retroapi.event.ServerTick;
import com.periut.retronetwork.modsync.ModSyncNet;
import com.periut.retronetwork.warm.RetroWarm;
import com.periut.retronetwork.warm.WarmChannels;
import com.periut.retronetwork.warm.WarmConfig;
import com.periut.retronetwork.warm.WarmGuis;
import com.periut.retronetwork.warm.WarmWire;
import com.periut.retrotweaks.mixin.screen.SlotAccessor;

import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.server.network.ServerPlayNetworkHandler;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.ornithemc.osl.networking.api.server.ServerPlayNetworking;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Dedicated server half of warm inventories: per player, every Scan Interval ticks, the inventories within the
 * radius whose contents changed since that player was last sent them go out nearest first within the player's
 * byte allowance. See {@code docs/retronetwork-warm-inventories.md} 1.2. Main thread only.
 */
public final class WarmServer implements RetroServerModInitializer {

	private static final class Sent {
		long items;
		int full;
		int checkTick;
		int nearTick;
	}

	private static final class PlayerState {
		int keepTicks;
		int dim = Integer.MIN_VALUE;
		final Map<Long, Sent> sent = new HashMap<>();
		double debt;
		long windowBytes;
		int windowEntries;
		int windowStart;
	}

	private record Candidate(BlockEntity be, long key, double dist, long items, Sent sent) {}

	/** By connection: the client says hello once per world, and a respawn there makes a new player object. */
	private static final Map<ServerPlayNetworkHandler, PlayerState> PLAYERS = new WeakHashMap<>();

	/** Totals since start, for tests. */
	public static long totalBytes, totalEntries;

	@Override
	public void initRetroServer() {
		WarmGuis.load();
		ServerPlayNetworking.registerListener(WarmChannels.HELLO, (context, buffer) -> {
			int version = buffer.readVarInt();
			int keep = buffer.readVarInt();
			context.ensureOnMainThread();
			if (version < 1) return;
			PlayerState s = new PlayerState();
			s.keepTicks = Math.max(5, Math.min(300, keep)) * 20;
			PLAYERS.put(context.player().networkHandler, s);
			if (WarmConfig.log()) RetroWarm.LOGGER.info("[RWARM] " + context.player().name + " hello, keep " + keep + " s");
		});
		ServerTick.EVENT.register(WarmServer::tick);
		com.periut.retronetwork.warm.debug.WarmBenchServer.install();
	}

	private static void tick(World world) {
		if (!WarmConfig.on(WarmConfig.SERVER.enabled) || PLAYERS.isEmpty()) return;
		int now = (int) world.getTime();
		int interval = Math.max(1, WarmConfig.val(WarmConfig.SERVER.interval, 5));
		for (PlayerEntity pe : new ArrayList<>(world.players)) {
			if (!(pe instanceof ServerPlayerEntity p)) continue;
			PlayerState s = PLAYERS.get(p.networkHandler);
			if (s == null || Math.floorMod(now + p.id, interval) != 0) continue;
			if (!ServerPlayNetworking.isPlayReady(p, WarmChannels.WARM)) continue;
			try {
				scan(world, p, s, now, interval);
			} catch (RuntimeException e) {
				RetroWarm.LOGGER.warn("[RWARM] scan failed for " + p.name, e);
			}
		}
	}

	private static long key(int x, int y, int z) {
		return ((long) (x & 0x3FFFFFF) << 38) | ((long) (z & 0x3FFFFFF) << 12) | (y & 0xFFF);
	}

	private static Set<Inventory> openInventories(PlayerEntity p) {
		ScreenHandler h = p.currentScreenHandler;
		if (h == null || h == p.playerScreenHandler) return Collections.emptySet();
		Set<Inventory> out = Collections.newSetFromMap(new IdentityHashMap<>());
		for (Slot slot : h.slots) {
			Inventory inv = ((SlotAccessor) slot).retrotweaks$getInventory();
			if (inv != p.inventory) out.add(inv);
		}
		return out;
	}

	private static void scan(World world, ServerPlayerEntity p, PlayerState s, int now, int interval) throws RuntimeException {
		if (s.dim != p.dimensionId) {
			s.sent.clear();
			s.dim = p.dimensionId;
		}
		int r = WarmConfig.val(WarmConfig.SERVER.radius, 6);
		double px = p.x, py = p.y + 1.0, pz = p.z;
		Set<Inventory> open = openInventories(p);
		List<Candidate> candidates = new ArrayList<>();
		int stateInterval = Math.max(1, WarmConfig.val(WarmConfig.SERVER.stateInterval, 20));
		int minCx = ((int) Math.floor(px) - r) >> 4, maxCx = ((int) Math.floor(px) + r) >> 4;
		int minCz = ((int) Math.floor(pz) - r) >> 4, maxCz = ((int) Math.floor(pz) + r) >> 4;
		double r2 = (double) r * r;
		for (int cx = minCx; cx <= maxCx; cx++) {
			for (int cz = minCz; cz <= maxCz; cz++) {
				if (!world.isPosLoaded(cx << 4, 64, cz << 4)) continue;
				Chunk chunk = world.getChunk(cx, cz);
				for (BlockEntity be : chunk.blockEntities.values()) {
					if (!(be instanceof Inventory inv) || be.isRemoved()) continue;
					double dx = be.x + 0.5 - px, dy = be.y + 0.5 - py, dz = be.z + 0.5 - pz;
					double d2 = dx * dx + dy * dy + dz * dz;
					if (d2 > r2) continue;
					long k = key(be.x, be.y, be.z);
					Sent sent = s.sent.get(k);
					if (sent != null) sent.nearTick = now;
					if (open.contains(inv)) continue;
					long items = WarmWire.itemSignature(inv);
					if (sent != null && sent.items == items && now - sent.checkTick < stateInterval) continue;
					candidates.add(new Candidate(be, k, d2, items, sent));
				}
			}
		}
		candidates.sort((a, b) -> Double.compare(a.dist, b.dist));

		ByteArrayOutputStream body = new ByteArrayOutputStream();
		DataOutputStream out = new DataOutputStream(body);
		int count = 0;
		double allowance = WarmConfig.val(WarmConfig.SERVER.budgetKbPerSecond, 16) * 1024.0 * interval / 20.0 - s.debt;
		int maxEntry = WarmConfig.val(WarmConfig.SERVER.maxEntryKb, 16) * 1024;
		try {
			for (Candidate c : candidates) {
				if (allowance <= 0 && count > 0) break;
				byte[] bytes = WarmWire.toBytes(WarmWire.encode(c.be));
				// The screen id counts too: it can be learned, or found ambiguous, after the contents went out.
				String gui = WarmGuis.get(c.be);
				int full = 31 * Arrays.hashCode(bytes) + gui.hashCode();
				Sent sent = c.sent;
				if (sent == null) {
					sent = new Sent();
					sent.nearTick = now;
					s.sent.put(c.key, sent);
				} else if (sent.items == c.items && sent.full == full) {
					sent.checkTick = now;
					continue;
				}
				sent.items = c.items;
				sent.full = full;
				sent.checkTick = now;
				if (bytes.length > maxEntry) continue;
				out.writeByte(WarmChannels.OP_PUT);
				out.writeInt(c.be.x);
				out.writeShort(c.be.y);
				out.writeInt(c.be.z);
				ModSyncNet.writeVarInt(out, world.getBlockId(c.be.x, c.be.y, c.be.z));
				out.writeUTF(gui);
				ModSyncNet.writeVarInt(out, bytes.length);
				out.write(bytes);
				allowance -= bytes.length + 16;
				count++;
				if (body.size() > 24000) break;
			}
			// Positions this player was sent that are in range but no longer hold an inventory; forget old ones.
			int forget = Math.max(100, s.keepTicks - 40);
			for (Iterator<Map.Entry<Long, Sent>> it = s.sent.entrySet().iterator(); it.hasNext(); ) {
				Map.Entry<Long, Sent> e = it.next();
				Sent sent = e.getValue();
				if (sent.nearTick == now) continue;
				long k = e.getKey();
				int x = (int) (k >> 38), z = (int) (k << 26 >> 38), y = (int) (k & 0xFFF);
				x = x << 6 >> 6;
				double dx = x + 0.5 - px, dy = y + 0.5 - py, dz = z + 0.5 - pz;
				if (dx * dx + dy * dy + dz * dz <= r2 && world.isPosLoaded(x, y, z)
						&& !(world.getBlockEntity(x, y, z) instanceof Inventory)) {
					out.writeByte(WarmChannels.OP_DROP);
					out.writeInt(x);
					out.writeShort(y);
					out.writeInt(z);
					count++;
					it.remove();
				} else if (now - sent.nearTick > forget) {
					it.remove();
				}
			}
		} catch (IOException e) {
			throw new IllegalStateException(e);
		}
		s.debt = Math.max(0, -allowance);
		if (count == 0) {
			logWindow(p, s, now, 0, 0);
			return;
		}
		ByteArrayOutputStream packet = new ByteArrayOutputStream(body.size() + 8);
		try (DataOutputStream d = new DataOutputStream(packet)) {
			d.writeByte(r);
			ModSyncNet.writeVarInt(d, count);
			body.writeTo(d);
		} catch (IOException e) {
			throw new IllegalStateException(e);
		}
		byte[] framed = WarmWire.frame(packet.toByteArray());
		ServerPlayNetworking.send(p, WarmChannels.WARM, framed);
		totalBytes += framed.length;
		totalEntries += count;
		logWindow(p, s, now, framed.length, count);
	}

	private static void logWindow(ServerPlayerEntity p, PlayerState s, int now, int bytes, int entries) {
		s.windowBytes += bytes;
		s.windowEntries += entries;
		if (now - s.windowStart >= 200) {
			if (WarmConfig.log() && s.windowBytes > 0) {
				RetroWarm.LOGGER.info(String.format("[RWARM] %s: %d entries, %.1f KB in %.1f s (%.2f KB/s), %d remembered",
					p.name, s.windowEntries, s.windowBytes / 1024.0, (now - s.windowStart) / 20.0,
					s.windowBytes / 1024.0 / Math.max(1, (now - s.windowStart) / 20.0), s.sent.size()));
			}
			s.windowBytes = 0;
			s.windowEntries = 0;
			s.windowStart = now;
		}
	}
}
