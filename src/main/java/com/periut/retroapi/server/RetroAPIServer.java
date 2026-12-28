package com.periut.retroapi.server;

import com.periut.retroapi.RetroAPI;
import com.periut.retroapi.commandblock.CommandBlockMode;
import com.periut.retroapi.commandblock.CommandBlockNetworking;
import com.periut.retroapi.commands.network.ServerCommandNetworking;
import com.periut.retroapi.commands.util.ServerUtil;
import com.periut.retroapi.component.ComponentWire;
import com.periut.retroapi.config.ConfigSyncServer;
import com.periut.retroapi.dimension.DimensionHelper;
import com.periut.retroapi.dimension.DimensionRegistration;
import com.periut.retroapi.dimension.RetroDimensionRegistry;
import com.periut.retroapi.dimension.server.ServerTeleporter;
import com.periut.retroapi.entity.EntitySpawnCodec;
import com.periut.retroapi.entrypoint.RetroEntrypoints;
import com.periut.retroapi.gamemode.CreativeGive;
import com.periut.retroapi.gamemode.GameModeNetworking;
import com.periut.retroapi.gamemode.GameModeSync;
import com.periut.retroapi.gamemode.RetroGameModes;
import com.periut.retroapi.gamerule.GameRuleSync;
import com.periut.retroapi.gui.RetroGuis;
import com.periut.retroapi.gui.server.ServerGuiOpener;
import com.periut.retroapi.netsync.server.BlockEntityAutoSyncServer;
import com.periut.retroapi.netsync.server.RiderInputServer;
import com.periut.retroapi.network.RetroAPINetworking;
import com.periut.retroapi.register.blockentity.BlockEntitySyncServer;
import com.periut.retroapi.registry.BlockRegistration;
import com.periut.retroapi.registry.ItemRegistration;
import com.periut.retroapi.registry.RetroRegistry;
import com.periut.retroapi.sound.sync.server.SoundSyncServer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.ornithemc.osl.entrypoints.api.server.ServerModInitializer;
import net.ornithemc.osl.networking.api.server.ServerConnectionEvents;
import net.ornithemc.osl.networking.api.server.ServerPlayNetworking;
import net.minecraft.entity.player.ServerPlayerEntity;

public class RetroAPIServer implements ServerModInitializer {
	/**
	 * Which number is which content here. Sent right behind the login packet, ahead of the inventory, the chunks and
	 * everything else that names a number: a client still holding its provisional ids crashes on a number it has
	 * nothing under, and makes block entities of the wrong class (another mod's facing -1 landing in a Nuclear Control
	 * panel). Unchecked, because the channel handshake is still to come; the login says that RetroAPI is there.
	 */
	public static void sendIds(ServerPlayerEntity player) {
		if (FabricLoader.getInstance().isModLoaded("stationapi")) return; // assigns and syncs its own

		com.periut.retroapi.network.JoinTiming.mark(player.name, "id sync send");
		ServerPlayNetworking.sendNoCheck(player, RetroAPINetworking.ID_SYNC_CHANNEL, buffer -> {
			buffer.writeVarInt(RetroRegistry.getBlocks().size());
			for (BlockRegistration reg : RetroRegistry.getBlocks()) {
				buffer.writeString(reg.getId().toString());
				buffer.writeVarInt(reg.getBlock().id);
			}

			buffer.writeVarInt(RetroRegistry.getItems().size());
			for (ItemRegistration reg : RetroRegistry.getItems()) {
				buffer.writeString(reg.getId().toString());
				buffer.writeVarInt(reg.getItem().id);
			}
		});

		ServerPlayNetworking.sendNoCheck(player, RetroAPINetworking.DIM_SYNC_CHANNEL, buffer -> {
			buffer.writeVarInt(RetroDimensionRegistry.getAll().size());
			for (DimensionRegistration reg : RetroDimensionRegistry.getAll()) {
				buffer.writeString(reg.getId().toString());
				buffer.writeVarInt(reg.getSerialId());
			}
		});
	}

	@Override
	public void initServer() {
		// The server's dimension teleport back end. Referenced only here (server entrypoint), so the
		// client never loads ServerTeleporter or its server-only class refs.
		DimensionHelper.setServerTeleporter(new ServerTeleporter());

		// Opt-in (default on in dev): apply every mod's pending mixins once the server is up. See MixinAudit.
		net.ornithemc.osl.lifecycle.api.server.MinecraftServerEvents.READY.register(server -> {
			com.periut.retroapi.util.MixinAudit.runIfEnabled();
			// Items that render differently with osl-items (players) than without it (most dev runs).
			com.periut.retroapi.util.OslParityCheck.runOnce();
		});

		// The server's container-GUI opener (window sync id + open_gui packet). Referenced only here.
		RetroGuis.setServerOpener(new ServerGuiOpener());

		// -Dretroapi.joinLog: where the join hooks start, and (registered once every mod's init has run)
		// where they end.
		if (com.periut.retroapi.network.JoinTiming.ENABLED) {
			ServerConnectionEvents.PLAY_READY.register(ctx ->
				com.periut.retroapi.network.JoinTiming.mark(ctx.player().name, "osl play ready: join hooks start"));
			net.ornithemc.osl.lifecycle.api.server.MinecraftServerEvents.START.register(server ->
				ServerConnectionEvents.PLAY_READY.register(ctx ->
					com.periut.retroapi.network.JoinTiming.mark(ctx.player().name, "join hooks done")));
		}

		// Game rules are the server's to decide; a client needs the values because some of them
		// (sprinting, swimming, the death screen) are acted on before the server ever sees the move.
		ServerConnectionEvents.PLAY_READY.register(ctx ->
			GameRuleSync.sendAll(ctx.player()));

		// Game modes: every client is told about every player, because whether to draw somebody is a
		// decision each client makes about somebody else.
		ServerConnectionEvents.PLAY_READY.register(ctx ->
			GameModeSync.sendAll(ctx.player()));

		// Every mod's world-scoped config options, plus whether this player may change them. A client
		// that is told nothing assumes the server runs none and puts them all back to their defaults,
		// so this has to reach even a player whose mods register no world options at all.
		ServerConnectionEvents.PLAY_READY.register(ctx ->
			ConfigSyncServer.sendAll(ctx.player()));
		ConfigSyncServer.registerServer();

		// Keyed sounds: OSL transport, full per-player SYNC at PLAY_READY, forget on disconnect.
		SoundSyncServer.register();

		// Synced block entities within sight, and the command tree, resent HERE rather than trusted to
		// the join itself: both are first sent while the player is still logging in, and OSL drops -
		// not queues - a send to a player whose channel handshake has not finished.
		ServerConnectionEvents.PLAY_READY.register(ctx -> {
			ServerPlayerEntity player = ctx.player();
			BlockEntitySyncServer.sendNearby(player);
			ServerCommandNetworking.sendTree(player);
			ServerUtil.informPlayerOpStatus(player.name);
		});

		// "I have this chunk now, what is in it?" - the client asks as each chunk lands, which is the one
		// moment it is certainly ready to receive and certainly holds the chunk being described.
		ServerPlayNetworking.registerListener(RetroAPINetworking.BLOCK_ENTITY_SYNC_CHANNEL, (context, buffer) -> {
			int chunkX = buffer.readInt();
			int chunkZ = buffer.readInt();
			context.ensureOnMainThread();
			BlockEntitySyncServer.sendChunk(context.player(), chunkX, chunkZ);
		});

		// The two things a client may ask for. Both are re-checked here against the player's actual
		// mode - a client that says it is in creative is not evidence that it is.
		ServerPlayNetworking.registerListener(RetroAPINetworking.FLIGHT_CHANNEL, (context, buffer) -> {
			buffer.readBoolean();
			// A current client sends the state it decided on, numbered; an older one only "toggle".
			final boolean explicit = buffer.isReadable();
			final int seq = explicit ? buffer.readVarInt() : 0;
			final boolean flying = explicit && buffer.readBoolean();
			context.ensureOnMainThread();
			if (explicit) {
				GameModeSync.onClientFlight(context.player(), seq, flying);
				return;
			}
			RetroGameModes.toggleFlying(context.player().name);
			// Answer with what the server decided: the client asked, and it is the client's own
			// movement code that has to act on it.
			GameModeSync.sendFlight(context.player());
		});

		ServerPlayNetworking.registerListener(RetroAPINetworking.COMMAND_BLOCK_CHANNEL, (context, buffer) -> {
			int x = buffer.readInt();
			int y = buffer.readInt();
			int z = buffer.readInt();
			String command = buffer.readString();
			int mode = buffer.readVarInt();
			boolean conditional = buffer.readBoolean();
			boolean automatic = buffer.readBoolean();
			boolean trackOutput = buffer.readBoolean();
			context.ensureOnMainThread();
			CommandBlockNetworking.apply(context.player().world, context.player(),
				x, y, z, command,
				CommandBlockMode.values()[
					Math.max(0, Math.min(CommandBlockMode.values().length - 1, mode))],
				conditional, automatic, trackOutput);
		});

		ServerPlayNetworking.registerListener(RetroAPINetworking.CREATIVE_GIVE_CHANNEL, (context, buffer) -> {
			int kind = buffer.readVarInt();
			if (kind == GameModeNetworking.SET_SLOT) {
				int slot = buffer.readVarInt();
				int itemId = buffer.readVarInt();
				int damage = buffer.readVarInt();
				int count = buffer.readVarInt();
				// The stack's components, sent after the stack by clients that know to.
				NbtCompound components = buffer.isReadable() ? buffer.readNbtCompound() : null;
				context.ensureOnMainThread();
				ItemStack stack = count <= 0 || itemId <= 0 ? null : new ItemStack(itemId, count, damage);
				ComponentWire.applyBlob(stack, components);
				CreativeGive.setSlot(context.player(), slot, stack);
				return;
			}

			int itemId = buffer.readVarInt();
			int damage = buffer.readVarInt();
			int count = buffer.readVarInt();
			context.ensureOnMainThread();
			CreativeGive.give(context.player(),
				new ItemStack(itemId, count, damage));
		});

		// Flush entity spawn packets the tracker tried to send before this player's OSL channel
		// handshake completed: OSL SILENTLY DROPS sends to not-yet-ready players and the tracker never
		// re-sends, so without this every pre-existing modded entity is invisible to a joining client.
		// Registered AFTER the id-sync listener so the client applies ID mappings before any spawn
		// payloads, and unconditionally: the entity spawn path stays active under StationAPI too.
		ServerConnectionEvents.PLAY_READY.register(ctx ->
			EntitySpawnCodec.flushPending(ctx.player()));

		// Automatic sync: rider controls coming in, and changes in auto-synced block entities going out.
		RiderInputServer.register();
		net.ornithemc.osl.lifecycle.api.server.MinecraftServerEvents.TICK_END.register(BlockEntityAutoSyncServer::tick);

		// The `retroapi-server` entrypoint: mods' dedicated-server-only setup, after the server
		// platform above is in place. Never runs in singleplayer (b1.7.3 has no integrated server).
		RetroEntrypoints.invokeServer();
	}
}
