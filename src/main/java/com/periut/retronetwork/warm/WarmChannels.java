package com.periut.retronetwork.warm;

import net.ornithemc.osl.core.api.util.NamespacedIdentifier;
import net.ornithemc.osl.networking.api.ChannelIdentifiers;
import net.ornithemc.osl.networking.api.ChannelRegistry;

/**
 * Warm inventory channels. OSL marks a channel ready only once both ends registered it, so a server only sends
 * {@link #WARM} to a client that sent {@link #HELLO}, and a client only says hello to a server listening for it.
 *
 * <p>{@link #HELLO} c2s: {@code varint version, varint keepSeconds}. {@link #WARM} s2c: {@code byte flags}
 * (bit 0 deflated: {@code varint rawLength} + zlib), body {@code byte radius, varint n, n x entry}; entry
 * {@code byte op, int x, short y, int z}, op 0 adds {@code varint blockId, utf guiId, varint len, nbt}.
 */
public final class WarmChannels {

	private WarmChannels() {}

	public static final NamespacedIdentifier HELLO =
		ChannelRegistry.register(ChannelIdentifiers.from("retronetwork", "warm_hello"), false, true);
	public static final NamespacedIdentifier WARM =
		ChannelRegistry.register(ChannelIdentifiers.from("retronetwork", "warm"), true, false);

	public static final int VERSION = 1;
	public static final int OP_PUT = 0;
	public static final int OP_DROP = 1;

	public static void init() {}
}
