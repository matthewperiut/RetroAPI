package com.periut.retronetwork.warm;

import com.periut.retroapi.config.Cat;
import com.periut.retroapi.config.Opt;
import com.periut.retroapi.config.Scope;

/**
 * Warm inventories, local machine simulation and ComputerCraft terminal prediction, under Options &gt;
 * Configs... &gt; RetroTweaks &gt; Networking &gt; Warm Inventories, saved to {@code config/retrotweaks.json}.
 * Design: {@code docs/retronetwork-warm-inventories.md}.
 */
public final class WarmConfig {

	private WarmConfig() {}

	public static final Server SERVER = new Server();
	public static final Client CLIENT = new Client();

	public static final class Root {
		@Cat(name = "Server", desc = "What a dedicated server sends ahead of a screen opening", scope = Scope.WORLD)
		public final Server server = SERVER;
		@Cat(name = "Client", desc = "Cache, local screens and machine models", scope = Scope.CLIENT)
		public final Client client = CLIENT;
	}

	public static final Root ROOT = new Root();

	/** Read only by a dedicated server. */
	public static final class Server {
		@Opt(name = "Warm Inventories", desc = "Send nearby inventories before they are opened (RetroNetwork clients)")
		public Boolean enabled = true;

		@Opt(name = "Radius", desc = "Blocks around the player", min = 2, max = 16)
		public Integer radius = 6;

		@Opt(name = "Scan Interval", desc = "Ticks between scans per player", min = 1, max = 20)
		public Integer interval = 5;

		@Opt(name = "Budget", desc = "KB per second per player", min = 1, max = 256)
		public Integer budgetKbPerSecond = 16;

		@Opt(name = "State Interval", desc = "Min ticks between progress-only resends of one inventory", min = 1, max = 200)
		public Integer stateInterval = 20;

		@Opt(name = "Max Entry Size", desc = "KB: larger inventories are not warmed", min = 1, max = 30)
		public Integer maxEntryKb = 16;

		@Opt(name = "Warm Log", desc = "Log bytes sent per player ([RWARM])")
		public Boolean log = false;
	}

	/** Client-side. */
	public static final class Client {
		@Opt(name = "Warm Inventories", desc = "Ask the server for nearby inventories")
		public Boolean enabled = true;

		@Opt(name = "Keep Seconds", desc = "Keep a cached inventory this long after walking away", min = 5, max = 300)
		public Integer keepSeconds = 30;

		@Opt(name = "Open From Cache", desc = "Furnaces and machines open at once with cached contents")
		public Boolean openFromCache = true;

		@Opt(name = "Simulate Machines", desc = "Progress bars advance locally between server updates")
		public Boolean simulate = true;

		@Opt(name = "Tolerance", desc = "Ticks a local furnace may run ahead of the server", min = 0, max = 20)
		public Integer toleranceTicks = 2;

		@Opt(name = "Computer Terminals", desc = "ComputerCraft: open at once, type locally until Enter")
		public Boolean terminals = true;
	}

	private static final boolean LOG_PROPERTY = Boolean.getBoolean("retronetwork.warm.log");

	public static boolean log() {
		return LOG_PROPERTY || Boolean.TRUE.equals(SERVER.log);
	}

	public static boolean on(Boolean b) {
		return Boolean.TRUE.equals(b);
	}

	public static int val(Integer v, int def) {
		return v == null ? def : v;
	}
}
