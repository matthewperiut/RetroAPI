package com.periut.retrotweaks.client;

import com.periut.retroapi.client.render.DroppedItemScale;
import com.periut.retroapi.client.screen.RetroCreativeScreen;
import com.periut.retrotweaks.config.Config;
import com.periut.retrotweaks.config.ConfigManager;
import com.periut.retrotweaks.feature.options.ModOptions;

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
	}
}
