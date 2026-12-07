package com.periut.retroapi.client.sound;

import com.periut.retroapi.event.client.ClientTick;
import com.periut.retroapi.network.RetroAPINetworking;
import com.periut.retroapi.sound.hook.SoundHooks;
import com.periut.retroapi.sound.sync.ClientSoundSync;
import com.periut.retroapi.sound.sync.SoundAuthority;
import com.periut.retroapi.sound.sync.SoundSyncCodec;
import net.minecraft.world.World;
import net.ornithemc.osl.networking.api.client.ClientConnectionEvents;
import net.ornithemc.osl.networking.api.client.ClientPlayNetworking;

/** Client wiring for the keyed-sound API: tick driver, packet listeners, singleplayer transport, teardown. */
public final class SoundSyncClient {
	private SoundSyncClient() {
	}

	/** From {@code RetroAPIClient.initClient}. */
	public static void register() {
		ClientSoundSync.install();
		ClientTick.EVENT.register(minecraft -> SoundHooks.tick());

		for (int type = SoundSyncCodec.START; type <= SoundSyncCodec.SYNC; type++) {
			final int packetType = type;
			ClientPlayNetworking.registerListener(RetroAPINetworking.soundChannel(type), (ctx, buffer) -> {
				byte[] data = new byte[buffer.readableBytes()];
				buffer.readBytes(data);
				ctx.ensureOnMainThread();
				ClientSoundSync.receive(packetType, data);
			});
		}

		ClientConnectionEvents.DISCONNECT.register(ctx -> {
			SoundHooks.stopAll();
			ClientSoundSync.reset();
		});

		// Singleplayer: the "server" is this process. Authority calls made by the local world's logic go
		// straight to ClientSoundSync, as the same bytes a dedicated server would send. Only a world whose
		// isRemote is false reaches it (RetroSoundAuthority ignores remote-world players).
		SoundAuthority.setTransport((playerName, player, type, payload) -> ClientSoundSync.receive(type, payload));
	}

	/** {@code Minecraft.setWorld} HEAD (SoundHookWorldMixin). */
	public static void onSetWorld(World previous, World next) {
		SoundHooks.stopAll();
		if (next == null) {
			ClientSoundSync.reset();
			SoundAuthority.forgetAll();
		} else if (!next.isRemote && (previous == null || previous.isRemote)) {
			// A singleplayer world opens: fresh local session, the in-process authority's prefixes apply.
			SoundAuthority.forgetAll();
			ClientSoundSync.beginLocalSession(SoundAuthority.ownedPrefixes());
		} else if (next.isRemote && previous != null && !previous.isRemote) {
			// Straight from singleplayer into a server without passing a null world.
			SoundAuthority.forgetAll();
			ClientSoundSync.beginRemoteSession();
		} else {
			// Dimension change (or the first world of a multiplayer join, whose SYNC may already be in):
			// sources are gone, server state stands and restarts next tick.
			ClientSoundSync.onWorldReplaced();
		}
	}
}
