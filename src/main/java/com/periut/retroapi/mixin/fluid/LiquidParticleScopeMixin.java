package com.periut.retroapi.mixin.fluid;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.periut.retroapi.fluid.RetroLiquidAppearance;
import com.periut.retroapi.particle.RetroParticleContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.entity.projectile.FireballEntity;
import net.minecraft.entity.projectile.FishingBobberEntity;
import net.minecraft.entity.projectile.thrown.EggEntity;
import net.minecraft.entity.projectile.thrown.SnowballEntity;
import net.minecraft.entity.vehicle.BoatEntity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Vanilla's liquid particles for entities - water-entry splash/bubbles ({@code Entity.baseTick}), drowning
 * bubbles ({@code LivingEntity.baseTick}), the fishing bobber's bite, the boat's wake and the bubble trail
 * of arrows, snowballs, eggs and fireballs - are all hardcoded {@code "bubble"}/{@code "splash"} calls.
 * When the entity is in a liquid that declares a {@link RetroLiquidAppearance}, the call runs inside a
 * {@link RetroParticleContext} scope carrying that liquid's particle options. The liquid comes from the
 * entity's own water-collision box (eye block as a fallback), never from where the particle lands.
 */
@Mixin({Entity.class, LivingEntity.class, FishingBobberEntity.class, BoatEntity.class,
	ArrowEntity.class, SnowballEntity.class, EggEntity.class, FireballEntity.class})
public class LiquidParticleScopeMixin {

	@WrapOperation(method = {"baseTick", "tick"}, at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/World;addParticle(Ljava/lang/String;DDDDDD)V"))
	private void retroapi$liquidParticleOptions(World world, String name, double x, double y, double z,
			double velocityX, double velocityY, double velocityZ, Operation<Void> original) {
		RetroLiquidAppearance appearance = null;
		if ("bubble".equals(name) || "splash".equals(name)) {
			Entity self = (Entity) (Object) this;
			appearance = RetroLiquidAppearance.around(self);
			if (appearance == null) {
				appearance = RetroLiquidAppearance.atEyes(self);
			}
		}
		if (appearance == null) {
			original.call(world, name, x, y, z, velocityX, velocityY, velocityZ);
			return;
		}
		try (RetroParticleContext.Scope ignored = RetroParticleContext.push(appearance.particleOptions())) {
			original.call(world, name, x, y, z, velocityX, velocityY, velocityZ);
		}
	}
}
