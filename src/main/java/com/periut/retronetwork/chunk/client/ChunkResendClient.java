package com.periut.retronetwork.chunk.client;

import com.periut.retronetwork.chunk.ChunkChannels;
import com.periut.retronetwork.chunk.ChunkConfig;
import com.periut.retronetwork.light.client.LightPlaceholder;

import net.minecraft.client.Minecraft;
import net.minecraft.world.World;
import net.minecraft.world.chunk.ChunkSource;
import net.ornithemc.osl.networking.api.client.ClientPlayNetworking;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Self-repair for a chunk the client was told to load (packet 50) whose data never came: it stays the empty
 * all-air column of packet 50 for good (seen under heavy CPU load). Every second, chunks around the player
 * that have been empty like that for {@link #AFTER} ticks are asked for again, each at most every
 * {@link #AGAIN} ticks; the server sends the ones the player still tracks. Only with a RetroNetwork server.
 */
public final class ChunkResendClient {

	private ChunkResendClient() {}

	static final int AFTER = 100, AGAIN = 200, RADIUS = 12;

	/** Chunk key -> tick it was first seen empty, or (negative) tick it was last asked for. */
	private static final Map<Long, Integer> SEEN = new HashMap<>();
	private static World seenWorld;
	private static int ticks;

	public static void tick(Minecraft minecraft) {
		World world = minecraft.world;
		if (world != seenWorld) {
			SEEN.clear();
			seenWorld = world;
		}
		if (++ticks % 20 != 0 || world == null || !world.isRemote || minecraft.player == null) return;
		if (!ChunkConfig.on(ChunkConfig.CLIENT.resend) || !ClientPlayNetworking.isPlayReady(ChunkChannels.RESEND)) return;
		ChunkSource source = world.getChunkSource();
		int px = (int) Math.floor(minecraft.player.x) >> 4, pz = (int) Math.floor(minecraft.player.z) >> 4;
		Map<Long, Integer> still = new HashMap<>();
		List<int[]> ask = new ArrayList<>();
		for (int cx = px - RADIUS; cx <= px + RADIUS; cx++) {
			for (int cz = pz - RADIUS; cz <= pz + RADIUS; cz++) {
				if (!source.isChunkLoaded(cx, cz) || !(source.getChunk(cx, cz) instanceof LightPlaceholder chunk) || !chunk.retronetwork$isPlaceholder()) continue;
				long key = (long) cx << 32 | cz & 0xFFFFFFFFL;
				Integer since = SEEN.get(key);
				if (since == null) since = ticks;
				if (ask.size() < 64 && (since >= 0 ? ticks - since >= AFTER : ticks + since >= AGAIN)) {
					ask.add(new int[] {cx, cz});
					since = -ticks;
				}
				still.put(key, since);
			}
		}
		SEEN.clear();
		SEEN.putAll(still);
		if (ask.isEmpty()) return;
		ClientPlayNetworking.send(ChunkChannels.RESEND, buffer -> {
			buffer.writeVarInt(ask.size());
			for (int[] c : ask) {
				buffer.writeInt(c[0]);
				buffer.writeInt(c[1]);
			}
		});
	}
}
