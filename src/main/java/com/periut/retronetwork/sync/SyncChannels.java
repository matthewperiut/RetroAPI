package com.periut.retronetwork.sync;

import net.ornithemc.osl.core.api.util.NamespacedIdentifier;
import net.ornithemc.osl.networking.api.ChannelIdentifiers;
import net.ornithemc.osl.networking.api.ChannelRegistry;

/**
 * The click prediction channel, client to server. OSL only lets the client send on it once the server has
 * registered a listener, so a server without RetroNetwork never sees it and keeps vanilla behaviour; the
 * server in turn only uses the per-slot correction for a click it received a prediction for.
 *
 * <p>Payload, sent just before the vanilla click packet it describes (same connection, so it arrives first):
 * {@code byte syncId, short actionType, varint n, n x (short slot, stack), stack cursor}, where a stack is
 * {@code short id (-1 = empty), byte count, short damage} - the client's slots after it simulated the
 * click, for every slot the click changed.
 */
public final class SyncChannels {

	private SyncChannels() {}

	public static final NamespacedIdentifier CLICK =
		ChannelRegistry.register(ChannelIdentifiers.from("retronetwork", "click_predict"), false, true);

	/** Force class init (channel registration) from the common entrypoint. */
	public static void init() {}
}
