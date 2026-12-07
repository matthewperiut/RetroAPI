package com.periut.retroapi.mixin.fluid.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.periut.retroapi.client.particle.RetroParticleOptionsApplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleManager;
import net.minecraft.client.render.WorldRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Applies the active {@link com.periut.retroapi.particle.RetroParticleContext} options to every vanilla
 * particle {@code WorldRenderer.addParticle} builds (registered RetroAPI particles are handled in
 * {@code WorldRendererParticleMixin}). No scope open: untouched.
 */
@Mixin(WorldRenderer.class)
@Environment(EnvType.CLIENT)
public class WorldRendererParticleOptionsMixin {

	@WrapOperation(method = "addParticle", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/particle/ParticleManager;addParticle(Lnet/minecraft/client/particle/Particle;)V"))
	private void retroapi$applyParticleOptions(ParticleManager manager, Particle particle, Operation<Void> original) {
		RetroParticleOptionsApplier.applyCurrent(particle);
		original.call(manager, particle);
	}
}
