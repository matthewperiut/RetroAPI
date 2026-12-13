package com.periut.retronetwork.light.client;

import com.periut.retronetwork.light.LightConfig;
import com.periut.retronetwork.light.RetroLight;

import net.minecraft.world.World;
import net.minecraft.world.chunk.ChunkSource;
import net.ornithemc.osl.networking.api.client.ClientPlayNetworking;

/**
 * A multiplayer client's chunk that was told to load (packet 50) but whose data has not arrived: all air,
 * sky light 15. Lighting the chunk next to it reads that sky light through the border, into caves and under
 * overhangs, and nothing on the server changes there, so no light sync ever corrects it. While the server
 * sends light ({@link LightSyncClient}), the client's own light updates skip columns next to such a chunk,
 * the way vanilla skips columns next to an unloaded one; the server's light stands there.
 */
public interface LightPlaceholder {

	boolean retronetwork$isPlaceholder();

	void retronetwork$setPlaceholder(boolean placeholder);

	/** Whether a client light update over {@code x, z +- range} would read a chunk that has no data yet. */
	static boolean nextToPlaceholder(World world, int x, int z, int range) {
		if (!LightConfig.on(LightConfig.CLIENT.apply) || !ClientPlayNetworking.isPlayReady(RetroLight.LIGHT)) return false;
		ChunkSource source = world.getChunkSource();
		for (int cx = (x - range) >> 4; cx <= (x + range) >> 4; cx++) {
			for (int cz = (z - range) >> 4; cz <= (z + range) >> 4; cz++) {
				if (source.getChunk(cx, cz) instanceof LightPlaceholder chunk && chunk.retronetwork$isPlaceholder()) return true;
			}
		}
		return false;
	}
}
