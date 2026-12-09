package com.periut.retrotweaks.mixin.client.particle;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.periut.retrotweaks.config.Config;
import com.periut.retrotweaks.feature.render.ParticlePhysics;

import net.minecraft.client.particle.Particle;
import net.minecraft.entity.Entity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * "Particles Don't Darken Inside Blocks": see {@link ParticlePhysics#luminance}.
 *
 * <p>On {@code Entity} rather than {@code Particle} because {@code Particle} inherits
 * {@code getBrightnessAtEyes}; subclasses that override it (flame, portal) call {@code super}, so they
 * get it too. Client-only list: the {@code instanceof Particle} guard names a client class.
 */
@Mixin(Entity.class)
public abstract class ParticleLightingMixin {

	@ModifyExpressionValue(method = "getBrightnessAtEyes",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;getLuminance(III)F"))
	private float retrotweaks$particleLight(float luminance) {
		if (!Config.PARTICLES.neighborLighting || !((Object) this instanceof Particle)) {
			return luminance;
		}
		return ParticlePhysics.luminance((Entity) (Object) this, luminance);
	}
}
