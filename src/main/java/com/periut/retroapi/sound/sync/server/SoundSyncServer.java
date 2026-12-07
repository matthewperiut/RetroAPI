package com.periut.retroapi.sound.sync.server;

import com.periut.retroapi.network.RetroAPINetworking;
import com.periut.retroapi.sound.sync.SoundAuthority;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.server.MinecraftServer;
import net.ornithemc.osl.core.api.util.NamespacedIdentifier;
import net.ornithemc.osl.networking.api.server.ServerConnectionEvents;
import net.ornithemc.osl.networking.api.server.ServerPlayNetworking;

/**
 * Dedicated-server wiring for keyed sounds: the OSL transport, the full {@code SYNC} at
 * {@code PLAY_READY}, and forgetting a player's table on disconnect. Server-only (names
 * {@code ServerPlayerEntity}); referenced only from {@code RetroAPIServer}.
 */
public final class SoundSyncServer {
	private SoundSyncServer() {
	}

	public static void register() {
		SoundAuthority.setTransport(SoundSyncServer::send);
		ServerConnectionEvents.PLAY_READY.register(ctx -> {
			ServerPlayerEntity player = ctx.player();
			SoundAuthority.sendSync(player.name, player);
		});
		ServerConnectionEvents.DISCONNECT.register(ctx -> SoundAuthority.forget(ctx.player().name));
	}

	private static void send(String playerName, Object player, int type, byte[] payload) {
		ServerPlayerEntity target = player instanceof ServerPlayerEntity p ? p : find(playerName);
		NamespacedIdentifier channel = RetroAPINetworking.soundChannel(type);
		// Never before play-ready: OSL would drop it anyway, and the SYNC at PLAY_READY carries the table.
		if (target != null && ServerPlayNetworking.isPlayReady(target, channel)) {
			ServerPlayNetworking.send(target, channel, buffer -> buffer.writeBytes(payload));
		}
	}

	private static ServerPlayerEntity find(String name) {
		Object game = FabricLoader.getInstance().getGameInstance();
		if (!(game instanceof MinecraftServer server) || server.playerManager == null) {
			return null;
		}
		for (Object candidate : server.playerManager.players) {
			if (candidate instanceof ServerPlayerEntity online && name.equals(online.name)) {
				return online;
			}
		}
		return null;
	}
}
