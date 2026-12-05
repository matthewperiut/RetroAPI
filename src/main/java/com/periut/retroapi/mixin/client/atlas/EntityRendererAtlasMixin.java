package com.periut.retroapi.mixin.client.atlas;

import com.periut.retroapi.client.texture.AtlasExpander;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.EntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * Fixes the on-fire overlay for entities on an EXPANDED terrain atlas: vanilla
 * {@code EntityRenderer.renderOnFire} normalizes the fire sprite by a hardcoded {@code 256.0F},
 * so on a grown atlas the UVs land in the wrong (usually transparent) cell and burning entities
 * show no flames. Sprite-local offsets ({@code 16}/{@code 15.99F}) are untouched: cells stay
 * 16px, only the divisor scales. ({@code ItemInHandRendererMixin} fixes the first-person overlay.)
 */
@Mixin(EntityRenderer.class)
@Environment(EnvType.CLIENT)
public abstract class EntityRendererAtlasMixin {
	@ModifyConstant(method = "renderOnFire", constant = @Constant(floatValue = 256.0F))
	private float retroapi$fireAtlasSize(float original) {
		return AtlasExpander.terrainAtlasSize;
	}
}
