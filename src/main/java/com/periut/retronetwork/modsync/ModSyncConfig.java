package com.periut.retronetwork.modsync;

import com.periut.retroapi.config.Cat;
import com.periut.retroapi.config.Opt;
import com.periut.retroapi.config.Scope;

/**
 * How a dedicated server sends mod block entity state ({@code RetroSyncedBlockEntity}), under
 * Options &gt; Configs... &gt; RetroTweaks &gt; Networking &gt; Mod Packets, saved to {@code config/retrotweaks.json}.
 * Clients without the {@code retronetwork:be_batch} channel get the usual {@code retroapi:block_entity_sync} payloads.
 */
public final class ModSyncConfig {

	private ModSyncConfig() {}

	public static final Server SERVER = new Server();

	/** Read only by a dedicated server. */
	public static final class Server {
		/**
		 * Collect every {@code RetroBlockEntities.sync} of a tick and send each block entity once, after the
		 * tick's block changes, to the players watching its chunk. Off: every sync marks the block dirty,
		 * which also resends the block and, from 10 changes in one chunk in a tick, a whole chunk region.
		 */
		@Opt(name = "Coalesce Block Entity Sync", desc = "One update per block entity per tick, no block resend")
		public Boolean coalesce = true;

		/** Skip a block entity whose encoded state is byte-identical to what its watchers were last sent. */
		@Opt(name = "Skip Unchanged Sync", desc = "Do not resend a block entity state clients already have")
		public Boolean skipUnchanged = true;

		/**
		 * To clients that support it: one packet per tick with every block entity state, and only the changed
		 * top-level tags of one whose watchers have its previous state. Needs Coalesce.
		 */
		@Opt(name = "Batch and Delta Sync", desc = "One packet per tick per player, only changed fields")
		public Boolean batch = true;

		/**
		 * Deflate each batch packet, to clients that support it. A wire network or tube line changing is many
		 * near-identical records (positions in a row, the same tag names), which compress several times over.
		 */
		@Opt(name = "Compress Batches", desc = "Deflate batched block entity updates")
		public Boolean compress = true;

		/**
		 * When vanilla resends a chunk region (10+ changed blocks in a chunk in a tick, often only light from a
		 * lamp), send its block entities through this queue instead of all of them again in full: only those
		 * whose state changed go out, batched and as deltas. Needs Coalesce.
		 */
		@Opt(name = "Coalesce Region Resends", desc = "A chunk region resend does not resend unchanged block entities")
		public Boolean regionResends = true;

		/**
		 * Send a changed block entity to a watcher at most every {@link #midInterval} ticks when it is
		 * further than {@link #nearRadius} blocks from them, every {@link #farInterval} past {@link #midRadius};
		 * always its latest state. A watcher who comes within the near radius, or opens a screen, gets what was
		 * held back that tick. Needs Coalesce.
		 */
		@Opt(name = "Distance Tiers", desc = "Far machines update less often, latest state")
		public Boolean tiers = true;

		@Opt(name = "Near Radius", desc = "Blocks: closer machines update every tick", min = 4, max = 160)
		public Integer nearRadius = 32;

		@Opt(name = "Mid Radius", desc = "Blocks: machines up to here use Mid Interval", min = 4, max = 256)
		public Integer midRadius = 64;

		@Opt(name = "Mid Interval", desc = "Ticks between updates past the near radius", min = 1, max = 20)
		public Integer midInterval = 4;

		@Opt(name = "Far Interval", desc = "Ticks between updates past the mid radius", min = 1, max = 60)
		public Integer farInterval = 15;

		/**
		 * BuildCraft pipe items: an item a watcher has not been told about is always sent; corrections for one
		 * it already simulates go out past the near radius at most every {@link #pipeMidInterval} ticks, past
		 * the mid radius every {@link #pipeFarInterval}.
		 */
		@Opt(name = "Pipe Item Tiers", desc = "Fewer pipe item corrections to far players")
		public Boolean pipeItemTiers = true;

		@Opt(name = "Pipe Mid Interval", desc = "Ticks between an item's mid-range corrections", min = 1, max = 200)
		public Integer pipeMidInterval = 40;

		@Opt(name = "Pipe Far Interval", desc = "Ticks between an item's far corrections", min = 1, max = 400)
		public Integer pipeFarInterval = 120;
	}
}
