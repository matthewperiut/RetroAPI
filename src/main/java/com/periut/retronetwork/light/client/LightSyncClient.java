package com.periut.retronetwork.light.client;

import com.periut.retroapi.entrypoint.RetroClientModInitializer;
import com.periut.retronetwork.light.LightConfig;
import com.periut.retronetwork.light.RetroLight;

import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.ornithemc.osl.networking.api.client.ClientPlayNetworking;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.util.zip.DataFormatException;
import java.util.zip.Inflater;

/** Client half of {@link RetroLight}: writes the server's light over this client's and redraws the section. */
public final class LightSyncClient implements RetroClientModInitializer {

	@Override
	public void initRetroClient() {
		ClientPlayNetworking.registerLegacyListener(RetroLight.LIGHT, (ctx, data) -> {
			ctx.ensureOnMainThread();
			World world = ctx.minecraft().world;
			if (world != null && world.isRemote && LightConfig.on(LightConfig.CLIENT.apply)) {
				apply(world, inflate(data));
			}
		});
	}

	private static final Inflater INFLATER = new Inflater();

	static byte[] inflate(byte[] data) throws IOException {
		DataInputStream in = new DataInputStream(new ByteArrayInputStream(data));
		int len = RetroLight.readVarInt(in);
		if (len < 0 || len > RetroLight.ENTRY * RetroLight.PER_PAYLOAD + 5) {
			throw new IOException("bad light payload length " + len);
		}
		int off = data.length - in.available();
		byte[] raw = new byte[len];
		Inflater inf = INFLATER;
		inf.reset();
		inf.setInput(data, off, data.length - off);
		try {
			int n = 0;
			while (n < len) {
				int k = inf.inflate(raw, n, len - n);
				if (k == 0 && (inf.finished() || inf.needsInput() || inf.needsDictionary())) break;
				n += k;
			}
			if (n != len) throw new IOException("short light payload " + n + "/" + len);
		} catch (DataFormatException e) {
			throw new IOException(e);
		}
		return raw;
	}

	static void apply(World world, byte[] raw) throws IOException {
		DataInputStream in = new DataInputStream(new ByteArrayInputStream(raw));
		int count = RetroLight.readVarInt(in);
		int offset = raw.length - in.available();
		for (int i = 0; i < count; i++, offset += RetroLight.ENTRY) {
			int x = (raw[offset] & 0xFF) << 24 | (raw[offset + 1] & 0xFF) << 16 | (raw[offset + 2] & 0xFF) << 8 | raw[offset + 3] & 0xFF;
			int z = (raw[offset + 4] & 0xFF) << 24 | (raw[offset + 5] & 0xFF) << 16 | (raw[offset + 6] & 0xFF) << 8 | raw[offset + 7] & 0xFF;
			int flags = raw[offset + 8];
			int section = flags & 7;
			Chunk chunk = world.getChunk(x, z);
			// Not loaded here (the client's cache answers with an empty chunk), or a mod's chunk without arrays.
			if (chunk == null || chunk.isEmpty() || chunk.x != x || chunk.z != z) continue;
			var nibbles = (flags & 8) != 0 ? chunk.blockLight : chunk.skyLight;
			if (nibbles == null || nibbles.bytes == null) continue;
			RetroLight.copySection(nibbles.bytes, section, raw, offset + 9, false);
			int bx = x * 16, by = section * 16, bz = z * 16;
			// One block wider: faces on the far side of the section boundary are lit from these blocks.
			world.setBlocksDirty(bx - 1, by - 1, bz - 1, bx + 16, by + 16, bz + 16);
		}
	}
}
