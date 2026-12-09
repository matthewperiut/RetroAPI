package com.periut.retroapi.stationapi;

import com.periut.retroapi.storage.RetroBlockData;
import com.periut.retroapi.tag.RetroMining;
import net.mine_diver.unsafeevents.listener.EventListener;
import net.minecraft.block.Block;
import com.periut.retroapi.dimension.DimensionRegistration;
import com.periut.retroapi.dimension.RetroDimensionRegistry;
import net.modificationstation.stationapi.api.event.registry.DimensionRegistryEvent;
import net.modificationstation.stationapi.api.event.world.BlockSetEvent;
import net.modificationstation.stationapi.api.registry.DimensionContainer;
import net.modificationstation.stationapi.api.util.Identifier;
import net.modificationstation.stationapi.api.event.entity.player.IsPlayerUsingEffectiveToolEvent;
import net.modificationstation.stationapi.api.event.entity.player.PlayerStrengthOnBlockEvent;
import net.modificationstation.stationapi.api.event.achievement.AchievementRegisterEvent;
import net.modificationstation.stationapi.api.mod.entrypoint.Entrypoint;
import net.modificationstation.stationapi.api.mod.entrypoint.EventBusPolicy;
import net.modificationstation.stationapi.api.util.Namespace;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import com.periut.retroapi.achievement.event.AchievementRegistrationCallback;

/**
 * StationAPI event bus entrypoint - handles block tool/harvest overrides, achievements and dimensions.
 * Only loaded when StationAPI is present. Runs on both sides, so it must not name client classes: a client
 * event type in a listener's signature is resolved when the bus scans this class, and a dedicated server
 * then dies in preLaunch. The client listeners are in {@link StationAPIClientRegistryForwarder}.
 */
@Entrypoint(eventBus = @EventBusPolicy(registerInstance = true))
public class StationAPIRegistryForwarder {
	private static final Logger LOGGER = LogManager.getLogger("RetroAPI/StationAPI");

	@Entrypoint.Namespace
	public Namespace namespace = Namespace.of("retroapi");

	@Entrypoint.Logger
	public Logger logger = LOGGER;

	/** Set once RetroAPI's achievement event has been passed on; the StationAPI one can fire again. */
	private static boolean achievementsForwarded;

	/**
	 * Fires RetroAPI's own {@code AchievementRegistrationCallback} from StationAPI's achievement event.
	 *
	 * <p>Without StationAPI, {@code RetroAPI.init} runs that callback itself. With it, RetroAPI does not
	 * fire its block, item or achievement events, so this is what lets mods registering achievements
	 * through RetroAPI's API still register them: StationAPI decides WHEN, RetroAPI's API decides what.
	 *
	 * <p>Latched, because StationAPI's event is dispatched from a resource-reload path that can run more
	 * than once, and registering the same achievement twice would allocate it a second id.
	 */
	@EventListener
	public void registerAchievements(AchievementRegisterEvent event) {
		if (achievementsForwarded) return;
		achievementsForwarded = true;
		AchievementRegistrationCallback.fire();
	}

	/**
	 * Forward every RetroAPI-registered dimension into StationAPI's {@code DimensionRegistry} so StationAPI
	 * creates its world and resolves it by identifier - required for RetroAPI portals to teleport through
	 * StationAPI (see {@link com.periut.retroapi.compat.StationPortalBridge}) and for the dimension to exist
	 * at all under StationAPI (RetroAPI's own side-mapped world creation is disabled there). Mirrors
	 * StationAPI's own {@code VanillaDimensionFixImpl}; RetroAPI's serial id is reused so the {@code DIM<n>}
	 * folder stays consistent. Vanilla dimension ids (-1/0/1) are skipped - StationAPI owns those.
	 */
	@EventListener
	public void registerDimensions(DimensionRegistryEvent event) {
		for (DimensionRegistration reg : RetroDimensionRegistry.getAll()) {
			if (RetroDimensionRegistry.isVanillaId(reg.getSerialId())) continue;
			Identifier id = Identifier.of(reg.getId().toString());
			if (event.registry.containsId(id)) continue;
			event.registry.register(id, reg.getSerialId(), new DimensionContainer<>(reg.getFactory()));
			LOGGER.debug("Forwarded RetroAPI dimension {} (serial {}) into StationAPI DimensionRegistry", id, reg.getSerialId());
		}
	}

	@EventListener
	public void onIsPlayerUsingEffectiveTool(IsPlayerUsingEffectiveToolEvent event) {
		Boolean harvests = RetroMining.canHarvest(event.player, event.blockState.getBlock());
		if (harvests == null) return;
		boolean result = harvests;
		event.resultProvider = () -> result;
	}

	/**
	 * Drops a position's {@link com.periut.retroapi.storage.RetroBlockData} when the block there changes.
	 *
	 * <p>RetroAPI does this from {@code Chunk.setBlock}, which StationAPI's {@code FlattenedChunk} does not
	 * go through - it announces writes here instead. Without this the data outlives the block it described.
	 *
	 * <p>The event is posted before the write, which is what the check needs: the id it compares against is
	 * the one still standing.
	 */
	@EventListener
	public void onBlockSet(BlockSetEvent event) {
		if (event.chunk == null || event.blockState == null) {
			return;
		}
		RetroBlockData.onBlockChanged(event.chunk, event.x & 15, event.y, event.z & 15,
			event.blockState.getBlock().id);
	}

	@EventListener
	public void onPlayerStrengthOnBlock(PlayerStrengthOnBlockEvent event) {
		Block block = event.blockState.getBlock();
		PlayerStrengthOnBlockEvent.ResultProvider inner = event.resultProvider;
		event.resultProvider = () -> RetroMining.breakingSpeed(event.player, block, inner.getAsFloat());
	}

}
