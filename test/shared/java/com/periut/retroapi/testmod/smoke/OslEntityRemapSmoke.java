package com.periut.retroapi.testmod.smoke;

import com.periut.retroapi.testmod.ZeveEntity;
import net.fabricmc.loader.api.FabricLoader;
import com.periut.retroapi.mixin.entity.EntityRegistryAccessor;
import net.minecraft.nbt.NbtCompound;
import net.ornithemc.osl.registries.impl.registry.SyncedRegistriesImpl;
import net.ornithemc.osl.registries.impl.registry.sync.RegistryMappingSource;
import net.ornithemc.osl.registries.impl.registry.sync.SyncedRegistriesNbtSerializer;

/**
 * Regression: loading an EXISTING world (one with OSL's registry_mappings.dat) dropped every RetroAPI
 * entity from vanilla's EntityRegistry, because osl-entities' remap clears those maps and refills them
 * from OSL's registry only. Saved modded mobs were then skipped and /summon said "Unknown entity type".
 *
 * <p>Replays exactly what a world load does: the mappings a saved world holds (OSL's entity_type
 * registry, which never contains RetroAPI's entities, so the "saved without this content" case) are
 * read back as WORLD_SAVE and applied, then undone as on a multiplayer disconnect.
 */
final class OslEntityRemapSmoke {
	private OslEntityRemapSmoke() {}

	static void run() throws Exception {
		if (!FabricLoader.getInstance().isModLoaded("osl-entities")) return;
		String id = ZeveEntity.ID.toString();
		expect(id, "at startup / after this side's world load");

		NbtCompound saved = new NbtCompound();
		SyncedRegistriesNbtSerializer.serialize(saved);
		try {
			SyncedRegistriesNbtSerializer.deserialize(saved, RegistryMappingSource.WORLD_SAVE);
			SyncedRegistriesImpl.applyMappings();
			expect(id, "after applying a saved world's registry mappings");
			SyncedRegistriesImpl.applyMappings();
			expect(id, "after loading a second world");
			SyncedRegistriesImpl.undoMappings();
			expect(id, "after undoing the mappings (disconnect)");
		} finally {
			SyncedRegistriesImpl.resetMappings();
		}
	}

	private static void expect(String id, String when) {
		if (EntityRegistryAccessor.retroapi$getIdToClass().get(id) != ZeveEntity.class) {
			throw new IllegalStateException(id + " missing from EntityRegistry.idToClass " + when);
		}
		if (!id.equals(EntityRegistryAccessor.retroapi$getClassToId().get(ZeveEntity.class))) {
			throw new IllegalStateException(id + " missing from EntityRegistry.classToId " + when);
		}
	}
}
