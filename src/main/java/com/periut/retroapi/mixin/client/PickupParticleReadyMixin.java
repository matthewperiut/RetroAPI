package com.periut.retroapi.mixin.client;

import net.minecraft.client.particle.PickupParticle;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.entity.EntityRenderDispatcher;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Stops the item-pickup animation drawing before the entity renderers know where their textures are.
 *
 * <p>{@code PickupParticle.render} draws through {@code EntityRenderDispatcher.INSTANCE}, whose
 * {@code textureManager} is only set by {@code WorldRenderer.renderEntities} - which skips that for
 * the first two frames of a world ({@code entityRenderCooldown}), while {@code GameRenderer} renders
 * particles regardless. A pickup particle alive in those frames (e.g. a mod handing items over on
 * join) would crash in {@code EntityRenderer.bindTexture}.
 *
 * <p>The draw is skipped rather than the dispatcher initialised early: those frames are behind the
 * loading screen anyway.
 */
@Mixin(PickupParticle.class)
public class PickupParticleReadyMixin {

	@Inject(method = "render", at = @At("HEAD"), cancellable = true)
	private void retroapi$skipUntilRenderersReady(Tessellator tessellator, float partialTicks,
			float horizontalSize, float verticalSize, float depthSize, float widthOffset, float heightOffset,
			CallbackInfo ci) {
		if (EntityRenderDispatcher.INSTANCE == null || EntityRenderDispatcher.INSTANCE.textureManager == null) {
			ci.cancel();
		}
	}
}
