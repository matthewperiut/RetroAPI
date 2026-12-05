package com.periut.retrotweaks.mixin.client.gui;

import com.periut.retrotweaks.feature.options.ModOptions;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.screen.option.VideoOptionsScreen;
import net.minecraft.client.option.Option;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Replaces three of vanilla's own video-options entries with RetroTweaks' finer-grained versions.
 * From UniTweaks.
 *
 * <p>Rebuilt on every {@code init}, so toggling an option in the RetroTweaks screen shows here
 * immediately with no restart.
 *
 * <p>Render distance, FPS limit and GUI scale REPLACE the vanilla entry for the same thing, so the
 * player cannot set two values that disagree. Settings vanilla never had (fog density, clouds,
 * cloud height, brightness, FOV) live only on the Graphics tab of {@code ConfigScreen}.
 */
@Environment(EnvType.CLIENT)
@Mixin(VideoOptionsScreen.class)
public class VideoOptionsScreenMixin {

	@Shadow @Mutable
	private static Option[] VIDEO_OPTIONS;

	@Unique
	private static Option[] retrotweaks$vanillaOptions;

	@Inject(method = "init", at = @At("HEAD"))
	private void retrotweaks$addVideoOptions(CallbackInfo ci) {
		if (retrotweaks$vanillaOptions == null) retrotweaks$vanillaOptions = VIDEO_OPTIONS.clone();

		List<Option> options = new ArrayList<>(Arrays.asList(retrotweaks$vanillaOptions));
		retrotweaks$replace(options, Option.RENDER_DISTANCE, ModOptions.renderDistanceOption);
		retrotweaks$replace(options, Option.FRAMERATE_LIMIT, ModOptions.fpsLimitOption);
		retrotweaks$replace(options, Option.GUI_SCALE, ModOptions.guiScaleOption);

		VIDEO_OPTIONS = options.toArray(new Option[0]);
	}

	@Unique
	private static void retrotweaks$replace(List<Option> options, Option vanilla, Option replacement) {
		if (!ModOptions.enabled(replacement)) return;
		int index = options.indexOf(vanilla);
		if (index >= 0) options.set(index, replacement);
	}
}
