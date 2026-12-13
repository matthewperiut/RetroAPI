package com.periut.retronetwork.tracking;

import com.periut.retroapi.config.Cat;
import com.periut.retroapi.config.Opt;
import com.periut.retroapi.config.Scope;

/**
 * Server entity tracking (Options &gt; Configs... &gt; RetroTweaks &gt; Networking &gt; Entity Tracking,
 * saved to {@code config/retrotweaks.json}). Everything here sends plain vanilla packets, so vanilla clients
 * benefit too. Read only by a dedicated server.
 */
public final class TrackingConfig {

	private TrackingConfig() {}

	public static final Server SERVER = new Server();
	public static final Client CLIENT = new Client();

	public static final class Root {
		@Cat(name = "Server", desc = "How a dedicated server reports entity positions", scope = Scope.WORLD)
		public final Server server = SERVER;

		@Cat(name = "Client", desc = "How this client shows the vehicle it rides", scope = Scope.CLIENT)
		public final Client client = CLIENT;
	}

	public static final Root ROOT = new Root();

	public static final class Server {
		/**
		 * Ticks between position updates of a minecart or boat a player rides (vanilla 5, like any vehicle).
		 * Modern Minecraft tracks vehicles every 3 ticks and moves a ridden boat on the client; Beta's client
		 * only lerps toward each update, so at 5 ticks a cart that bounces off a rail end stands still and
		 * then jumps. 0 keeps the vanilla interval.
		 */
		@Opt(name = "Ridden Vehicle Interval", desc = "Ticks between a ridden cart or boat's updates (0 = vanilla 5)", min = 0, max = 5)
		public Integer riddenVehicleInterval = 1;

		/**
		 * Remember, for every watcher, the position each entity was last reported at, instead of one shared
		 * position for all watchers. Lets watchers be updated at different rates (Distance Tiers), and fixes
		 * vanilla's offset on entities that come into view (their first move was relative to where the
		 * entity was last reported to the others). Players keep vanilla tracking.
		 */
		@Opt(name = "Per-Player Positions", desc = "Each watcher's entity updates are relative to what it was sent")
		public Boolean perPlayer = true;

		/**
		 * Past the near radius an entity's updates go to a watcher every Mid Interval ticks, past the mid
		 * radius every Far Interval ticks (never more often than vanilla's own interval), and only when it moved
		 * or turned (or 60 ticks passed). Closer watchers get every vanilla update. Needs Per-Player Positions.
		 */
		@Opt(name = "Distance Tiers", desc = "Far mobs and objects update less often")
		public Boolean tiers = true;

		@Opt(name = "Near Radius", desc = "Blocks: closer entities update at the vanilla rate", min = 8, max = 160)
		public Integer nearRadius = 32;

		@Opt(name = "Mid Radius", desc = "Blocks: entities up to here use Mid Interval", min = 8, max = 256)
		public Integer midRadius = 64;

		@Opt(name = "Mid Interval", desc = "Ticks between updates past the near radius", min = 1, max = 20)
		public Integer midInterval = 6;

		@Opt(name = "Far Interval", desc = "Ticks between updates past the mid radius", min = 1, max = 40)
		public Integer farInterval = 9;

		/**
		 * Announce an arrow a mob shot at the end of the tick, after it was aimed. Vanilla's skeleton spawns
		 * the arrow before setting its velocity, so watchers fly it at the wrong speed and direction for a second
		 * and then see it snap. Arrows shot by players are unchanged.
		 */
		@Opt(name = "Aimed Projectile Spawn", desc = "Send a mob's arrow once it is aimed (vanilla: wrong speed and direction)")
		public Boolean aimedProjectileSpawn = true;

		@Opt(name = "Tracking Stats Log", desc = "Log entity position packets sent per second ([TRACK])")
		public Boolean log = false;
	}

	public static final class Client {
		/**
		 * When the server reports the minecart or boat this player rides every tick (Ridden Vehicle Interval
		 * 1 on a RetroNetwork server), play those positions back one per tick from a short buffer instead of
		 * restarting a 5-tick (boat 7) lerp at every packet, so packets that arrive bunched or late do not
		 * speed the vehicle up and stall it. Falls back to vanilla on a server that reports less often.
		 */
		@Opt(name = "Smooth Ridden Vehicle", desc = "Replay a ridden cart or boat's per-tick positions evenly")
		public Boolean smoothRiddenVehicle = true;

		@Opt(name = "Ridden Vehicle Buffer", desc = "Ticks of positions held back to absorb network jitter", min = 1, max = 6)
		public Integer riddenVehicleBuffer = 3;
	}

	public static int val(Integer v, int def) {
		return v == null || v < 1 ? def : v;
	}
}
