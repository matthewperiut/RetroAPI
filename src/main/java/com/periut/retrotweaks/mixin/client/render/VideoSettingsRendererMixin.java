package com.periut.retrotweaks.mixin.client.render;

import com.periut.retrotweaks.config.Config;
import com.periut.retrotweaks.feature.options.ModOptions;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.render.GameRenderer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.objectweb.asm.Opcodes;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

/**
 * Applies the render distance, fog density and frame limit sliders. From UniTweaks.
 *
 * <p>Vanilla derives its view distance from four fixed steps ({@code 256 >> viewDistance}) and uses
 * it for both the fog and the far clip plane, so overwriting that one field after it is set moves
 * everything together.
 *
 * <p>"Vanilla far fog values" keeps the beta fog look while still drawing further.
 *
 * <p>Vanilla also reads the four-step {@code GameOptions.viewDistance} index directly in three more
 * places: whether to draw the sky dome at all (Far and Normal only), how far the fog colour is blended
 * toward the sky colour, and how much the camera's light level darkens the fog. Left alone those keep
 * following whatever tier was last picked before the slider took over (usually Far), so a 2-chunk
 * distance drew Far's sky - sun and sunrise glow at 100-120 blocks, sky plane out to 384 - inside a
 * 64-block far plane: sun and glow were cut into wedges, the clipped sky plane exposed a sky-tinted clear
 * colour, and fogged terrain/clouds stood out against it. Those reads now get the vanilla tier the slider's distance
 * corresponds to (2 chunks = Tiny, 4 = Short, 8 = Normal, 16 = Far, in-between values take the nearer,
 * shorter tier), and the far clip plane never closes in nearer than twice the chunk distance (the fog
 * slider can otherwise pull it in front of the sky and the loaded terrain).
 */
@Environment(EnvType.CLIENT)
@Mixin(GameRenderer.class)
public abstract class VideoSettingsRendererMixin {

	@Shadow @Mutable private float viewDistance;

	@Inject(method = "renderWorld", at = @At(value = "FIELD", opcode = Opcodes.PUTFIELD,
		target = "Lnet/minecraft/client/render/GameRenderer;viewDistance:F", shift = At.Shift.AFTER), require = 1)
	private void retrotweaks$applyRenderDistance(float tickDelta, int eye, CallbackInfo ci) {
		if (ModOptions.enabled(ModOptions.renderDistanceOption)) {
			this.viewDistance = ModOptions.renderDistanceChunks() * 16.0F;
		}
		if (ModOptions.enabled(ModOptions.fogDensityOption)) {
			// Fog rides on the same field, so it is scaled relative to the draw distance in force.
			this.viewDistance *= ModOptions.fogMultiplier();
		}
		if (Config.GRAPHICS.video.vanillaFarValues) {
			// Clamp back to what beta would have used.
			this.viewDistance = Math.min(this.viewDistance, 256.0F);
		}
	}

	/** The vanilla {@code viewDistance} index (0 Far .. 3 Tiny) whose look matches {@code chunks}. */
	private static int retrotweaks$vanillaTier(int chunks) {
		if (chunks >= 16) return 0;
		if (chunks >= 8) return 1;
		if (chunks >= 4) return 2;
		return 3;
	}

	@WrapOperation(method = {"renderFrame", "updateSkyAndFogColors", "updateCamera"}, at = @At(value = "FIELD",
		opcode = Opcodes.GETFIELD, target = "Lnet/minecraft/client/option/GameOptions;viewDistance:I"), require = 3)
	private int retrotweaks$sliderTier(GameOptions options, Operation<Integer> original) {
		if (ModOptions.enabled(ModOptions.renderDistanceOption)) {
			return retrotweaks$vanillaTier(ModOptions.renderDistanceChunks());
		}
		return original.call(options);
	}

	@ModifyArg(method = "renderWorld", at = @At(value = "INVOKE",
		target = "Lorg/lwjgl/util/glu/GLU;gluPerspective(FFFF)V", remap = false), index = 3, require = 2)
	private float retrotweaks$farPlane(float far) {
		if (ModOptions.enabled(ModOptions.renderDistanceOption)) {
			return Math.max(far, ModOptions.renderDistanceChunks() * 32.0F);
		}
		return far;
	}
}
