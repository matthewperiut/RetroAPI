package com.periut.retroapi.mixin.entity.client;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.ClientPlayerEntity;
import net.minecraft.util.math.Box;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Multiplayer jitter fix: on a remote (client) world, cancel local physics movement for living
 * entities so the entity tracker's interpolation alone drives their position. Without this, the
 * client runs its own {@code move} physics every tick AND lerps toward the server's tracked
 * position - the two fight and tracked entities (mobs, other players) visibly jitter. The local
 * player is exempt ({@code ClientPlayerEntity}, which {@code MultiplayerClientPlayerEntity}
 * extends) - it is client-authoritative in b1.7.3; remote players ({@code OtherPlayerEntity})
 * extend {@code PlayerEntity} directly, so they stay server-driven. Non-living entities
 * (items, arrows, boats) keep local physics, matching vanilla expectations.
 *
 * <p>Uses the entity's own {@code world.isRemote} (no {@code Minecraft} reference) and lives in
 * the client mixin section. No-op in single-player ({@code isRemote} is false there).
 *
 * <p>Cancelling {@code move} also skips its {@code onGround} collision test, so remote mobs stayed
 * airborne forever (chickens flapped on the ground, fall/leg animations read "in air"). Beta's
 * entity packets carry no on-ground flag; vanilla's client got it from this same local move. So the
 * cancelled path keeps that one result: grounded when a block or entity box lies within 1/16 below
 * the feet (server positions are 1/32-quantized and the lerp lifts them onto the surface).
 */
@Mixin(Entity.class)
public class EntityJitterFixMixin {
	@Inject(method = "move", at = @At("HEAD"), cancellable = true, require = 0)
	private void retroapi$cancelClientSidePhysics(double dx, double dy, double dz, CallbackInfo ci) {
		Entity self = (Entity) (Object) this;
		if (self.world != null && self.world.isRemote
			&& self instanceof LivingEntity
			&& !(self instanceof ClientPlayerEntity)) {
			Box b = self.boundingBox;
			self.onGround = !self.world.getEntityCollisions(self,
				Box.createCached(b.minX, b.minY - 0.0625, b.minZ, b.maxX, b.minY, b.maxZ)).isEmpty();
			ci.cancel();
		}
	}
}
