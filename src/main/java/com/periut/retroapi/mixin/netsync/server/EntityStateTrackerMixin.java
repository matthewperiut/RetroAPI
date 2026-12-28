package com.periut.retroapi.mixin.netsync.server;

import com.periut.retroapi.netsync.server.EntityStateServer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.server.entity.EntityTrackerEntry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.Set;

/** Checks a registered entity's state for changes while the tracker updates its watchers. */
@Mixin(EntityTrackerEntry.class)
public abstract class EntityStateTrackerMixin {

	@Shadow public Entity currentTrackedEntity;
	@Shadow public int ticks;
	@Shadow public Set<ServerPlayerEntity> listeners;

	@Inject(method = "notifyNewLocation", at = @At("TAIL"))
	private void retroapi$syncState(List<?> players, CallbackInfo ci) {
		EntityStateServer.tick(this.currentTrackedEntity, this.ticks, this.listeners);
	}
}
