package com.periut.retroapi;

import com.periut.retroapi.register.block.event.BlockRegistrationCallback;
import com.periut.retroapi.register.item.event.ItemRegistrationCallback;
import com.periut.retroapi.entity.event.EntityRegistrationCallback;
import com.periut.retroapi.dimension.event.DimensionRegistrationCallback;
import com.periut.retroapi.biome.event.BiomeRegistrationCallback;
import com.periut.retroapi.register.recipe.RetroRecipes;
import com.periut.retroapi.register.recipe.event.RecipeRegistrationCallback;
import com.periut.retroapi.achievement.event.AchievementRegistrationCallback;
import com.periut.retroapi.commandblock.CommandBlocks;
import com.periut.retroapi.commands.RetroCommands;
import com.periut.retroapi.compat.StationBridges;
import com.periut.retroapi.dimension.RetroDimensionRegistry;
import com.periut.retroapi.entity.spawnegg.RetroSpawnEggs;
import com.periut.retroapi.entity.spawnegg.SpawnEggs;
import com.periut.retroapi.entrypoint.RetroEntrypoints;
import com.periut.retroapi.itemgroup.AutoItemGroups;
import com.periut.retroapi.itemgroup.VanillaItemGroups;
import com.periut.retroapi.lang.LangLoader;
import com.periut.retroapi.registry.RetroRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.Block;
import net.ornithemc.osl.entrypoints.api.ModInitializer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import com.periut.retroapi.compat.OslRegistration;

public class RetroAPI implements ModInitializer {
	public static final Logger LOGGER = LogManager.getLogger("RetroAPI");

	public static boolean isBlock(int id) {
		return id >= 0 && id < Block.BLOCKS.length && Block.BLOCKS[id] != null;
	}

	@Override
	public void init() {
		boolean hasStationAPI = FabricLoader.getInstance().isModLoaded("stationapi");

		// Make Block the entry point of vanilla's order-sensitive Block<->Item<->Stats<->CraftingRecipeManager
		// static-init cycle by forcing Block.<clinit> now (referencing Block.BLOCKS), before achievement and
		// recipe registration. Otherwise CraftingRecipeManager can become the cycle's entry point while
		// Block/Item are uninitialized, and getInstance() is read mid-<clinit> (null) -> NPE.
		// NOTE: do NOT add a "defensive" call to CraftingRecipeManager.getInstance() here - it forces its
		// <clinit> at the wrong time and reintroduces the crash from the other direction.
		LOGGER.debug("RetroAPI initializing ({} block slots)", Block.BLOCKS.length);

		// Register the item-energy component before any save loads, or a stack's stored energy is dropped
		// as an unknown component when it is read back.
		com.periut.retroapi.energy.EnergyItem.bootstrap();

		// Fluids: the retroapi:fluid item component must exist before any save is read, and the vanilla
		// buckets get their FluidItem handlers. Both worlds (StationAPI or not).
		com.periut.retroapi.fluid.FluidItems.bootstrap();

		if (!hasStationAPI) {
			// NOTE: the beta-accurate default vanilla mineable/needs_<tier>_tool membership is registered
			// LAZILY on first tag query (RetroTags.ensureVanillaDefaults), not here, so it can't lose a
			// race with a consumer mod that queries tags from its own init before RetroAPI's runs.

			// Load mod lang files BEFORE any registration callbacks fire: vanilla Achievement
			// translates its name/description EAGERLY in its constructor, so one constructed before
			// the lang is loaded keeps the raw "achievement.<key>" string forever. Env-safe
			// (TranslationStorage is a common class). Default-name injection for unnamed
			// blocks/items stays in the client entrypoint (it needs the registries populated).
			LangLoader.loadModLangFiles();

			// Creative tabs BEFORE the entrypoint: a mod's init is where it would call
			// RetroItemGroups.modifyEntries(VanillaItemGroups.INGREDIENTS, ...), which silently does
			// nothing if the group does not exist yet.
			VanillaItemGroups.ensureRegistered();

			// The `retroapi` entrypoint: mods register their content here, in an order RetroAPI
			// guarantees (platform ready, before the registration events, before recipes are sorted,
			// before any world assigns ids). See RetroModInitializer for why `init` is not enough.
			RetroEntrypoints.invokeCommon();

			// Fire registration events so mods can register their blocks/items
			BlockRegistrationCallback.EVENT.invoker().run();
			ItemRegistrationCallback.EVENT.invoker().run();
			// Achievements register AFTER blocks/items so icons can reference registered content.
			AchievementRegistrationCallback.fire();

			// Fire recipe registration. Calling RetroRecipes lazily constructs (and registers
			// all vanilla recipes for) CraftingRecipeManager, so our recipes land after vanilla.
			// Re-sort afterwards so shaped recipes correctly precede shapeless ones.
			RecipeRegistrationCallback.EVENT.invoker().run();
			RetroRecipes.sortCraftingRecipes();
		} else {
			// When StationAPI is present, it handles ID management and textures.
			// Register our lang path so StationAPI scans lang/ directories.
			StationBridges.get().registerLangPath();
			VanillaItemGroups.ensureRegistered();
			LOGGER.debug("RetroAPI: StationAPI detected, delegating registration, ID management and textures to it");

			// The `retroapi` entrypoint fires in BOTH worlds; RetroAPI's own block/item/achievement
			// registration events deliberately do not fire under StationAPI (it owns registration there).
			RetroEntrypoints.invokeCommon();

			// Recipes are the exception. StationAPI's RecipeRegisterEvent fires when the recipe manager is
			// built, which Block's static init (top of this method) has already done - before any mod had
			// registered a listener - so it cannot be bridged. RetroRecipes hands each recipe to
			// StationAPI's registries, which accept them from here on.
			RecipeRegistrationCallback.EVENT.invoker().run();
		}

		// Entities register into vanilla EntityRegistry (string<->class) the same way with or without
		// StationAPI; only the spawn/render backend differs (handled by entity mixins + delegation), so
		// this fires unconditionally. Modded entity ids are stored as id.toString() per the flattening contract.
		if (FabricLoader.getInstance().isModLoaded("osl-blocks")) {
			OslRegistration.init();
		}

		EntityRegistrationCallback.EVENT.invoker().run();
		// osl-entities' world/server remap clears vanilla's entity maps and refills them from OSL's registry
		// only, which would drop every entity registered above on loading an existing world.
		if (FabricLoader.getInstance().isModLoaded("osl-entities")) {
			com.periut.retroapi.entity.OslEntityMappingGuard.init();
		}

		// Dimensions and biomes likewise. Firing dimensions unconditionally keeps the identifier->serial-id
		// map populated even under StationAPI, so the id_map.dat "dimensions" section is written and a
		// datafixer world conversion can read it.
		DimensionRegistrationCallback.EVENT.invoker().run();
		BiomeRegistrationCallback.EVENT.invoker().run();
		// Command blocks are RetroAPI's own vanilla content: registered before commands so the tree can
		// name them, and under minecraft: because that is what they are.
		CommandBlocks.register();
		// The shared multi-part host block, only if some mod registered a part type in its initRetro().
		com.periut.retroapi.parts.RetroParts.registerHostBlock();
		// Spawn eggs are the same kind of content, and register after the entity events above so an
		// egg can be given to a mob that was only registered a moment ago.
		SpawnEggs.register();
		// And one for every mob a mod registered, unless it opted out - after the entity event above,
		// so every mob is known, and after the vanilla eggs so a mod cannot be beaten to a name.
		RetroSpawnEggs.registerAll();
		// A creative tab for any mod that added content and never said where to find it. Last of the
		// automatic passes, so a mod's own tab - registered from its init or its entrypoint - has
		// already been seen and this leaves it alone.
		AutoItemGroups.registerAll();

		// Commands come last: the tree a dedicated server builds here describes the entities, items and
		// dimensions registered above, so every registration event has to have fired first.
		RetroCommands.init();

		LOGGER.info("RetroAPI ready: {} blocks, {} items, {} entities, {} dimensions",
			RetroRegistry.getBlocks().size(), RetroRegistry.getItems().size(),
			RetroRegistry.getEntities().size(),
			RetroDimensionRegistry.getAll().size());
	}
}
