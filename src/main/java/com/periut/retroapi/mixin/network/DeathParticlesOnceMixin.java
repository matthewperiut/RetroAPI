package com.periut.retroapi.mixin.network;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.entity.LivingEntity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The death puff ({@code LivingEntity.baseTick}: 20 "explode" particles once {@code deathTime} passes 20) is
 * meant to play once: the entity is removed in the same tick and the world stops ticking it. A dead player
 * on a dedicated server is not ticked by the world but by its connection ({@code ServerPlayerEntity.playerTick}
 * on every movement packet), so until it respawns it runs that branch every tick. Vanilla's server dropped
 * the particles; RetroAPI's particle bridge ({@link ServerWorldParticleMixin}) sends them, 20 packets a tick
 * to everyone in range. Only the first puff ({@code deathTime == 21}) is let through.
 */
@Mixin(LivingEntity.class)
public abstract class DeathParticlesOnceMixin {

	@Shadow public int health;
	@Shadow public int deathTime;

	@WrapOperation(method = "baseTick", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/World;addParticle(Ljava/lang/String;DDDDDD)V"))
	private void retroapi$deathPuffOnce(World world, String name, double x, double y, double z,
			double velocityX, double velocityY, double velocityZ, Operation<Void> original) {
		if (this.health <= 0 && this.deathTime > 21 && "explode".equals(name)) return;
		original.call(world, name, x, y, z, velocityX, velocityY, velocityZ);
	}
}
