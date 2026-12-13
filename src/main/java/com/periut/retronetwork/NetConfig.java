package com.periut.retronetwork;

import com.periut.retroapi.config.Cat;
import com.periut.retroapi.config.Opt;
import com.periut.retroapi.config.Scope;

/**
 * RetroNetwork's transport, display, server and debug settings, shown under Options &gt; Configs... &gt;
 * RetroTweaks &gt; Networking and saved to {@code config/retrotweaks.json} (see
 * {@link com.periut.retrotweaks.config.Config.Networking}). Read the fields directly, e.g. {@code NetConfig.TRANSPORT.instantSend}.
 *
 * <p>Nothing here changes the wire format, so each option works against vanilla peers: the client options
 * only change when this client writes and handles packets, the server options only change when the server
 * handles packets and how often it reports item positions (more of the same vanilla packets).
 */
public final class NetConfig {

	private NetConfig() {}

	public static final Transport TRANSPORT = new Transport();
	public static final Server SERVER = new Server();
	public static final Display DISPLAY = new Display();
	public static final Debug DEBUG = new Debug();

	/** Both sides: each side applies its own copy to its own connections. */
	public static final class Transport {
		@Opt(name = "Instant Send", desc = "Write and flush packets as they are queued")
		public Boolean instantSend = true;

		@Opt(name = "Handle Packets Every Frame", desc = "Client: apply server packets per frame, not tick")
		public Boolean handleEveryFrame = true;

		/** Read by {@code MinecraftFrameMixin}; 0 restores the fixed 100 packets per frame. */
		@Opt(name = "Frame Packet Budget", desc = "Client: ms per frame for a packet backlog (0 = 100 packets)", min = 0, max = 50)
		public Integer framePacketBudgetMs = 4;

		/** Both sides; read when a connection opens. */
		@Opt(name = "Buffered Reads", desc = "Read packets through a buffer, not a socket call each field")
		public Boolean bufferedReads = true;

		/** Read by {@code ClientWorldResetsMixin} when a world is created. */
		@Opt(name = "Fast Block Resets", desc = "Client: no O(n^2) scan per server block change (next world)")
		public Boolean fastBlockResets = true;

		@Opt(name = "Per-Frame Input", desc = "Client: act on clicks and the drop key the frame they happen")
		public Boolean perFrameInput = true;

		/** Both sides. Ping probes/echoes are answered on the connection's reader thread ({@code OffThreadChannels}). */
		@Opt(name = "Answer Pings Off-Thread", desc = "Answer ping packets as they arrive, not on the main thread")
		public Boolean offThreadPings = true;
	}

	/** Client only. Needs a RetroAPI server with RetroNetwork to show anything; hidden on any other server. */
	public static final class Display {
		@Opt(name = "Show Network Stats", desc = "Ping and server tick time on the F3 screen")
		public Boolean showNetworkStats = true;

		@Opt(name = "Show Player List", desc = "Hold the Player List key (Tab) to list online players with ping")
		public Boolean showPlayerList = true;
	}

	/** Read only by a dedicated server. */
	public static final class Server {
		@Opt(name = "Handle Packets Between Ticks", desc = "Act on player packets as they arrive")
		public Boolean handleBetweenTicks = true;

		/** {@code ServerWake}: needs Handle Packets Between Ticks. */
		@Opt(name = "Wake On Packet", desc = "Wait between ticks until a packet arrives, not in 1 ms polls")
		public Boolean wakeOnPacket = true;

		/**
		 * Vanilla 20 by default: measured, a shorter interval does not shrink each correction (the client's item
		 * simulation drifts from the server's at the same rate), it only applies the same teleport-style
		 * corrections more often, and vanilla resends a resting item's position every interval regardless.
		 * Worth lowering only together with client-side smoothing of corrections.
		 */
		@Opt(name = "Item Update Interval", desc = "Ticks between item position updates (vanilla 20)", min = 1, max = 20)
		public Integer itemUpdateInterval = 20;

		/**
		 * Vanilla (and modern) send a player's position to other players every 2 ticks. 1 halves the average wait
		 * before a move is sent and gives other players' lerp a steady 1-tick cadence; each update is a 7-9 byte
		 * relative move per watching player.
		 */
		@Opt(name = "Player Update Interval", desc = "Ticks between player position updates to others (vanilla 2)", min = 1, max = 2)
		public Integer playerUpdateInterval = 2;

		/**
		 * Mobs (any living entity but players) are reported every tick to players within Entity Tracking's Near
		 * Radius, instead of vanilla's every 3 ticks; farther players keep their distance tiers. Remote mobs then
		 * move, turn and animate from per-tick positions as in singleplayer. Needs Per-Player Positions.
		 */
		@Opt(name = "Near Mobs Every Tick", desc = "Mobs within Entity Tracking's Near Radius update every tick")
		public Boolean nearMobsEveryTick = true;
	}

	/** Client-side test tools. */
	public static final class Debug {
		@Opt(name = "Simulated Ping", desc = "Adds this round trip to the server, ms", min = 0, max = 1000)
		public Integer simulatedPing = 0;

		@Opt(name = "Packet Timing Log", desc = "Logs each stage of action packets ([RNET])")
		public Boolean timingLog = false;
	}
}
