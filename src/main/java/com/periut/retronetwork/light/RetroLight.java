package com.periut.retronetwork.light;

import com.periut.retroapi.entrypoint.RetroModInitializer;
import com.periut.retroapi.network.RetroAPINetworking;

import net.ornithemc.osl.core.api.util.NamespacedIdentifier;
import net.ornithemc.osl.networking.api.ChannelIdentifiers;
import net.ornithemc.osl.networking.api.ChannelRegistry;

/**
 * RetroNetwork light sync, the 1.14 model on Beta: the client still lights its own block changes at once, and
 * the server, which owns the world, sends the light of every 16x16x16 section whose sky or block light changed
 * to the clients that have that chunk, once per tick, deflated, near chunks first. The client overwrites its
 * copy and redraws the section.
 *
 * <p>{@link #LIGHT}'s payload, deflated, after a varint of its inflated length: varint count, then per entry
 * {@code int chunkX, int chunkZ, byte section | 8 if block light}, then the section's 2048 nibble bytes in
 * the chunk's own order (x, z, then 16 y).
 */
public final class RetroLight implements RetroModInitializer {

	public static final NamespacedIdentifier LIGHT = ChannelIdentifiers.from("retronetwork", "light");

	/** Entry bytes: header plus one light type of one section. */
	public static final int ENTRY = 9 + 2048;

	/** Entries per payload: raw stays under a custom payload's 32767 bytes even if deflate gains nothing. */
	public static final int PER_PAYLOAD = 14;

	@Override
	public void initRetro() {
		ChannelRegistry.register(LIGHT, true, false);
		// Arriving before the chunk or block change it follows, it would be overwritten with older light for good.
		RetroAPINetworking.BEHIND_BLOCKS.add(LIGHT);
	}

	/** Copies one section of a 16x128x16 nibble array out of ({@code toPacket}) or into a 2048-byte block. */
	public static void copySection(byte[] nibbles, int section, byte[] buffer, int offset, boolean toPacket) {
		int i = offset;
		for (int x = 0; x < 16; x++) {
			for (int z = 0; z < 16; z++) {
				int base = x << 10 | z << 6 | section << 3;
				if (toPacket) {
					System.arraycopy(nibbles, base, buffer, i, 8);
				} else {
					System.arraycopy(buffer, i, nibbles, base, 8);
				}
				i += 8;
			}
		}
	}

	public static void writeVarInt(java.io.DataOutput out, int v) throws java.io.IOException {
		while ((v & ~0x7F) != 0) {
			out.writeByte(v & 0x7F | 0x80);
			v >>>= 7;
		}
		out.writeByte(v);
	}

	public static int readVarInt(java.io.DataInput in) throws java.io.IOException {
		int v = 0;
		for (int shift = 0; shift < 35; shift += 7) {
			int b = in.readByte();
			v |= (b & 0x7F) << shift;
			if ((b & 0x80) == 0) {
				return v;
			}
		}
		throw new java.io.IOException("varint too long");
	}
}
