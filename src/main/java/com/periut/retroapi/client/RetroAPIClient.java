package com.periut.retroapi.client;

import com.periut.retroapi.RetroAPI;
import com.periut.retroapi.dimension.DimensionHelper;
import com.periut.retroapi.dimension.DimensionRegistration;
import com.periut.retroapi.dimension.RetroDimensionRegistry;
import com.periut.retroapi.client.dimension.ClientTeleporter;
import com.periut.retroapi.network.RetroAPINetworking;
import com.periut.retroapi.entity.client.EntitySpawnClient;
import com.periut.retroapi.lang.LangLoader;
import com.periut.retroapi.registry.IdAssigner;
import net.fabricmc.loader.api.FabricLoader;
import net.ornithemc.osl.core.api.util.NamespacedIdentifiers;
import com.periut.retroapi.sound.api.RetroWorldSounds;
import com.periut.retroapi.client.sound.SoundSyncClient;
import net.ornithemc.osl.entrypoints.api.client.ClientModInitializer;
import net.ornithemc.osl.lifecycle.api.client.MinecraftClientEvents;
import net.ornithemc.osl.networking.api.client.ClientPlayNetworking;
import com.periut.retroapi.biome.cubic.RetroCubicBiomes;
import com.periut.retroapi.client.model.ModelBlockRenderer;
import com.periut.retroapi.commands.util.NetworkingUtil;
import com.periut.retroapi.config.ConfigNetworking;
import com.periut.retroapi.entrypoint.RetroEntrypoints;
import com.periut.retroapi.gamemode.CreativeSync;
import com.periut.retroapi.gamemode.GameModeNetworking;
import com.periut.retroapi.gamerule.RetroGameRules;
import com.periut.retroapi.gui.RetroGuis;
import com.periut.retroapi.gui.client.ClientGuiOpener;
import com.periut.retroapi.gui.client.RetroGuiHandler;
import com.periut.retroapi.gui.client.RetroGuiRegistry;
import com.periut.retroapi.register.blockentity.BlockEntitySyncCodec;
import com.periut.retroapi.register.blockentity.PendingBlockEntitySync;
import com.periut.retroapi.register.rendertype.RenderType;
import com.periut.retroapi.register.rendertype.RenderTypes;
import com.periut.retroapi.state.RetroStates;
import com.periut.retroapi.storage.RetroBlockData;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.inventory.Inventory;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

public class RetroAPIClient implements ClientModInitializer {
	@Override
	public void initClient() {
		if (com.periut.retroapi.network.JoinTiming.ENABLED) {
			net.ornithemc.osl.networking.api.client.ClientConnectionEvents.PLAY_READY.register(ctx ->
				com.periut.retroapi.network.JoinTiming.mark("client", "osl play ready"));
		}
		if (com.periut.retroapi.network.client.JoinBench.ACTIVE) {
			net.ornithemc.osl.lifecycle.api.client.MinecraftClientEvents.TICK_END.register(
				com.periut.retroapi.network.client.JoinBench::tick);
		}
		boolean hasStationAPI = FabricLoader.getInstance().isModLoaded("stationapi");

		// Referenced only from this client entrypoint, so the dedicated server never loads
		// ClientTeleporter. Registered into the CLIENT slot so that under the integrated server (both
		// entrypoints in one JVM) it does not clobber the server back end.
		DimensionHelper.setClientTeleporter(new ClientTeleporter());

		// The client's container-GUI opener (singleplayer direct-open). Referenced only here.
		RetroGuis.setClientOpener(new ClientGuiOpener());

		// Face parts (covers on other mods' hosts): the crosshair for the part outline.
		com.periut.retroapi.facepart.client.RetroFacePartRenderers.init();

		// The JSON-model renderer behind the built-in retroapi:model render type. The id is
		// registered on both sides (RenderType's static table); the renderer is client-only.
		RenderType.attach(
			RenderTypes.MODEL,
			new ModelBlockRenderer());

		MinecraftClientEvents.READY.register(minecraft -> LangLoader.loadTranslations());
		// Opt-in (default on in dev): apply every mod's pending mixins now, so a broken one is reported at
		// startup instead of crashing when its target class first loads mid-game. See MixinAudit.
		MinecraftClientEvents.READY.register(minecraft -> {
			com.periut.retroapi.util.MixinAudit.runIfEnabled();
			// Items that render differently with osl-items (players) than without it (most dev runs).
			com.periut.retroapi.util.OslParityCheck.runOnce();
		});

		// A sprite registered after the atlas was built (lazily, from a render path or a late init) has a
		// slot but no pixels. Rebuild the atlases on the next tick so it is drawn; RetroTextures logs who
		// registered it late. Without StationAPI only: StationAPI owns its own atlas.
		if (!hasStationAPI) {
			// Composite both atlases while the game loads. Done lazily they were built on the first frame
			// in a world (terrain) and the first item drawn (items), adding to the join hitch.
			MinecraftClientEvents.READY.register(minecraft -> {
				if (minecraft.textureManager != null) {
					long start = System.nanoTime();
					minecraft.textureManager.getTextureId("/terrain.png");
					minecraft.textureManager.getTextureId("/gui/items.png");
					RetroAPI.LOGGER.info("Texture atlases composited at load in {} ms", (System.nanoTime() - start) / 1_000_000L);
				}
			});
			int[] lateRebuilds = {0};
			MinecraftClientEvents.TICK_END.register(minecraft -> {
				if (com.periut.retroapi.register.block.RetroTextures.consumeLateRegistration() && minecraft.textureManager != null) {
					// A mod that registers sprites every frame would otherwise rebuild every tick.
					if (++lateRebuilds[0] > 32) {
						if (lateRebuilds[0] == 33) {
							RetroAPI.LOGGER.error("Textures keep being registered after the atlas was built; no longer "
								+ "rebuilding the atlas for them (see the warnings above for which mod registers them)");
						}
						return;
					}
					int terrainSize = com.periut.retroapi.client.texture.AtlasExpander.terrainAtlasSize;
					minecraft.textureManager.reload();
					// A bigger atlas changes every terrain UV, and chunk display lists baked the old ones.
					if (terrainSize != com.periut.retroapi.client.texture.AtlasExpander.terrainAtlasSize
							&& minecraft.world != null && minecraft.worldRenderer != null) {
						minecraft.worldRenderer.reload();
					}
				}
			});
		}

		// The commands API's client half: the translation resolver, and the listeners for the tree,
		// completions and rich messages a server sends.
		NetworkingUtil.registerClient();

		// Game modes as the server has them (every player's, not just this client's).
		GameModeNetworking.registerClient();

		// A server's world-scoped config values, and whether this player is allowed to change them.
		ConfigNetworking.registerClient();

		// The creative screen's way back to the server. Registered here so the container (common
		// code a dedicated server loads) never names a client-only class itself.
		CreativeSync.Holder.set(new CreativeSync() {
			@Override
			public void give(ItemStack stack) {
				GameModeNetworking.requestCreativeItem(stack);
			}

			@Override
			public void setSlot(int slot, ItemStack stack) {
				GameModeNetworking.setCreativeSlot(slot, stack);
			}
		});

		// Game rules as the server has them: a full set on join, single changes after that.
		ClientPlayNetworking.registerListener(RetroAPINetworking.GAMERULE_CHANNEL, (ctx, buffer) -> {
			int count = buffer.readVarInt();
			Map<String, String> values = new LinkedHashMap<>();
			for (int i = 0; i < count; i++) {
				values.put(buffer.readString(), buffer.readString());
			}
			ctx.ensureOnMainThread();
			if (count == 1) {
				values.forEach(RetroGameRules::applyFromServer);
			} else {
				RetroGameRules.applyFromServer(values);
			}
		});

		if (!hasStationAPI) {
			ClientPlayNetworking.registerListener(RetroAPINetworking.ID_SYNC_CHANNEL, (ctx, buffer) -> {
				// Do NOT use ensureOnMainThread() here: the ID remap must complete synchronously on
				// the network thread before any subsequent packets (inventory, chunk data) are
				// deserialized, or Item.BY_ID / Block.BY_ID lookups NPE for not-yet-remapped ids.
				RetroAPI.LOGGER.debug("Received ID sync packet from server");
				java.util.Set<Integer> moved = new java.util.HashSet<>();
				com.periut.retroapi.network.JoinTiming.timed("client", "id sync applied", () -> moved.addAll(IdAssigner.applyFromNetwork(buffer)));
				dropStaleBlockEntities(ctx.minecraft().world, moved);
			});

			// Align our modded dimension serial ids with the server's so PlayerRespawnPacket dimension
			// ids resolve correctly. Runs on the net thread (no world mutation, just registry serial ids).
			ClientPlayNetworking.registerListener(RetroAPINetworking.DIM_SYNC_CHANNEL, (ctx, buffer) -> {
				int count = buffer.readVarInt();
				for (int i = 0; i < count; i++) {
					String idStr = buffer.readString();
					int serialId = buffer.readVarInt();
					String[] parts = idStr.split(":", 2);
					if (parts.length != 2) continue;
					DimensionRegistration reg = RetroDimensionRegistry.getByIdentifier(
						NamespacedIdentifiers.from(parts[0], parts[1]));
					if (reg != null && reg.getSerialId() != serialId) {
						RetroAPI.LOGGER.debug("Synced dimension {} -> serial id {} (was {})", idStr, serialId, reg.getSerialId());
						reg.setSerialId(serialId);
					}
				}
			});
		}

		// Server-driven container GUI open: look up the registered screen factory and open it with a
		// client-side inventory stand-in; window sync id ties vanilla item-sync packets to the container.
		ClientPlayNetworking.registerListener(RetroAPINetworking.OPEN_GUI_CHANNEL, (ctx, buffer) -> {
			String idStr = buffer.readString();
			int syncId = buffer.readVarInt();
			// Newer servers say what the container belongs to: 1 = a block entity, 2 = an entity.
			int kind = buffer.isReadable() ? buffer.readByte() : 0;
			int[] at = kind == 1 ? new int[] {buffer.readInt(), buffer.readInt(), buffer.readInt()}
				: kind == 2 ? new int[] {buffer.readInt()} : null;
			ctx.ensureOnMainThread();
			RetroGuiHandler handler = RetroGuiRegistry.get(idStr);
			if (handler != null) {
				PlayerEntity player = ctx.minecraft().player;
				Inventory inventory = null;
				if (RetroGuiRegistry.usesTarget(idStr) && ctx.minecraft().world instanceof net.minecraft.world.ClientWorld world) {
					Object target = kind == 1 ? world.getBlockEntity(at[0], at[1], at[2])
						: kind == 2 ? world.getEntity(at[0]) : null;
					if (target instanceof Inventory real) {
						inventory = real;
					}
				}
				com.periut.retroapi.netsync.client.OpenTarget.set(inventory);
				if (inventory == null) {
					inventory = handler.inventoryFactory().create();
				}
				ctx.minecraft().setScreen(handler.screenFactory().create(player, inventory));
				player.currentScreenHandler.syncId = syncId;
			}
		});

		// Bridged particles: the server has no particle packet in b1.7.3, so RetroAPI forwards
		// world.addParticle calls over OSL and replays them in the local world here.
		ClientPlayNetworking.registerListener(RetroAPINetworking.PARTICLE_CHANNEL, (ctx, buffer) -> {
			String name = buffer.readString();
			double x = buffer.readDouble();
			double y = buffer.readDouble();
			double z = buffer.readDouble();
			double vx = buffer.readDouble();
			double vy = buffer.readDouble();
			double vz = buffer.readDouble();
			// Optional trailer: RetroParticleOptions from the server's RetroParticleContext scope.
			com.periut.retroapi.particle.RetroParticleOptions options = com.periut.retroapi.particle.RetroParticleOptions.NONE;
			if (buffer.isReadable() && (buffer.readByte() & 1) != 0) {
				options = com.periut.retroapi.particle.RetroParticleOptions.tint(buffer.readFloat(), buffer.readFloat(), buffer.readFloat());
			}
			com.periut.retroapi.particle.RetroParticleOptions spawnOptions = options;
			ctx.ensureOnMainThread();
			World world = ctx.minecraft().world;
			if (world != null) {
				com.periut.retroapi.particle.RetroParticleContext.run(spawnOptions,
					() -> world.addParticle(name, x, y, z, vx, vy, vz));
			}
		});

		// Modded entity spawns ALWAYS use RetroAPI's OSL path, even under StationAPI: RetroAPI entities
		// implement RetroAPI's spawn interfaces, so the two spawn systems cover disjoint entity sets.
		// Reconstruction resolves the factory by string id, independent of the numeric id-sync above.
		ClientPlayNetworking.registerListener(RetroAPINetworking.ENTITY_SPAWN_CHANNEL,
			EntitySpawnClient::handleEntitySpawn);
		ClientPlayNetworking.registerListener(RetroAPINetworking.ENTITY_SPAWN_MOB_CHANNEL,
			EntitySpawnClient::handleMobSpawn);

		// Single-block flattened-state updates (RetroStates.set on the server): apply the low
		// bits through setBlockMeta and the high bits into the chunk's xmeta, then re-render.
		ClientPlayNetworking.registerListener(RetroAPINetworking.STATE_SYNC_CHANNEL, (ctx, buffer) -> {
			int x = buffer.readInt();
			int y = buffer.readInt();
			int z = buffer.readInt();
			int index = buffer.readVarInt();
			ctx.ensureOnMainThread();
			World world = ctx.minecraft().world;
			if (world != null) {
				RetroStates.applySynced(world, x, y, z, index);
			}
		});

		// Single-position auxiliary data updates (RetroBlockData.set on the server); whole chunks
		// come in on the chunk packet.
		ClientPlayNetworking.registerListener(RetroAPINetworking.BLOCK_DATA_CHANNEL, (ctx, buffer) -> {
			int x = buffer.readInt();
			int y = buffer.readInt();
			int z = buffer.readInt();
			String key = buffer.readString();
			int value = buffer.readInt();
			ctx.ensureOnMainThread();
			World world = ctx.minecraft().world;
			if (world != null) {
				RetroBlockData.applySynced(world, x, y, z, key, value);
			}
		});

		// Cubic (cave) biome cells: a whole chunk's table on chunk send, a single cell on change.
		// Cells arrive keyed by biome ID STRING, because runtime ids are allocated per side.
		ClientPlayNetworking.registerListener(RetroAPINetworking.CUBIC_BIOME_CHANNEL, (ctx, buffer) -> {
			int chunkX = buffer.readInt();
			int chunkZ = buffer.readInt();
			int count = buffer.readShort() & 0xFFFF;
			int[] cellYs = new int[count];
			String[] biomeIds = new String[count];
			for (int i = 0; i < count; i++) {
				cellYs[i] = buffer.readInt();
				biomeIds[i] = buffer.readString();
			}
			ctx.ensureOnMainThread();
			World world = ctx.minecraft().world;
			if (world == null) {
				return;
			}
			for (int i = 0; i < count; i++) {
				RetroCubicBiomes.applySynced(world, chunkX, cellYs[i], chunkZ, biomeIds[i]);
			}
		});

		// Block entity sync: b1.7.3 has no generic block-entity packet, so the server sends a modded
		// block entity's NBT over OSL (ChunkMapBlockEntitySyncMixin on change, and
		// PlayerChunkBlockEntitySyncMixin on chunk send) and we apply it to the client's own copy.
		ClientPlayNetworking.registerListener(RetroAPINetworking.BLOCK_ENTITY_SYNC_CHANNEL, (ctx, buffer) -> {
			int x = buffer.readInt();
			int y = buffer.readInt();
			int z = buffer.readInt();
			byte[] data = buffer.readByteArray();
			ctx.ensureOnMainThread();
			World world = ctx.minecraft().world;
			if (world == null) {
				return;
			}
			BlockEntity blockEntity = world.getBlockEntity(x, y, z);
			if (blockEntity == null) {
				// The chunk has not landed yet, and nothing will send this again: hold it and apply
				// it as soon as the block entity exists.
				PendingBlockEntitySync.stash(x, y, z, data);
				return;
			}
			com.periut.retroapi.netsync.client.OpenTarget.keepingSlots(ctx.minecraft(), blockEntity,
				() -> BlockEntitySyncCodec.decode(blockEntity, data));
			world.setBlocksDirty(x, y, z, x, y, z);
		});

		// State of registered entities, rider controls.
		com.periut.retroapi.netsync.client.EntityStateClient.register();

		// World sounds the server sends explicitly (RetroWorldSounds, ServerWorldSoundMixin). The server
		// never sends a sound to the player whose client predicted it, so it is played as it arrives.
		// On a remote world every PlayerEntity that is not an OtherPlayerEntity is the local player.
		RetroWorldSounds.setLocalPlayerTest(p -> p != null && p.world != null && p.world.isRemote
			&& !(p instanceof net.minecraft.client.network.OtherPlayerEntity));
		ClientPlayNetworking.registerListener(RetroAPINetworking.PLAY_SOUND_CHANNEL, (ctx, buffer) -> {
			String sound = buffer.readString();
			double x = buffer.readDouble();
			double y = buffer.readDouble();
			double z = buffer.readDouble();
			float volume = buffer.readFloat();
			float pitch = buffer.readFloat();
			ctx.ensureOnMainThread();
			World world = ctx.minecraft().world;
			if (world != null) {
				world.playSound(x, y, z, sound, volume, pitch);
			}
		});

		// Keyed sounds: per-tick driver (SoundHooks.tick), packet listeners, singleplayer transport.
		SoundSyncClient.register();

		// The `retroapi-client` entrypoint, last, so everything mods may touch exists.
		RetroEntrypoints.invokeClient();
	}

	/**
	 * After the server's id table: block entities the client made before it (a chunk or a block entity state
	 * can arrive first, and the renderer makes a block entity for any block that has one) were made from this
	 * client's provisional block at that id, so one sits in another mod's block with the wrong class - a
	 * Nuclear Control panel given a force field upgrade's state. Drop each one standing on an id whose block
	 * changed, and ask for its chunk's states again; the next lookup makes the right one.
	 */
	private static void dropStaleBlockEntities(World world, java.util.Set<Integer> movedBlockIds) {
		if (world == null || movedBlockIds.isEmpty()) {
			return;
		}
		java.util.Set<Long> chunks = new java.util.HashSet<>();
		for (BlockEntity be : new java.util.ArrayList<>(world.blockEntities)) {
			if (be.isRemoved() || !movedBlockIds.contains(world.getBlockId(be.x, be.y, be.z))) {
				continue;
			}
			world.removeBlockEntity(be.x, be.y, be.z);
			be.markRemoved();
			world.setBlocksDirty(be.x, be.y, be.z, be.x, be.y, be.z);
			if (chunks.add((long) (be.x >> 4) << 32 | (be.z >> 4) & 0xFFFFFFFFL)) {
				com.periut.retroapi.register.blockentity.BlockEntitySyncRequest.request(be.x >> 4, be.z >> 4);
			}
		}
		if (!chunks.isEmpty()) {
			RetroAPI.LOGGER.info("Id sync: dropped block entities made before it in {} chunk(s)", chunks.size());
		}
	}
}
