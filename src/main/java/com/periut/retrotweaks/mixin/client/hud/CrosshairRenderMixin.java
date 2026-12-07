package com.periut.retrotweaks.mixin.client.hud;

import com.periut.retrotweaks.compat.Mods;
import com.periut.retrotweaks.config.Config;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.hud.InGameHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The crosshair draw ({@code drawTexture} ordinal 2 in {@code InGameHud.render}), split out of
 * {@link InGameHudMixin} because it must sit at a DIFFERENT mixin priority than the rest of the HUD
 * work to survive UniTweaks.
 *
 * <p><b>The bug:</b> UniTweaks 0.29.0's {@code tweaks.frontviewthirdperson.InGameHudMixin} wraps
 * this same draw and, when its {@code frontViewThirdPerson} mode is {@code DISABLED}, falls through
 * and draws twice. The crosshair uses inverting blend, so the second draw cancels the first: no
 * crosshair. Still present in 0.30.0, and DISABLED is UniTweaks' own setting (RetroTweaks no longer
 * pushes its front-view option; UniTweaks owns third person outright), so the mode is read from
 * UniTweaks' live config by reflection.
 *
 * <p><b>The fix:</b> priority 1100 applies this wrap after UniTweaks' (1000), i.e. OUTERMOST in
 * MixinExtras' chain. With UniTweaks installed and front view {@code DISABLED}, it calls the real
 * {@code drawTexture} directly instead of {@code original}, skipping UniTweaks' handler and drawing
 * exactly once. Every other case defers to the chain, so UniTweaks' hide-crosshair-in-front-view
 * still works.
 */
@Environment(EnvType.CLIENT)
@Mixin(value = InGameHud.class, priority = 1100)
public abstract class CrosshairRenderMixin {

	@WrapOperation(
			method = "render",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/client/gui/hud/InGameHud;drawTexture(IIIIII)V",
					ordinal = 2
			), require = 0)
	private void retrotweaks$renderCrosshair(InGameHud instance, int x, int y, int u, int v, int width, int height, Operation<Void> original) {
		if (Config.HUD.disableCrosshair) {
			original.call(instance, 0, 0, 0, 0, 0, 0);
			return;
		}
		if (Mods.HAS_UNITWEAKS && retrotweaks$uniTweaksFrontViewDisabled()) {
			instance.drawTexture(x, y, u, v, width, height);
			return;
		}
		original.call(instance, x, y, u, v, width, height);
	}

	/** UniTweaks' {@code USER_INTERFACE_CONFIG.frontViewThirdPerson}, or null if it cannot be reached. */
	@Unique
	private static java.lang.reflect.Field retrotweaks$modeField;
	@Unique
	private static Object retrotweaks$uiConfig;
	@Unique
	private static boolean retrotweaks$resolved;

	@Unique
	private static boolean retrotweaks$uniTweaksFrontViewDisabled() {
		try {
			if (!retrotweaks$resolved) {
				retrotweaks$resolved = true;
				retrotweaks$uiConfig = Class.forName("net.danygames2014.unitweaks.UniTweaks")
					.getField("USER_INTERFACE_CONFIG").get(null);
				retrotweaks$modeField = retrotweaks$uiConfig.getClass().getField("frontViewThirdPerson");
			}
			if (retrotweaks$modeField == null) return false;
			Object mode = retrotweaks$modeField.get(retrotweaks$uiConfig);
			return mode instanceof Enum<?> e && e.name().equals("DISABLED");
		} catch (ReflectiveOperationException | RuntimeException e) {
			retrotweaks$modeField = null;
			return false;
		}
	}
}
