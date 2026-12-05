package com.periut.retrotweaks.mixin.client;

import com.periut.retrotweaks.feature.flora.TallPlantVariants;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.resource.language.TranslationStorage;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Supplies English names for plants b1.7.3 never named, when no lang entry does:
 *
 * <ul>
 *   <li><b>RetroTweaks' own three</b> ({@code tile.retrotweaks.dead_shrub}, {@code .short_grass},
 *       {@code .fern}): vanilla {@code TranslationStorage} reads only the game's own lang files.
 *       RetroAPI's lang loader is not read on a bare install, and StationAPI clears and refills the
 *       table on every reload.
 *   <li><b>Two of vanilla's own</b> ({@code tile.deadbush}, {@code tile.tallgrass}): blocks 32 and
 *       31 set these keys but {@code en_US.lang} translates neither, as they were unobtainable.
 *       RetroTweaks makes both obtainable (shears, craftable dead bush).
 * </ul>
 *
 * <p><b>Both lookups are covered because they fail differently.</b> {@code get} answers an unknown
 * key with the key itself. {@code getClientTranslation} - which appends {@code .name} itself and is
 * what the inventory tooltip calls - answers with the EMPTY STRING, and {@code HandledScreen} then
 * draws no tooltip at all.
 *
 * <p>Only answers when the key is genuinely untranslated, so a real lang entry always wins, and
 * only for these five exact keys.
 */
@Environment(EnvType.CLIENT)
@Mixin(TranslationStorage.class)
public class TallPlantNameShimMixin {

	/** Vanilla keys with no {@code .name} in {@code lang/en_US.lang}, and what they should say. */
	@Unique
	private static final String[][] RETROTWEAKS_UNTRANSLATED_VANILLA = {
		// Block 32; distinct from block 31's meta 0 (the Dead Shrub), which shares its sprite.
		{ "tile.deadbush.name", "Dead Bush" },
		// Block 31 as a whole; only reached with Tall Grass Items off (else per-meta keys apply).
		{ "tile.tallgrass.name", "Tall Grass" },
	};

	/** The English name for a full {@code <key>.name} lookup, or null if this is not one of ours. */
	@Unique
	private static String retrotweaks$plantName(String fullKey) {
		for (int meta = 0; meta <= TallPlantVariants.MAX_META; meta++) {
			if (fullKey.equals(TallPlantVariants.TRANSLATION_KEYS[meta] + ".name")) {
				return TallPlantVariants.NAMES[meta];
			}
		}
		for (String[] entry : RETROTWEAKS_UNTRANSLATED_VANILLA) {
			if (fullKey.equals(entry[0])) return entry[1];
		}
		return null;
	}

	@Inject(method = "get(Ljava/lang/String;)Ljava/lang/String;", at = @At("RETURN"), cancellable = true)
	private void retrotweaks$plantNames(String key, CallbackInfoReturnable<String> cir) {
		// Untranslated is vanilla's "returned the key unchanged"; anything else is a real entry.
		if (!key.equals(cir.getReturnValue())) return;
		String name = retrotweaks$plantName(key);
		if (name != null) cir.setReturnValue(name);
	}

	@Inject(method = "getClientTranslation(Ljava/lang/String;)Ljava/lang/String;", at = @At("RETURN"),
		cancellable = true)
	private void retrotweaks$plantClientNames(String key, CallbackInfoReturnable<String> cir) {
		// Untranslated here is the empty string - this method's own default, not the key.
		String existing = cir.getReturnValue();
		if (existing != null && !existing.isEmpty()) return;
		String name = retrotweaks$plantName(key + ".name");
		if (name != null) cir.setReturnValue(name);
	}
}
