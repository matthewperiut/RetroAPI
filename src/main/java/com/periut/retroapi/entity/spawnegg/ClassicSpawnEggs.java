package com.periut.retroapi.entity.spawnegg;

import com.periut.retroapi.component.RetroTextureLayer;
import com.periut.retroapi.mixin.entity.EntityRegistryAccessor;
import com.periut.retroapi.register.block.RetroTexture;
import com.periut.retroapi.register.block.RetroTextures;
import net.ornithemc.osl.core.api.util.NamespacedIdentifiers;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;

/**
 * The pre-1.21.5 spawn egg look: every egg is one shared egg sprite plus one shared spots sprite, each
 * multiplied by one of the mob's two colours, exactly as 1.1 through 1.21.4 drew them. Off by default;
 * a mod (RetroTweaks' "Old Spawn Egg Textures", Textures page) turns it on through {@link #enabled}.
 *
 * <p>Only the drawing changes: {@link SpawnEggItem} returns these layers while it is on, and null
 * (its normal per-mob sprite) while it is off. It is asked every frame, so a toggle applies at once.
 *
 * <p>The sprites are 1.2.5's {@code gui/items.png} (9,9) and (9,10). The colours are the official
 * {@code EntityList} egg colours, unchanged from 1.2.5 to 1.21.4; a mob with none gets two tones read
 * off its own skin ({@link EggTint}).
 */
public final class ClassicSpawnEggs {
	private ClassicSpawnEggs() {
	}

	/** Whether eggs draw the classic way. Set by a config mod; read per frame. */
	public static BooleanSupplier enabled = () -> false;

	/** {@code {base, spots}} by vanilla {@code EntityRegistry} id. */
	private static final Map<String, int[]> COLOURS = new HashMap<>();

	static {
		// Beta's own mobs (1.2.5 EntityList; same in 1.12.2 Entities.registerWithSpawnEgg).
		colours("Creeper", 894731, 0);
		colours("Skeleton", 12698049, 4802889);
		colours("Spider", 3419431, 11013646);
		colours("Zombie", 44975, 7969893);
		colours("Slime", 5349438, 8306542);
		colours("Ghast", 16382457, 12369084);
		colours("PigZombie", 15373203, 5009705);
		colours("Pig", 15771042, 14377823);
		colours("Sheep", 15198183, 16758197);
		colours("Cow", 4470310, 10592673);
		colours("Chicken", 10592673, 16711680);
		colours("Squid", 2243405, 7375001);
		colours("Wolf", 14144467, 13545366);
		// release-backport's mobs (1.2.5 EntityList "Enderman", "Blaze").
		colours("releasebackport:enderman", 1447446, 0);
		colours("releasebackport:blaze", 16167425, 16775294);
	}

	private static void colours(final String entityId, final int base, final int spots) {
		COLOURS.put(entityId, new int[] {base, spots});
	}

	/** Registers another mob's official pair, for a mod that adds one. */
	public static void setColours(final String entityId, final int base, final int spots) {
		colours(entityId, base, spots);
	}

	private static RetroTexture base;
	private static RetroTexture spots;

	/** Reserves the two shared sprites. Called while eggs register, before the atlas is built. */
	static void reserveTextures() {
		if (base == null) {
			base = RetroTextures.getOrAddItemTexture(NamespacedIdentifiers.from("retroapi", "spawn_egg_classic"));
			spots = RetroTextures.getOrAddItemTexture(NamespacedIdentifiers.from("retroapi", "spawn_egg_classic_overlay"));
		}
	}

	private static final Map<String, List<RetroTextureLayer>> LAYERS = new HashMap<>();

	/** The two tinted layers for this mob's egg, or null while the classic look is off. */
	static List<RetroTextureLayer> layersFor(final String entityId) {
		if (base == null || !enabled.getAsBoolean()) {
			return null;
		}
		return LAYERS.computeIfAbsent(entityId, id -> {
			final int[] pair = coloursFor(id);
			return List.of(RetroTextureLayer.tinted(base, pair[0]), RetroTextureLayer.tinted(spots, pair[1]));
		});
	}

	/** The official pair, or one derived from the mob's skin: its colour, and that colour darkened. */
	static int[] coloursFor(final String entityId) {
		final int[] known = COLOURS.get(entityId);
		if (known != null) {
			return known;
		}
		int tint = EggTint.forEntityClass(EntityRegistryAccessor.retroapi$getIdToClass().get(entityId));
		if (tint == SpawnEggs.NO_TINT) {
			tint = 0xA0A0A0;
		}
		final int dark = ((tint >> 16 & 0xFF) * 3 / 5) << 16 | ((tint >> 8 & 0xFF) * 3 / 5) << 8 | (tint & 0xFF) * 3 / 5;
		return new int[] {tint, dark};
	}
}
