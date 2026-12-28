package com.periut.retroapi.network;

import net.ornithemc.osl.core.api.util.NamespacedIdentifier;
import net.ornithemc.osl.networking.api.ChannelIdentifiers;
import net.ornithemc.osl.networking.api.ChannelRegistry;

import java.util.HashSet;
import java.util.Set;

public class RetroAPINetworking {
	public static final NamespacedIdentifier ID_SYNC_CHANNEL =
		ChannelRegistry.register(ChannelIdentifiers.from("retroapi", "id_sync"), true, false);
	public static final NamespacedIdentifier CHUNK_EXTENDED_CHANNEL =
		ChannelRegistry.register(ChannelIdentifiers.from("retroapi", "chunk_ext"), true, false);

	// Entity spawn channels (server -> client). Modded entities are spawned via these instead of vanilla
	// spawn packets; living vs non-living use separate channels to mirror StationAPI's split cleanly.
	public static final NamespacedIdentifier ENTITY_SPAWN_CHANNEL =
		ChannelRegistry.register(ChannelIdentifiers.from("retroapi", "entity_spawn"), true, false);
	public static final NamespacedIdentifier ENTITY_SPAWN_MOB_CHANNEL =
		ChannelRegistry.register(ChannelIdentifiers.from("retroapi", "entity_spawn_mob"), true, false);

	// State of registered entities (server -> client): entity id, then StateMessage bytes. Everything right after
	// the spawn, then what changed. See com.periut.retroapi.netsync.
	public static final NamespacedIdentifier ENTITY_STATE_CHANNEL =
		ChannelRegistry.register(ChannelIdentifiers.from("retroapi", "entity_state"), true, false);

	// A rider's controls (client -> server): jumping, sideways, forward, while on a registered entity.
	public static final NamespacedIdentifier RIDER_INPUT_CHANNEL =
		ChannelRegistry.register(ChannelIdentifiers.from("retroapi", "rider_input"), false, true);

	// Dimension id sync (server -> client): a table of modded dimension identifier -> serial id, sent at
	// join so the client aligns its serial ids with the server's (each side assigns from its own
	// id_map.dat). Needed so PlayerRespawnPacket byte dimension ids resolve to the right dimension.
	public static final NamespacedIdentifier DIM_SYNC_CHANNEL =
		ChannelRegistry.register(ChannelIdentifiers.from("retroapi", "dim_sync"), true, false);

	// Container GUI open (server -> client): handler id string + window sync id. The client looks up
	// the screen factory in RetroGuiRegistry and opens it; vanilla window-item packets do the rest.
	public static final NamespacedIdentifier OPEN_GUI_CHANNEL =
		ChannelRegistry.register(ChannelIdentifiers.from("retroapi", "open_gui"), true, false);

	// Single-block state sync (server -> client): x, y, z, flattened state index. Chunk-level
	// state data rides the chunk packet; this covers post-load single-block changes
	// (RetroStates.set). Stays enabled in StationAPI mode (no overlap with the disabled
	// network mixins, which only cover id/chunk packets).
	public static final NamespacedIdentifier STATE_SYNC_CHANNEL =
		ChannelRegistry.register(ChannelIdentifiers.from("retroapi", "state_sync"), true, false);

	// Auxiliary per-position data (server -> client): x, y, z, data-type key, value. Whole-chunk data
	// rides the chunk packet (WorldChunkPacketMixin); this covers post-load single-position changes
	// (RetroBlockData.set), and is sent only to players whose view can contain the position.
	public static final NamespacedIdentifier BLOCK_DATA_CHANNEL =
		ChannelRegistry.register(ChannelIdentifiers.from("retroapi", "block_data"), true, false);

	// Cubic (cave) biome cells (server -> client): chunkX, chunkZ, count, then per cell a cellY and the
	// biome's id STRING. Its own channel rather than a chunk-packet section because
	// WorldChunkPacketMixin is disabled under StationAPI. Ids are strings because each side allocates
	// runtime ids from its own registration order.
	public static final NamespacedIdentifier CUBIC_BIOME_CHANNEL =
		ChannelRegistry.register(ChannelIdentifiers.from("retroapi", "cubic_biome"), true, false);

	// Block entity sync (server -> client): x, y, z, then the block entity's sync NBT (b1.7.3 has no
	// generic block-entity packet). Sent on chunk send and on every setBlockDirty for block entities
	// that implement RetroSyncedBlockEntity. See RetroBlockEntities.sync.
	// Also client -> server, as a two-int chunk position: "I have this chunk now, what is in it?".
	// Volunteering the state as the chunk goes out is not enough - at join the client's channels are
	// not up yet and OSL discards the send, and later it can beat the chunk it describes.
	public static final NamespacedIdentifier BLOCK_ENTITY_SYNC_CHANNEL =
		ChannelRegistry.register(ChannelIdentifiers.from("retroapi", "block_entity_sync"), true, true);

	// Game rules (server -> client): a count, then that many key/value pairs. Sent in full on join and
	// as a single pair when one changes. A client needs its own copy because some rules are decided
	// client-side before the server ever sees the move (sprinting, swimming, the death screen).
	public static final NamespacedIdentifier GAMERULE_CHANNEL =
		ChannelRegistry.register(ChannelIdentifiers.from("retroapi", "gamerules"), true, false);

	// Mod configs, both ways (see com.periut.retroapi.config.ConfigSync). Server -> client: whether this
	// player may edit the server's settings, then every Scope.WORLD option as a key/value pair, sent on
	// join and again whenever an operator changes one. Client -> server: one key/value pair, an
	// operator's edit, which the server re-checks against its own op list before applying.
	public static final NamespacedIdentifier CONFIG_CHANNEL =
		ChannelRegistry.register(ChannelIdentifiers.from("retroapi", "config"), true, true);

	// Game modes (server -> client): a count, then that many player-name/mode-id pairs. Every client is
	// told about every player because rendering a spectator as invisible is a decision each client makes
	// about somebody else.
	public static final NamespacedIdentifier GAMEMODE_CHANNEL =
		ChannelRegistry.register(ChannelIdentifiers.from("retroapi", "gamemode"), true, false);

	// Creative flight, both ways. Client -> server: a toggle request (the jump double-tap is only
	// visible client-side); the server checks the player's mode before agreeing. Server -> client: a
	// boolean saying whether that player is now flying, sent after a toggle and on join.
	public static final NamespacedIdentifier FLIGHT_CHANNEL =
		ChannelRegistry.register(ChannelIdentifiers.from("retroapi", "flight"), true, true);

	// Creative inventory pick (client -> server): item id, damage and count. The server checks the
	// player is actually in creative before handing anything over - a client may not simply assert it.
	public static final NamespacedIdentifier CREATIVE_GIVE_CHANNEL =
		ChannelRegistry.register(ChannelIdentifiers.from("retroapi", "creative_give"), false, true);

	// Command block edits (client -> server): position, command, mode, conditional, always-active and
	// track-output. Modern's ServerboundSetCommandBlockPacket, and re-checked the same way: the server
	// confirms the sender may use game-master blocks before believing any of it.
	public static final NamespacedIdentifier COMMAND_BLOCK_CHANNEL =
		ChannelRegistry.register(ChannelIdentifiers.from("retroapi", "command_block"), false, true);

	// World sound bridge (server -> client): b1.7.3 has NO sound packet (vanilla's
	// ServerWorldEventListener.playSound is empty), so world.playSound on a dedicated server reaches
	// nobody. Only sounds sent explicitly (RetroWorldSounds / relay scopes, see docs/world_sounds.md) use
	// this: sound id + position + volume/pitch to the players in hearing range except the excluded one.
	public static final NamespacedIdentifier PLAY_SOUND_CHANNEL =
		ChannelRegistry.register(ChannelIdentifiers.from("retroapi", "play_sound"), true, false);

	// World particle bridge (server -> client): same as sounds (no particle packet in b1.7.3). Sends
	// name + position + velocity to players in range; the client replays it through its own world,
	// which routes registered names to RetroAPI particle factories.
	public static final NamespacedIdentifier PARTICLE_CHANNEL =
		ChannelRegistry.register(ChannelIdentifiers.from("retroapi", "particle"), true, false);

	// Keyed sounds (server -> client), see com.periut.retroapi.sound.sync and docs/sound_api_ext.md. One
	// channel per packet type; bodies are SoundSyncCodec bytes. SYNC is the full per-player state, sent
	// at PLAY_READY; the others are dropped (never queued) for a player who is not play-ready yet.
	public static final NamespacedIdentifier SOUND_START_CHANNEL =
		ChannelRegistry.register(ChannelIdentifiers.from("retroapi", "sound_start"), true, false);
	public static final NamespacedIdentifier SOUND_UPDATE_CHANNEL =
		ChannelRegistry.register(ChannelIdentifiers.from("retroapi", "sound_update"), true, false);
	public static final NamespacedIdentifier SOUND_STOP_CHANNEL =
		ChannelRegistry.register(ChannelIdentifiers.from("retroapi", "sound_stop"), true, false);
	public static final NamespacedIdentifier SOUND_SYNC_CHANNEL =
		ChannelRegistry.register(ChannelIdentifiers.from("retroapi", "sound_sync"), true, false);

	/**
	 * Server -> client channels about a block or chunk the client must have first. {@code BlockPayloadOrderMixin} puts
	 * their payloads in the connection's world-packet queue, behind the block changes and chunk data sent before them;
	 * the ordinary queue overtakes that one. Filled during init.
	 */
	public static final Set<NamespacedIdentifier> BEHIND_BLOCKS =
		new HashSet<>(Set.of(STATE_SYNC_CHANNEL, BLOCK_DATA_CHANNEL, BLOCK_ENTITY_SYNC_CHANNEL));

	/** Channel for a {@code SoundSyncCodec} packet type (START, UPDATE, STOP, SYNC). */
	public static NamespacedIdentifier soundChannel(int type) {
		return switch (type) {
			case 0 -> SOUND_START_CHANNEL;
			case 1 -> SOUND_UPDATE_CHANNEL;
			case 2 -> SOUND_STOP_CHANNEL;
			case 3 -> SOUND_SYNC_CHANNEL;
			default -> throw new IllegalArgumentException("sound packet type " + type);
		};
	}
}
