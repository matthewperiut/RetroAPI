package com.periut.retronetwork.modsync.server;

import com.periut.retroapi.register.blockentity.BlockEntitySyncServer;
import com.periut.retroapi.register.blockentity.RetroSyncedBlockEntity;
import com.periut.retronetwork.modsync.ModSyncConfig;
import com.periut.retronetwork.modsync.ModSyncNet;
import com.periut.retronetwork.modsync.mixin.server.ChunkMapModSyncAccessor;
import com.periut.retronetwork.modsync.mixin.server.PlayerManagerModSyncInvoker;
import com.periut.retronetwork.modsync.mixin.server.TrackedChunkModSyncAccessor;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtIo;
import net.minecraft.network.packet.s2c.play.BlockUpdateS2CPacket;
import net.minecraft.server.ChunkMap;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.ServerWorld;
import net.minecraft.world.World;
import net.ornithemc.osl.networking.api.server.ServerPlayNetworking;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.zip.Deflater;

/**
 * Per-tick queue for {@code RetroBlockEntities.sync} on a dedicated server.
 *
 * <p>Without it every sync calls {@code blockUpdateEvent}: the tracked chunk then resends the block (0x35)
 * next to the block entity payload, a block entity synced three times in a tick is encoded and sent
 * three times, and ten or more synced positions in one chunk in one tick (a wire run, a pipe line) make
 * vanilla resend the whole changed region as a chunk packet plus every block entity in it.
 *
 * <p>Here each block entity is encoded once per tick, after the tick's block changes went out
 * ({@code updateAllChunks}), and sent to the players watching its chunk - the same players the dirty
 * path reached. The block itself is resent only when its id or meta differs from what was last sent
 * with it (mods that change meta silently and rely on sync to carry it keep working). A state
 * identical to the last one sent to the same watchers is skipped.
 *
 * <p>Players whose client listens on {@link ModSyncNet#BATCH} get all of a tick's states in one packet,
 * and a block entity whose watchers already have its previous state gets only the top-level NBT tags
 * that changed (a wire that lit up: its power byte). Other players get RetroAPI's usual per-block-entity
 * packets with the full state.
 *
 * <p>What each player holds is tracked per player ({@link Viewer}): every state that reaches a player on
 * any path ({@code BlockEntitySyncHooks.sentTo}: chunk sends, sync requests, this queue) is recorded, so a
 * delta is always against the state that client has. With Distance Tiers, a changed block entity stays in
 * a player's dirty set until {@link ModSyncTiers#blockEntityInterval} ticks have passed since that player's
 * last update of it, and then goes out with its state of that tick: far players get fewer, coalesced
 * updates, and one who walks into the near radius, or opens a screen, gets everything held back at once.
 */
public final class BlockEntitySyncQueue {

	private BlockEntitySyncQueue() {}

	private static final LinkedHashSet<BlockEntity> PENDING = new LinkedHashSet<>();

	/**
	 * A state a player was sent: the full NBT bytes, each top-level tag's bytes (null: no delta base), the
	 * block it went with, and the server tick. One instance is shared by every player sent it in a tick.
	 */
	private record Sent(byte[] data, Map<String, byte[]> tags, int blockId, int meta, int tick) {}

	/** Per player, main thread only. */
	private static final class Viewer {
		/** What this player's client holds, per block entity (identity, dropped with it). */
		final Map<BlockEntity, Sent> sent = new WeakHashMap<>();
		/** Changed since this player was last sent them, waiting for their tier's interval. */
		final LinkedHashSet<BlockEntity> dirty = new LinkedHashSet<>();
		Object screen;
	}

	/** By identity (a respawned player is a new object with the old one's id); {@link #flush} drops who is gone. */
	private static final Map<ServerPlayerEntity, Viewer> VIEWERS = new IdentityHashMap<>();

	/** Server ticks seen by {@link #flush}. */
	public static int tick;

	/** Counters for the bench/log: queued, sent (per player), skipped as unchanged, sent as a delta, held back a tick. */
	public static long queued, sent, skipped, deltas, deferred;

	/** {@code BlockEntitySyncHooks.serverQueue}: any thread. */
	public static boolean offer(BlockEntity be) {
		if (!Boolean.TRUE.equals(ModSyncConfig.SERVER.coalesce) || !(be.world instanceof ServerWorld)) {
			return false;
		}
		synchronized (PENDING) {
			PENDING.add(be);
		}
		return true;
	}

	private static Viewer viewer(ServerPlayerEntity p) {
		return VIEWERS.computeIfAbsent(p, k -> new Viewer());
	}

	/** The state {@link #flush} is sending through RetroAPI's per-block-entity packet, so the hook need not parse it. */
	private static Sent sending;

	/** {@code BlockEntitySyncHooks.sentTo}: {@code data} reached {@code player} on some path. Any thread. */
	public static void recordSent(Object player, BlockEntity be, byte[] data) {
		if (!(player instanceof ServerPlayerEntity p) || be.world == null) {
			return;
		}
		synchronized (VIEWERS) {
			record(p, be, data);
		}
	}

	private static void record(ServerPlayerEntity p, BlockEntity be, byte[] data) {
		Sent s = sending;
		if (s == null || s.data != data) {
			Map<String, byte[]> tags = null;
			try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(data))) {
				tags = tagBytes(NbtIo.read(in));
			} catch (IOException | RuntimeException e) {
				// no delta base: the next send is full
			}
			s = new Sent(data, tags, be.world.getBlockId(be.x, be.y, be.z), be.world.getBlockMeta(be.x, be.y, be.z), tick);
		}
		Viewer v = viewer(p);
		v.sent.put(be, s);
		v.dirty.remove(be);
	}

	/** This tick's encoding of one block entity, made the first time a player is due it. */
	private static final class Enc {
		byte[] data;
		/** The encoded compound, split into {@link #tags} only once the state is sent (most are skipped as unchanged). */
		NbtCompound nbt;
		Map<String, byte[]> tags;
		int id, meta;
		Sent sent;
		Map<String, byte[]> tags() {
			if (this.tags == null && this.nbt != null) {
				try {
					this.tags = tagBytes(this.nbt);
				} catch (IOException ex) {
					// no delta base: the next send is full
				}
				this.nbt = null;
			}
			return this.tags;
		}

		/** Batch records by the base they are a delta against (identity; null key: full). */
		Map<Sent, byte[]> entries;
	}

	/** End of the server tick's chunk updates. */
	public static void flush(MinecraftServer server) {
		synchronized (VIEWERS) {
			flushLocked(server);
		}
	}

	private static void flushLocked(MinecraftServer server) {
		tick++;
		BlockEntity[] batch;
		synchronized (PENDING) {
			batch = PENDING.isEmpty() ? null : PENDING.toArray(new BlockEntity[0]);
			PENDING.clear();
		}
		if (server.playerManager == null) {
			return;
		}
		List<ServerPlayerEntity> online = server.playerManager.players;
		// Weak keys would not do: a Viewer's screen leads back to its player.
		VIEWERS.keySet().removeIf(p -> online.stream().noneMatch(o -> o == p));
		Map<BlockEntity, List<ServerPlayerEntity>> watchers = new IdentityHashMap<>();
		if (batch != null) {
			for (BlockEntity be : batch) {
				queued++;
				if (!valid(be)) {
					continue;
				}
				List<ServerPlayerEntity> players = watchers(server, watchers, be);
				if (players != null) {
					for (ServerPlayerEntity p : players) {
						viewer(p).dirty.add(be);
					}
				}
			}
		}
		boolean skip = Boolean.TRUE.equals(ModSyncConfig.SERVER.skipUnchanged);
		boolean batching = Boolean.TRUE.equals(ModSyncConfig.SERVER.batch);
		Map<BlockEntity, Enc> encoded = new IdentityHashMap<>();
		for (ServerPlayerEntity p : new ArrayList<>(online)) {
			Viewer v = VIEWERS.get(p);
			if (v == null) {
				continue;
			}
			// A screen just opened: whatever it shows must be current, wherever it is.
			Object screen = p.currentScreenHandler;
			boolean force = screen != v.screen && screen != p.playerScreenHandler;
			v.screen = screen;
			if (v.dirty.isEmpty()) {
				continue;
			}
			boolean ready = batching && ServerPlayNetworking.isPlayReady(p, ModSyncNet.BATCH);
			boolean zip = ready && Boolean.TRUE.equals(ModSyncConfig.SERVER.compress) && ServerPlayNetworking.isPlayReady(p, ModSyncNet.BATCH_Z);
			ByteArrayOutputStream out = null;
			int count = 0;
			for (Iterator<BlockEntity> it = v.dirty.iterator(); it.hasNext(); ) {
				BlockEntity be = it.next();
				List<ServerPlayerEntity> players = valid(be) ? watchers(server, watchers, be) : null;
				if (players == null || !players.contains(p)) {
					// Gone, or out of this player's view: a chunk send brings the state if it comes back.
					it.remove();
					v.sent.remove(be);
					continue;
				}
				Sent last = v.sent.get(be);
				if (!force && last != null) {
					double dx = p.x - (be.x + 0.5), dy = p.y - (be.y + 0.5), dz = p.z - (be.z + 0.5);
					if (tick - last.tick < ModSyncTiers.blockEntityInterval(dx * dx + dy * dy + dz * dz)) {
						deferred++;
						continue;
					}
				}
				Enc e = encoded.get(be);
				if (e == null) {
					e = encode(be);
					if (e == null) {
						it.remove();
						continue;
					}
					encoded.put(be, e);
				}
				it.remove();
				boolean blockChanged = last == null || last.blockId != e.id || last.meta != e.meta;
				if (skip && !blockChanged && Arrays.equals(last.data, e.data)) {
					skipped++;
					continue;
				}
				if (e.sent == null) {
					e.sent = new Sent(e.data, e.tags(), e.id, e.meta, tick);
				}
				if (blockChanged) {
					p.networkHandler.sendPacket(new BlockUpdateS2CPacket(be.x, be.y, be.z, be.world));
				}
				sent++;
				byte[] entry = null;
				if (ready) {
					// The client merges a delta onto the state it was last given: last, as tracked here.
					Sent base = blockChanged || last.tags == null ? null : last;
					if (e.entries == null) {
						e.entries = new IdentityHashMap<>();
					}
					entry = e.entries.get(base);
					if (entry == null) {
						e.entries.put(base, entry = entry(be, e.data, base == null ? null : base.tags, e.tags()));
					}
				}
				if (entry != null && entry.length <= MAX_BATCH_BODY) {
					if (entry[10] == 1) {
						deltas++;
					}
					if (out != null && out.size() + entry.length > MAX_BATCH_BODY) {
						// Full: this part goes now (its block packets already went out above it).
						sendBatch(p, out, count, zip);
						out = null;
						count = 0;
					}
					if (out == null) {
						out = new ByteArrayOutputStream();
					}
					out.write(entry, 0, entry.length);
					count++;
					v.sent.put(be, e.sent);
				} else if (e.data.length <= MAX_BATCH_BODY) {
					// No batch channel, or one state too big to share a packet: RetroAPI's own packet.
					sending = e.sent;
					try {
						BlockEntitySyncServer.send(p, be, e.data); // recorded through the hook
					} finally {
						sending = null;
					}
				} else {
					// Larger than any custom payload may be: unsendable on every path. The client keeps (and
					// this player's record keeps) the last state it got.
					sent--;
					if (!warnedTooBig) {
						warnedTooBig = true;
						LOGGER.warn("Block entity {} at {},{},{} has a {}-byte sync state, over the packet limit; not sent",
							be.getClass().getName(), be.x, be.y, be.z, e.data.length);
					}
				}
			}
			// After the loop, so every block packet above is ahead of the states that need the block.
			if (out != null) {
				sendBatch(p, out, count, zip);
			}
		}
	}

	/**
	 * Body cap of one {@link ModSyncNet#BATCH} payload. A custom payload may carry at most 32767 bytes; the
	 * count varint and headroom stay under it.
	 */
	private static final int MAX_BATCH_BODY = Math.min(30000, Integer.getInteger("retronetwork.modsync.maxBatch", 30000)); // property: tests only
	private static final org.apache.logging.log4j.Logger LOGGER = org.apache.logging.log4j.LogManager.getLogger("RetroNetwork");
	private static boolean warnedTooBig;

	private static void sendBatch(ServerPlayerEntity p, ByteArrayOutputStream body, int count, boolean zip) {
		ByteArrayOutputStream b = new ByteArrayOutputStream(body.size() + 5);
		try (DataOutputStream d = new DataOutputStream(b)) {
			ModSyncNet.writeVarInt(d, count);
			body.writeTo(d);
		} catch (IOException ex) {
			throw new IllegalStateException(ex);
		}
		byte[] raw = b.toByteArray();
		if (zip && raw.length >= MIN_DEFLATE) {
			byte[] z = deflate(raw);
			if (z.length < raw.length) {
				ServerPlayNetworking.send(p, ModSyncNet.BATCH_Z, z);
				return;
			}
		}
		ServerPlayNetworking.send(p, ModSyncNet.BATCH, raw);
	}

	/** Smaller batches gain too little to be worth a deflate. */
	private static final int MIN_DEFLATE = 96;
	private static final Deflater DEFLATER = new Deflater(6);
	private static final byte[] DEFLATE_BUF = new byte[8192];

	/** {@link ModSyncNet#BATCH_Z}'s payload: varint inflated length, then the zlib stream. Main thread (under VIEWERS). */
	private static byte[] deflate(byte[] raw) {
		Deflater d = DEFLATER;
		d.reset();
		d.setInput(raw);
		d.finish();
		ByteArrayOutputStream out = new ByteArrayOutputStream(raw.length / 3 + 16);
		try (DataOutputStream o = new DataOutputStream(out)) {
			ModSyncNet.writeVarInt(o, raw.length);
		} catch (IOException ex) {
			throw new IllegalStateException(ex);
		}
		while (!d.finished()) {
			int n = d.deflate(DEFLATE_BUF);
			out.write(DEFLATE_BUF, 0, n);
		}
		return out.toByteArray();
	}

	private static boolean valid(BlockEntity be) {
		World w = be.world;
		return !be.isRemoved() && w != null && be instanceof RetroSyncedBlockEntity && w.getBlockEntity(be.x, be.y, be.z) == be;
	}

	private static Enc encode(BlockEntity be) {
		Enc e = new Enc();
		try {
			NbtCompound nbt = new NbtCompound();
			((RetroSyncedBlockEntity) be).writeSyncNbt(nbt);
			ByteArrayOutputStream bytes = new ByteArrayOutputStream();
			try (DataOutputStream d = new DataOutputStream(bytes)) {
				NbtIo.write(nbt, d);
			}
			e.data = bytes.toByteArray();
			e.nbt = nbt;
		} catch (IOException ex) {
			return null;
		}
		e.id = be.world.getBlockId(be.x, be.y, be.z);
		e.meta = be.world.getBlockMeta(be.x, be.y, be.z);
		return e;
	}

	/**
	 * One block entity's record in a {@link ModSyncNet#BATCH} packet: x (int), y (short), z (int), then kind 0
	 * and the full NBT, or kind 1 and the changed top-level tags plus the names of removed ones, whichever is
	 * smaller. {@code base} null: full.
	 */
	private static byte[] entry(BlockEntity be, byte[] data, Map<String, byte[]> base, Map<String, byte[]> tags) {
		try {
			ByteArrayOutputStream b = new ByteArrayOutputStream(data.length + 16);
			DataOutputStream d = new DataOutputStream(b);
			d.writeInt(be.x);
			d.writeShort(be.y);
			d.writeInt(be.z);
			byte[] delta = base == null ? null : delta(base, tags);
			if (delta != null && delta.length < data.length) {
				d.writeByte(1);
				d.write(delta);
			} else {
				d.writeByte(0);
				ModSyncNet.writeVarInt(d, data.length);
				d.write(data);
			}
			return b.toByteArray();
		} catch (IOException e) {
			throw new IllegalStateException(e);
		}
	}

	/** varint changed count, each changed tag as NBT writes it (type, name, payload), varint removed count, names. */
	private static byte[] delta(Map<String, byte[]> base, Map<String, byte[]> tags) throws IOException {
		ByteArrayOutputStream changed = new ByteArrayOutputStream();
		int n = 0;
		for (Map.Entry<String, byte[]> e : tags.entrySet()) {
			if (!Arrays.equals(base.get(e.getKey()), e.getValue())) {
				changed.write(e.getValue());
				n++;
			}
		}
		List<String> removed = new ArrayList<>();
		for (String k : base.keySet()) {
			if (!tags.containsKey(k)) {
				removed.add(k);
			}
		}
		ByteArrayOutputStream b = new ByteArrayOutputStream(changed.size() + 4);
		DataOutputStream d = new DataOutputStream(b);
		ModSyncNet.writeVarInt(d, n);
		changed.writeTo(d);
		ModSyncNet.writeVarInt(d, removed.size());
		for (String k : removed) {
			d.writeUTF(k);
		}
		d.flush();
		return b.toByteArray();
	}

	private static Map<String, byte[]> tagBytes(NbtCompound nbt) throws IOException {
		Map<String, byte[]> tags = new LinkedHashMap<>();
		for (NbtElement e : nbt.values()) {
			ByteArrayOutputStream b = new ByteArrayOutputStream();
			try (DataOutputStream d = new DataOutputStream(b)) {
				NbtElement.writeTag(e, d);
			}
			tags.put(e.getKey(), b.toByteArray());
		}
		return tags;
	}

	/** The players watching a block entity's chunk (vanilla's per-chunk list), cached for the tick; or null. */
	private static List<ServerPlayerEntity> watchers(MinecraftServer server, Map<BlockEntity, List<ServerPlayerEntity>> cache, BlockEntity be) {
		if (cache.containsKey(be)) {
			return cache.get(be);
		}
		List<ServerPlayerEntity> players = null;
		ChunkMap map = ((PlayerManagerModSyncInvoker) server.playerManager).retronetwork$getChunkMap(be.world.dimension.id);
		if (map != null) {
			int cx = be.x >> 4, cz = be.z >> 4;
			Object tracked = ((ChunkMapModSyncAccessor) map).retronetwork$chunkMapping().get(cx + 2147483647L | cz + 2147483647L << 32);
			players = tracked == null ? null : ((TrackedChunkModSyncAccessor) tracked).retronetwork$players();
		}
		cache.put(be, players);
		return players;
	}
}
