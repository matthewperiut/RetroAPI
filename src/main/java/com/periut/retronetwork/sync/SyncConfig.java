package com.periut.retronetwork.sync;

import com.periut.retroapi.config.Cat;
import com.periut.retroapi.config.Opt;
import com.periut.retroapi.config.Scope;

/**
 * Movement and inventory sync settings, under Options &gt; Configs... &gt; RetroTweaks &gt; Networking &gt;
 * Movement &amp; Inventory Sync, saved to {@code config/retrotweaks.json}.
 *
 * <p>The server options keep beta's anti-cheat checks and only stop them from firing on movement the
 * client is allowed to make; they work with any client. The per-slot click correction needs both ends and
 * is negotiated through an OSL channel: a client or server without it keeps vanilla's full-window resend.
 */
public final class SyncConfig {

	private SyncConfig() {}

	public static final Server SERVER = new Server();
	public static final Client CLIENT = new Client();

	public static final class Root {
		@Cat(name = "Server", desc = "How a dedicated server checks moves and clicks", scope = Scope.WORLD)
		public final Server server = SERVER;
		@Cat(name = "Client", desc = "What this client sends and how it applies corrections", scope = Scope.CLIENT)
		public final Client client = CLIENT;
	}

	public static final Root ROOT = new Root();

	/** Read only by a dedicated server. */
	public static final class Server {
		@Opt(name = "Smooth Vehicle Enter/Exit", desc = "No position reset when getting in or out of a vehicle")
		public Boolean dismountSync = true;

		@Opt(name = "Per-Slot Click Correction", desc = "Fix only the slots a click got wrong (RetroNetwork clients)")
		public Boolean clickCorrection = true;

		@Opt(name = "Sync Log", desc = "Log move corrections and click rejects ([RSYNC])")
		public Boolean log = false;
	}

	/** Client-side. */
	public static final class Client {
		@Opt(name = "Feet-Anchored Teleports", desc = "Apply server positions at the feet, whatever the pose")
		public Boolean feetTeleports = true;

		@Opt(name = "Send Click Predictions", desc = "Let the server correct single slots instead of the window")
		public Boolean clickPredictions = true;
	}

	private static final boolean LOG_PROPERTY = Boolean.getBoolean("retronetwork.sync.log");

	public static boolean log() {
		return LOG_PROPERTY || Boolean.TRUE.equals(SERVER.log);
	}

	public static boolean on(Boolean b) {
		return Boolean.TRUE.equals(b);
	}
}
