package com.periut.retronetwork.chunk;

import net.ornithemc.osl.core.api.util.NamespacedIdentifier;
import net.ornithemc.osl.networking.api.ChannelIdentifiers;
import net.ornithemc.osl.networking.api.ChannelRegistry;

/**
 * The chunk ack channel. OSL tells each side which channels the OTHER side has a listener for, so the channel
 * is registered both ways and the client keeps an (empty) listener on it: that is what makes
 * {@code ServerPlayNetworking.isPlayReady(player, ACK)} true for a client with RetroNetwork, and false for a
 * vanilla client or one without RetroNetwork, which the server then paces by its own send queue alone. The
 * client sends only when {@code ClientPlayNetworking.isPlayReady(ACK)} (the server listens).
 *
 * <p>Payload: {@code varint total} - how many full chunk packets (16x128x16) this client has applied since
 * it joined. Cumulative, so acks lost to the join window (before channels are registered) cost nothing.
 */
public final class ChunkChannels {

	private ChunkChannels() {}

	public static final NamespacedIdentifier ACK =
		ChannelRegistry.register(ChannelIdentifiers.from("retronetwork", "chunk_ack"), true, true);

	/**
	 * Client to server: chunks told to load (packet 50) whose data never came, {@code varint n, n x (int x, int z)}.
	 * The server sends each again if the player still tracks it. See {@code ChunkResendClient}.
	 */
	public static final NamespacedIdentifier RESEND =
		ChannelRegistry.register(ChannelIdentifiers.from("retronetwork", "chunk_resend"), true, true);

	/** Force class init (channel registration) from the common entrypoint. */
	public static void init() {}
}
