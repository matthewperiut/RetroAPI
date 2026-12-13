package com.periut.retronetwork.playerlist.client;

import com.periut.retroapi.entrypoint.RetroClientModInitializer;
import com.periut.retronetwork.NetConfig;
import com.periut.retronetwork.playerlist.PlayerListChannels;

import net.minecraft.client.Minecraft;
import net.minecraft.client.option.KeyBinding;

import net.ornithemc.osl.keybinds.api.KeybindEvents;
import net.ornithemc.osl.keybinds.api.KeybindRegistry;
import net.ornithemc.osl.networking.api.client.ClientPlayNetworking;

import org.lwjgl.input.Keyboard;

/**
 * Client half of the Tab player list: the "Player List" key (rebindable, Tab by default), the probe echo and the
 * latest list from the server. Against a server without the channels the list never shows (no fallback to nearby
 * player entities: they carry no ping and would only ever show a partial list).
 */
public final class PlayerListClient implements RetroClientModInitializer {

	private static final long STALE_NANOS = 6_000_000_000L;

	/** One received list; replaced whole so the render thread never sees a half-written one. */
	public record Snapshot(String[] names, int[] pings, float mspt, float tps, long received) {}

	private static KeyBinding key;
	private static volatile Snapshot snapshot;

	@Override
	public void initRetroClient() {
		KeybindEvents.REGISTER_KEYBINDS.register(() ->
			key = KeybindRegistry.register("key.retronetwork.player_list", Keyboard.KEY_TAB, "key.categories.retronetwork"));
		ClientPlayNetworking.registerListener(PlayerListChannels.PROBE, (context, buffer) -> {
			long sent = buffer.readLong();
			com.periut.retronetwork.debug.NetTrace.handled(false, "list_probe", sent);
			ClientPlayNetworking.send(PlayerListChannels.ECHO, out -> out.writeLong(sent));
		});
		ClientPlayNetworking.registerListener(PlayerListChannels.LIST, (context, buffer) -> {
			float mspt = buffer.readFloat(), tps = buffer.readFloat();
			int n = Math.min(buffer.readInt(), 1024);
			String[] names = new String[n];
			int[] pings = new int[n];
			for (int i = 0; i < n; i++) {
				names[i] = buffer.readString(64);
				pings[i] = buffer.readShort();
			}
			snapshot = new Snapshot(names, pings, mspt, tps, System.nanoTime());
		});
	}

	/** True when the server feeds a list (channel ready, a recent snapshot): {@link #visible} draws it while the key is held. */
	public static boolean hasList() {
		Snapshot s = snapshot;
		return s != null && ClientPlayNetworking.isPlayReady(PlayerListChannels.ECHO) && System.nanoTime() - s.received() <= STALE_NANOS;
	}

	/** The list to draw this frame, or null: toggle off, key up, a screen open, or the server not speaking this. */
	public static Snapshot visible(Minecraft minecraft) {
		Snapshot s = snapshot;
		if (s == null || key == null || key.code <= 0 || !Boolean.TRUE.equals(NetConfig.DISPLAY.showPlayerList)) return null;
		if (minecraft.currentScreen != null || !Keyboard.isKeyDown(key.code)) return null;
		if (!ClientPlayNetworking.isPlayReady(PlayerListChannels.ECHO) || System.nanoTime() - s.received() > STALE_NANOS) return null;
		return s;
	}
}
