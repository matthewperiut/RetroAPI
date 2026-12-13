package com.periut.retronetwork.chunk;

import com.periut.retroapi.config.Cat;
import com.periut.retroapi.config.Opt;
import com.periut.retroapi.config.Scope;

/**
 * Chunk streaming settings, under Options &gt; Configs... &gt; RetroTweaks &gt; Networking &gt; Chunks,
 * saved to {@code config/retrotweaks.json}. Design and measurements: {@code docs/retronetwork-chunks.md}.
 *
 * <p>The server options only change WHEN and in WHICH ORDER the server writes vanilla chunk packets, so
 * they work with any client, including vanilla Beta. The one option that needs the client's help (acks)
 * is negotiated through an OSL channel and stays inactive against a client that does not register it.
 */
public final class ChunkConfig {

	private ChunkConfig() {}

	public static final Server SERVER = new Server();
	public static final Client CLIENT = new Client();

	public static final class Root {
		@Cat(name = "Server", desc = "How a dedicated server streams chunks", scope = Scope.WORLD)
		public final Server server = SERVER;
		@Cat(name = "Client", desc = "What this client tells the server", scope = Scope.CLIENT)
		public final Client client = CLIENT;
	}

	public static final Root ROOT = new Root();

	/** Read only by a dedicated server. */
	public static final class Server {
		@Opt(name = "Paced Chunk Sender", desc = "Send chunks from the tick, many per tick")
		public Boolean sender = true;

		@Opt(name = "Nearest First", desc = "Send the closest missing chunk first")
		public Boolean nearestFirst = true;

		@Opt(name = "Compress Off Thread", desc = "Deflate chunk packets on worker threads")
		public Boolean asyncCompression = true;

		@Opt(name = "Chunks Per Tick", desc = "Most chunks started per player per tick", min = 1, max = 64)
		public Integer chunksPerTick = 16;

		@Opt(name = "Queued Chunks", desc = "Most world packets waiting per player", min = 1, max = 64)
		public Integer maxQueued = 8;

		@Opt(name = "Queued KB", desc = "Stop adding while this much is unsent (KB)", min = 64, max = 900)
		public Integer maxQueuedKb = 384;

		@Opt(name = "Client Ack Window", desc = "Chunks in flight to an acking client", min = 4, max = 256)
		public Integer ackWindow = 48;

		@Opt(name = "Hold Updates Until Sent", desc = "No block changes for a chunk the client has not received")
		public Boolean holdUnsentUpdates = true;

		@Opt(name = "Resend Decorated Chunks", desc = "Send a chunk again when world generation writes into it after it went out")
		public Boolean resendDecorated = true;

		@Opt(name = "Finished Chunks First", desc = "Prefer chunks whose decoration is complete; others wait up to 2 s")
		public Boolean decoratedFirst = true;

		@Opt(name = "Chunk Log", desc = "Log join fill times and chunk send cost ([RCHUNK])")
		public Boolean log = false;
	}

	/** Client-side. */
	public static final class Client {
		@Opt(name = "Acknowledge Chunks", desc = "Let the server pace chunks to this client")
		public Boolean acks = true;

		@Opt(name = "Repair Missing Chunks", desc = "Ask the server again for a chunk still empty after 5 s")
		public Boolean resend = true;
	}

	private static final boolean LOG_PROPERTY = Boolean.getBoolean("retronetwork.chunk.log");

	public static boolean log() {
		return LOG_PROPERTY || Boolean.TRUE.equals(SERVER.log);
	}

	public static boolean on(Boolean b) {
		return Boolean.TRUE.equals(b);
	}
}
