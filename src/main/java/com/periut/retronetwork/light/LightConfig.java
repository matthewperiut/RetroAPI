package com.periut.retronetwork.light;

import com.periut.retroapi.config.Cat;
import com.periut.retroapi.config.Opt;
import com.periut.retroapi.config.Scope;

/**
 * Server light sync, under Options &gt; Configs... &gt; RetroTweaks &gt; Networking &gt; Light, saved to
 * {@code config/retrotweaks.json}. Only between a RetroNetwork server and a RetroNetwork client: anyone else
 * never registers the channel and gets vanilla's behaviour.
 */
public final class LightConfig {

	private LightConfig() {}

	public static final Server SERVER = new Server();
	public static final Client CLIENT = new Client();

	public static final class Root {
		@Cat(name = "Server", desc = "What a dedicated server sends", scope = Scope.WORLD)
		public final Server server = SERVER;
		@Cat(name = "Client", desc = "What this client accepts", scope = Scope.CLIENT)
		public final Client client = CLIENT;
	}

	public static final Root ROOT = new Root();

	/** Read only by a dedicated server. */
	public static final class Server {
		@Opt(name = "Send Light Updates", desc = "Send the light of every 16-block section whose light changed")
		public Boolean lightUpdates = true;

		@Opt(name = "Near Radius", desc = "Chunks around a player whose light is sent every tick", min = 1, max = 15)
		public Integer nearRadius = 4;

		@Opt(name = "Far Interval", desc = "Ticks between light sends for farther chunks", min = 1, max = 100)
		public Integer farInterval = 10;

		@Opt(name = "Sections Per Tick", desc = "Most light sections sent to a player in one tick", min = 8, max = 1024)
		public Integer sectionsPerTick = 128;

		@Opt(name = "Light Log", desc = "Log light traffic every 10 s ([RLIGHT])")
		public Boolean log = false;
	}

	/** Client-side. */
	public static final class Client {
		@Opt(name = "Use Server Light", desc = "Take the light the server sends over this client's own")
		public Boolean apply = true;
	}

	public static boolean on(Boolean b) {
		return Boolean.TRUE.equals(b);
	}
}
