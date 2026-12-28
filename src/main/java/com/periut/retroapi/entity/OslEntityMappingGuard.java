package com.periut.retroapi.entity;

import com.periut.retroapi.RetroAPI;
import com.periut.retroapi.registry.RetroRegistry;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityRegistry;
import net.ornithemc.osl.core.api.util.NamespacedIdentifiers;
import net.ornithemc.osl.registries.api.RegistryEvents;
import net.ornithemc.osl.registries.api.registry.RegistryKeys;
import net.ornithemc.osl.registries.api.registry.SyncedRegistries;
import net.ornithemc.osl.registries.api.registry.sync.IdMapper;
import net.ornithemc.osl.registries.api.registry.sync.RegistryMappings;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Keeps modded entities in vanilla's {@code EntityRegistry} string maps across OSL registry remaps.
 *
 * <p>osl-entities makes {@code minecraft:entity_type} a synced registry. Whenever it applies mappings - on
 * loading any world that already has a {@code registry_mappings.dat} (server, and the client's
 * singleplayer world), on joining a server, and undoing them on disconnect - its mapper <b>clears</b>
 * {@code EntityRegistry.idToClass/classToId} and refills them from OSL's own registry only. RetroAPI
 * puts its entities straight into those maps (keyed {@code id.toString()}, the save-format contract), so
 * they are not in OSL's registry and were silently dropped: chunk entities logged "Skipping Entity with
 * id mod:x", {@code /summon} said "Unknown entity type". A fresh world has no mappings file yet, which is
 * why only reloading an existing world broke.
 *
 * <p>The fix is one more ID mapper on that registry. Mappers run in registration order, so this one runs
 * after OSL's and puts back every entry that was in the maps when the registries froze (all mods have
 * registered by then) plus every RetroAPI entity, without touching what OSL itself re-registered or the
 * numeric raw-id maps.
 */
public final class OslEntityMappingGuard {
	private static final Map<String, Class<? extends Entity>> KNOWN = new LinkedHashMap<>();
	private static boolean installed;

	private OslEntityMappingGuard() {}

	/** Called from RetroAPI's init, only when osl-entities (and so osl-registries) is loaded. */
	public static void init() {
		// The synced registry is created during OSL's registry bootstrap. On the dedicated server that runs
		// after mod init; if it already ran, install now, otherwise when the registries freeze.
		if (!tryInstall()) {
			RegistryEvents.REGISTRIES_FROZEN.register(OslEntityMappingGuard::tryInstall);
		}
	}

	private static boolean tryInstall() {
		if (installed) return true;
		snapshot();
		try {
			SyncedRegistries.registerMapper(RegistryKeys.ENTITY_TYPE,
				NamespacedIdentifiers.from("retroapi", "vanilla_entity_maps"), new Restorer());
			installed = true;
		} catch (IllegalArgumentException notSyncedYet) {
			return false;
		}
		return true;
	}

	/** Remember every entry currently in the vanilla maps. */
	private static void snapshot() {
		KNOWN.putAll(EntityRegistry.idToClass);
	}

	/** Put back whatever an OSL remap dropped. Public for the regression test. */
	public static int restore() {
		for (EntityRegistration reg : RetroRegistry.getEntities()) {
			if (!reg.isNetworkOnly()) KNOWN.putIfAbsent(reg.getId().toString(), reg.getEntityClass());
		}
		@SuppressWarnings("unchecked")
		Map<String, Class<? extends Entity>> idToClass = EntityRegistry.idToClass;
		@SuppressWarnings("unchecked")
		Map<Class<? extends Entity>, String> classToId = EntityRegistry.classToId;
		int restored = 0;
		for (Map.Entry<String, Class<? extends Entity>> e : KNOWN.entrySet()) {
			if (!idToClass.containsKey(e.getKey())) {
				idToClass.put(e.getKey(), e.getValue());
				classToId.putIfAbsent(e.getValue(), e.getKey());
				restored++;
			}
		}
		// Anything that appeared since (registered late) is kept from now on too.
		snapshot();
		return restored;
	}

	private static final class Restorer implements IdMapper {
		@Override
		public void apply(RegistryMappings mappings) {
			int n = restore();
			if (n > 0) RetroAPI.LOGGER.debug("Restored {} modded entity ids after OSL entity_type remap", n);
		}

		@Override
		public void undo(RegistryMappings mappings) {
			restore();
		}
	}
}
