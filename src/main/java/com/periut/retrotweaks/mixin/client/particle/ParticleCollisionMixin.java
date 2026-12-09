package com.periut.retrotweaks.mixin.client.particle;

import com.periut.retrotweaks.config.Config;
import com.periut.retrotweaks.feature.render.ParticlePhysics;

import net.minecraft.client.particle.Particle;
import net.minecraft.entity.Entity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * "Particle Block Collision": see {@link ParticlePhysics#pushOut}.
 *
 * <p>On {@code Entity.move}, which every moving particle's own {@code tick} calls (most subclasses
 * override {@code tick} without {@code super}). Skips {@code noClip} particles (flame, portal: no
 * physics in modern versions either) and a particle's first tick, so block-break particles of a
 * block another player broke are not scattered before the block-removal packet lands.
 */
@Mixin(Entity.class)
public abstract class ParticleCollisionMixin {

	@Inject(method = "move", at = @At("HEAD"))
	private void retrotweaks$pushParticleOut(double dx, double dy, double dz, CallbackInfo ci) {
		if (Config.PARTICLES.blockCollision && (Object) this instanceof Particle particle
			&& !particle.noClip && particle.particleAge >= 2) {
			ParticlePhysics.pushOut(particle);
		}
	}
}
