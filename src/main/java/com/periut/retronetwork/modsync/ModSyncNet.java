package com.periut.retronetwork.modsync;

import com.periut.retroapi.network.RetroAPINetworking;
import net.ornithemc.osl.core.api.util.NamespacedIdentifier;
import net.ornithemc.osl.networking.api.ChannelIdentifiers;
import net.ornithemc.osl.networking.api.ChannelRegistry;

import java.io.DataInput;
import java.io.DataOutput;
import java.io.IOException;

/** The mod-packet module's channel. */
public final class ModSyncNet {
	private ModSyncNet() {}

	/**
	 * Server to client: a tick's block entity states, full or as changed tags
	 * ({@code server.BlockEntitySyncQueue#entry}). A server sends it only to clients that listen on it.
	 */
	public static final NamespacedIdentifier BATCH = ChannelIdentifiers.from("retronetwork", "be_batch");

	/** {@link #BATCH}, deflated: varint length of the inflated payload, then the deflate (zlib) stream. */
	public static final NamespacedIdentifier BATCH_Z = ChannelIdentifiers.from("retronetwork", "be_batch_z");

	static void register() {
		ChannelRegistry.register(BATCH, true, false);
		ChannelRegistry.register(BATCH_Z, true, false);
		// The same queue as RetroAPI's own block entity channel: a delta must not pass the full state it builds on.
		RetroAPINetworking.BEHIND_BLOCKS.add(BATCH);
		RetroAPINetworking.BEHIND_BLOCKS.add(BATCH_Z);
	}

	public static void writeVarInt(DataOutput out, int v) throws IOException {
		while ((v & ~0x7F) != 0) {
			out.writeByte(v & 0x7F | 0x80);
			v >>>= 7;
		}
		out.writeByte(v);
	}

	public static int readVarInt(DataInput in) throws IOException {
		int v = 0;
		for (int shift = 0; shift < 35; shift += 7) {
			int b = in.readByte();
			v |= (b & 0x7F) << shift;
			if ((b & 0x80) == 0) {
				return v;
			}
		}
		throw new IOException("varint too long");
	}
}
