package com.periut.retroapi.stationapi;

import com.periut.retroapi.itemgroup.AutoItemGroups;
import com.periut.retroapi.itemgroup.RetroItemGroup;
import com.periut.retroapi.itemgroup.RetroItemGroups;
import com.periut.retroapi.itemgroup.VanillaItemGroups;
import com.periut.retroapi.text.Text;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.EntrypointContainer;
import net.modificationstation.stationapi.api.StationAPI;
import net.modificationstation.stationapi.api.mod.entrypoint.EntrypointManager;
import net.modificationstation.stationapi.api.util.Identifier;
import net.ornithemc.osl.core.api.util.NamespacedIdentifier;
import net.ornithemc.osl.core.api.util.NamespacedIdentifiers;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import paulevs.bhcreative.api.CreativeTab;
import paulevs.bhcreative.listeners.VanillaTabListener;
import paulevs.bhcreative.registry.TabRegistryEvent;

import java.util.Locale;

/**
 * RetroAPI's stand-in for BHCreative (RetroAPI {@code provides} the {@code bhcreative} mod id).
 *
 * <p>Mods written for BHCreative register their tabs from a {@code bhcreative:event_bus} entrypoint,
 * listening for {@link TabRegistryEvent}. This does what BHCreative did - sets those entrypoints up on
 * StationAPI's event bus and posts the event once the client has started - and turns every tab into a
 * RetroAPI creative tab. Additions to BHCreative's vanilla tabs land in RetroAPI's matching vanilla tab.
 */
public final class BHCreativeCompat {
	private static final Logger LOGGER = LogManager.getLogger("RetroAPI/BHCreative");

	private static boolean fired;

	private BHCreativeCompat() {
	}

	/** Called once, right after {@code Minecraft.init}, the moment BHCreative posted its event. */
	public static void fire() {
		if (fired) {
			return;
		}
		fired = true;

		linkVanilla();

		int listeners = 0;
		for (final EntrypointContainer<Object> container
				: FabricLoader.getInstance().getEntrypointContainers("bhcreative:event_bus", Object.class)) {
			EntrypointManager.setup(container);
			listeners++;
		}
		if (listeners == 0) {
			return;
		}

		StationAPI.EVENT_BUS.post(new TabRegistryEvent());

		// A mod that only added to BHCreative's vanilla tabs (CampFire) has no tab of its own, but RetroAPI
		// already gave it an automatic one at init; it said where its items go, so that one goes.
		for (final EntrypointContainer<Object> container
				: FabricLoader.getInstance().getEntrypointContainers("bhcreative:event_bus", Object.class)) {
			AutoItemGroups.retract(container.getProvider().getMetadata().getId());
		}
		LOGGER.debug("Registered BHCreative tabs from {} listener(s) into RetroAPI's creative inventory", listeners);
	}

	/** One BHCreative tab, as a RetroAPI tab that reads the tab's items every time the screen opens. */
	public static void addTab(final Identifier id, final CreativeTab tab) {
		final String namespace = clean(id.namespace.toString());
		final NamespacedIdentifier groupId;
		try {
			groupId = NamespacedIdentifiers.from(namespace, clean(id.path));
		} catch (RuntimeException e) {
			LOGGER.warn("Skipping BHCreative tab {}: {}", id, e.getMessage());
			return;
		}

		RetroItemGroup.builder(groupId)
			.displayName(Text.translatable(tab.getTranslationKey()))
			.icon(tab::getIcon)
			.entries(entries -> tab.getItems().forEach(entries::add))
			.build();

		// The mod has a tab of its own now, so RetroAPI's automatic one for it would only duplicate it.
		AutoItemGroups.retract(namespace);
	}

	private static void linkVanilla() {
		RetroItemGroups.all();   // makes sure the vanilla groups exist
		link(VanillaTabListener.tabFullBlocks, VanillaItemGroups.BUILDING_BLOCKS);
		link(VanillaTabListener.tabOtherBlocks, VanillaItemGroups.FUNCTIONAL);
		link(VanillaTabListener.tabTools, VanillaItemGroups.TOOLS);
		link(VanillaTabListener.tabWeapons, VanillaItemGroups.COMBAT);
		link(VanillaTabListener.tabResources, VanillaItemGroups.INGREDIENTS);
		link(VanillaTabListener.tabFood, VanillaItemGroups.FOOD_AND_DRINKS);
		link(VanillaTabListener.tabItems, VanillaItemGroups.TOOLS);
	}

	private static void link(final CreativeTab tab, final RetroItemGroup group) {
		RetroItemGroups.modifyEntries(group, entries -> tab.getItems().forEach(entries::add));
	}

	/** StationAPI accepts ids OSL does not (Aether's "aetherBlocks"). */
	private static String clean(final String part) {
		return part.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_./-]", "_");
	}
}
