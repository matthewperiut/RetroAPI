package com.periut.retronetwork.predict;

import net.ornithemc.osl.core.api.util.NamespacedIdentifier;
import net.ornithemc.osl.networking.api.ChannelIdentifiers;
import net.ornithemc.osl.networking.api.ChannelRegistry;

/**
 * The two prediction channels. OSL marks a channel ready only once both ends registered it, so
 * {@code isPlayReady(PREDICT)} on the client IS the negotiation: false against vanilla, CraftBukkit or a
 * standalone RetroAPI server, and the client then falls back to vanilla behaviour.
 *
 * <p>Wire format, both directions: {@code varint type, varint seq, payload}.
 * <ul>
 * <li>{@link #BREAK} c2s: {@code int x, int y, int z, varint brokenId}; s2c: {@code boolean broken}.</li>
 * <li>{@link #DROP} c2s: {@code float vx, float vy, float vz} (sent INSTEAD of PlayerAction 4); s2c:
 *     {@code int entityId} or -1.</li>
 * <li>{@link #USE} c2s: nothing (a barrier after a vanilla interact); s2c: nothing.</li>
 * <li>{@link #INFO} c2s: nothing (sent once per world); s2c: {@code boolean pvp}. Older servers ignore the
 *     request and older clients ignore the answer.</li>
 * <li>{@link #HURT} s2c only, unasked: {@code float damagedSwingDir} when the player takes a hit that starts
 *     a hurt tilt (modern's {@code ClientboundHurtAnimationPacket}), right after its EntityStatus 2.</li>
 * </ul>
 * Acks are sent at the end of {@code PlayerManager.updateAllChunks}, so every block change the action caused
 * is already on the wire ahead of its ack.
 */
public final class PredictChannels {

	private PredictChannels() {}

	public static final NamespacedIdentifier PREDICT =
		ChannelRegistry.register(ChannelIdentifiers.from("retronetwork", "predict"), false, true);
	public static final NamespacedIdentifier PREDICT_ACK =
		ChannelRegistry.register(ChannelIdentifiers.from("retronetwork", "predict_ack"), true, false);

	public static final int BREAK = 0;
	public static final int DROP = 1;
	public static final int USE = 2;
	public static final int INFO = 3;
	public static final int HURT = 4;

	/** Force class init (channel registration) from the common entrypoint. */
	public static void init() {}
}
