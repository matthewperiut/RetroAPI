package com.periut.retronetwork.light.server;

import com.periut.retronetwork.chunk.mixin.server.ConnectionChunkAccessor;
import com.periut.retronetwork.chunk.server.ChunkSender;
import com.periut.retronetwork.light.LightConfig;
import com.periut.retronetwork.light.RetroLight;

import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.ServerWorld;
import net.minecraft.world.chunk.Chunk;
import net.ornithemc.osl.networking.api.server.ServerPlayNetworking;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.zip.Deflater;

/**
 * Dedicated server half of {@link RetroLight}. A chunk whose light changes ({@code ChunkLightDirtyMixin})
 * queues itself once; each tick the queue is handed to the players that have that chunk on screen, as a
 * section mask per chunk, and each player is sent what is due: chunks within {@code nearRadius} every tick,
 * the rest every {@code farInterval} ticks, nearest first, at most {@code sectionsPerTick} and not while the
 * connection is backed up. The light is read when it is sent, so any number of changes cost one section.
 *
 * <p>A chunk the player has not received yet (still queued, or a snapshot compressing) is skipped: its
 * chunk packet carries the light as it is when that is taken.
 */
public final class LightSyncServer {

	private LightSyncServer() {}

	private static final Logger LOGGER = LogManager.getLogger("RetroNetwork/Light");

	/** StationAPI keeps chunks in sections of its own; the vanilla nibble arrays this reads are not used there. */
	private static final boolean STATIONAPI = net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("stationapi");

	/** Chunks with light changes not yet handed out. Any thread that lights the world adds; the tick drains. */
	private static final ConcurrentLinkedQueue<Chunk> DIRTY = new ConcurrentLinkedQueue<>();

	private static final class PlayerLight {
		int dimension;
		/** Chunk key -> section bits not sent yet. */
		final Map<Long, Integer> pending = new HashMap<>();
	}

	private static final Map<ServerPlayerEntity, PlayerLight> PLAYERS = new IdentityHashMap<>();

	private static int tick;
	private static long bytes, payloads, sections, windowStart;

	/** Read by mixins on every light write: whether to record anything. */
	public static boolean active() {
		return !STATIONAPI && LightConfig.on(LightConfig.SERVER.lightUpdates);
	}

	/** A chunk's dirty bits went from none to some. */
	public static void dirtied(Chunk chunk) {
		DIRTY.add(chunk);
	}

	private static long key(int x, int z) {
		return (long) x << 32 | z & 0xFFFFFFFFL;
	}

	/** Whether the client has this chunk's data: told to load it, and the chunk packet left. */
	private static boolean has(ServerPlayerEntity player, ChunkPos pos) {
		return player.activeChunks.contains(pos) && !player.pendingChunkUpdates.contains(pos) && !ChunkSender.inFlight(player, pos);
	}

	/** End of the tick, after the block changes went out. */
	public static void tick(MinecraftServer server) {
		tick++;
		boolean on = active();
		List<ServerPlayerEntity> players = server.playerManager == null ? List.of() : server.playerManager.players;
		for (Chunk chunk; (chunk = DIRTY.poll()) != null; ) {
			int mask = ((LightDirty) chunk).retronetwork$takeLightDirty();
			if (!on || mask == 0 || !(chunk.world instanceof ServerWorld world)) continue;
			ChunkPos pos = null;
			for (int i = 0; i < world.players.size(); i++) {
				if (!(world.players.get(i) instanceof ServerPlayerEntity player)) continue;
				if (!ServerPlayNetworking.isPlayReady(player, RetroLight.LIGHT)) continue;
				if (pos == null) pos = new ChunkPos(chunk.x, chunk.z);
				if (!player.activeChunks.contains(pos)) continue;
				PlayerLight state = PLAYERS.computeIfAbsent(player, p -> new PlayerLight());
				if (state.dimension != player.dimensionId) {
					state.pending.clear();
					state.dimension = player.dimensionId;
				}
				state.pending.merge(key(chunk.x, chunk.z), mask, (a, b) -> a | b);
			}
		}
		if (PLAYERS.isEmpty()) return;
		for (Iterator<Map.Entry<ServerPlayerEntity, PlayerLight>> it = PLAYERS.entrySet().iterator(); it.hasNext(); ) {
			Map.Entry<ServerPlayerEntity, PlayerLight> e = it.next();
			ServerPlayerEntity player = e.getKey();
			if (!on || player.networkHandler.disconnected || !players.contains(player)) {
				it.remove();
				continue;
			}
			if (player.dimensionId != e.getValue().dimension) {
				e.getValue().pending.clear();
				continue;
			}
			send(server, player, e.getValue());
		}
		if (LightConfig.on(LightConfig.SERVER.log) && tick - windowStart >= 200) {
			LOGGER.info("[RLIGHT] {} KB/s, {} sections/s, {} payloads/s over {} ticks",
				String.format("%.1f", bytes / 1024.0 * 20 / (tick - windowStart)), sections * 20 / (tick - windowStart), payloads * 20 / (tick - windowStart), tick - windowStart);
			bytes = sections = payloads = 0;
			windowStart = tick;
		}
	}

	/**
	 * Set while a light payload is being queued: {@code LightPacketOrderMixin} puts it in the connection's
	 * world-packet queue. Block changes and chunk data ride that queue, and the ordinary one overtakes it;
	 * light sent there arrived before the chunk snapshot or block change it follows, which then wrote older
	 * light (and the client's own relight) over it for good. In the same queue the order is the tick's.
	 */
	public static boolean SENDING;

	/** Totals since start, for tests: bytes, payloads, sections. */
	public static final long[] TOTALS = new long[3];

	private record Due(long key, int x, int z, int distance) {}

	private static void send(MinecraftServer server, ServerPlayerEntity player, PlayerLight state) {
		if (state.pending.isEmpty()) return;
		int maxBytes = com.periut.retronetwork.chunk.ChunkConfig.SERVER.maxQueuedKb * 1024;
		if (((ConnectionChunkAccessor) player.networkHandler.connection).retronetwork$getSendQueueSize() >= maxBytes) return;
		ServerWorld world = server.getWorld(player.dimensionId);
		int px = (int) Math.floor(player.x) >> 4;
		int pz = (int) Math.floor(player.z) >> 4;
		int near = LightConfig.SERVER.nearRadius;
		boolean farDue = tick % Math.max(1, LightConfig.SERVER.farInterval) == 0;
		List<Due> due = new ArrayList<>();
		for (Iterator<Map.Entry<Long, Integer>> it = state.pending.entrySet().iterator(); it.hasNext(); ) {
			long k = it.next().getKey();
			int x = (int) (k >> 32), z = (int) k;
			ChunkPos pos = new ChunkPos(x, z);
			if (!player.activeChunks.contains(pos)) {
				it.remove(); // unloaded on the client; it gets the light with the chunk next time
				continue;
			}
			int d = Math.max(Math.abs(x - px), Math.abs(z - pz));
			if ((d <= near || farDue) && has(player, pos)) due.add(new Due(k, x, z, d));
		}
		if (due.isEmpty()) return;
		due.sort((a, b) -> Integer.compare(a.distance, b.distance));
		int budget = LightConfig.SERVER.sectionsPerTick;
		Batch batch = new Batch(player);
		for (Due d : due) {
			if (budget <= 0) break;
			if (!world.chunkCache.isChunkLoaded(d.x, d.z)) {
				state.pending.remove(d.key);
				continue;
			}
			Chunk chunk = world.getChunk(d.x, d.z);
			int mask = state.pending.get(d.key);
			for (int bit = 0; bit < 16 && budget > 0; bit++) {
				if ((mask & 1 << bit) == 0) continue;
				byte[] nibbles = bit < 8 ? chunk.skyLight.bytes : chunk.blockLight.bytes;
				batch.add(d.x, d.z, bit & 7, bit >= 8, nibbles);
				mask &= ~(1 << bit);
				budget--;
			}
			if (mask == 0) state.pending.remove(d.key);
			else state.pending.put(d.key, mask);
		}
		batch.flush();
	}

	private static final Deflater DEFLATER = new Deflater(6);
	private static final byte[] DEFLATE_BUF = new byte[8192];

	/** Up to {@link RetroLight#PER_PAYLOAD} entries, then a payload. Main thread. */
	private static final class Batch {
		final ServerPlayerEntity player;
		final byte[] raw = new byte[RetroLight.ENTRY * RetroLight.PER_PAYLOAD];
		int count;
		int size;

		Batch(ServerPlayerEntity player) {
			this.player = player;
		}

		void add(int x, int z, int section, boolean block, byte[] nibbles) {
			int i = this.size;
			this.raw[i] = (byte) (x >> 24);
			this.raw[i + 1] = (byte) (x >> 16);
			this.raw[i + 2] = (byte) (x >> 8);
			this.raw[i + 3] = (byte) x;
			this.raw[i + 4] = (byte) (z >> 24);
			this.raw[i + 5] = (byte) (z >> 16);
			this.raw[i + 6] = (byte) (z >> 8);
			this.raw[i + 7] = (byte) z;
			this.raw[i + 8] = (byte) (section | (block ? 8 : 0));
			RetroLight.copySection(nibbles, section, this.raw, i + 9, true);
			this.size += RetroLight.ENTRY;
			if (++this.count == RetroLight.PER_PAYLOAD) this.flush();
		}

		void flush() {
			if (this.count == 0) return;
			ByteArrayOutputStream out = new ByteArrayOutputStream(this.size / 4 + 16);
			try (DataOutputStream d = new DataOutputStream(out)) {
				// inflated length, then the zlib stream of: varint count, entries
				ByteArrayOutputStream head = new ByteArrayOutputStream(5);
				RetroLight.writeVarInt(new DataOutputStream(head), this.count);
				RetroLight.writeVarInt(d, head.size() + this.size);
				Deflater def = DEFLATER;
				def.reset();
				def.setInput(head.toByteArray());
				deflateInto(def, d, false);
				def.setInput(this.raw, 0, this.size);
				def.finish();
				deflateInto(def, d, true);
			} catch (IOException e) {
				throw new IllegalStateException(e);
			}
			byte[] payload = out.toByteArray();
			SENDING = true;
			try {
				ServerPlayNetworking.send(this.player, RetroLight.LIGHT, payload);
			} finally {
				SENDING = false;
			}
			bytes += payload.length;
			payloads++;
			sections += this.count;
			TOTALS[0] += payload.length;
			TOTALS[1]++;
			TOTALS[2] += this.count;
			this.count = 0;
			this.size = 0;
		}

		private static void deflateInto(Deflater def, DataOutputStream d, boolean finish) throws IOException {
			while (finish ? !def.finished() : !def.needsInput()) {
				int n = def.deflate(DEFLATE_BUF);
				d.write(DEFLATE_BUF, 0, n);
			}
		}
	}
}
