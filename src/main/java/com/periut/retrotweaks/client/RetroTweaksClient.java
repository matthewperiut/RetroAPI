package com.periut.retrotweaks.client;

import com.periut.retroapi.client.render.DroppedItemScale;
import com.periut.retroapi.client.screen.RetroCreativeScreen;
import com.periut.retroapi.sound.api.RetroSoundCategory;
import com.periut.retrotweaks.config.Config;
import com.periut.retrotweaks.config.ConfigManager;
import com.periut.retrotweaks.feature.options.ModOptions;
import com.periut.retrotweaks.feature.render.OldCobblestone;
import net.ornithemc.osl.lifecycle.api.client.MinecraftClientEvents;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

/**
 * Client-side entry point. Almost everything is driven from the mixin that owns it, reading
 * {@link com.periut.retrotweaks.config.Config} directly; only the added video settings have to be
 * registered up front.
 */
@Environment(EnvType.CLIENT)
public class RetroTweaksClient implements ClientModInitializer {

	@Override
	public void onInitializeClient() {
		// Before the first frame, not on the player's first visit to the options screen - see
		// ModOptions.ensureRegistered.
		ModOptions.ensureRegistered();
		// RetroAPI asks through these hooks so it holds no reference to RetroTweaks and can ship alone.
		DroppedItemScale.modernByDefault = () -> Config.BUGFIXES.droppedItemSizeFix;
		RetroCreativeScreen.drawnLit = () -> ConfigManager.chosenBoolean("bugfixes.itemstackRenderingFix", false);
		// Sounds tab: "Ambient Sounds" toggle and "Ambient Volume" (0-100%) scale RetroAPI's ambient category.
		RetroSoundCategory.AMBIENT.setVolumeSource(() -> !Boolean.TRUE.equals(Config.SOUNDS.ambientSounds) ? 0.0
			: Config.SOUNDS.ambientVolume == null ? 1.0 : Config.SOUNDS.ambientVolume / 100.0);
		// "Use Old Cobblestone Texture": a toggle (or a rebuilt StationAPI atlas) is applied on the next tick.
		MinecraftClientEvents.TICK_END.register(OldCobblestone::tick);
		// "Old Spawn Egg Textures": the eggs ask every frame, so a toggle shows at once.
		com.periut.retroapi.entity.spawnegg.ClassicSpawnEggs.enabled =
			() -> Boolean.TRUE.equals(Config.TEXTURES.oldSpawnEggTextures);
		// "Connected Textures": RetroCtm re-meshes the world itself when the value changes.
		MinecraftClientEvents.TICK_END.register(minecraft ->
			com.periut.retroapi.client.ctm.RetroCtm.setEnabled(!Boolean.FALSE.equals(Config.TEXTURES.connectedTextures)));
	}
}
