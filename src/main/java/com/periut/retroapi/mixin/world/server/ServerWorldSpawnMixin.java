package com.periut.retroapi.mixin.world.server;

import net.minecraft.entity.Entity;
import net.minecraft.util.IntHashMap;
import net.minecraft.world.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A new world looks for its spawn inside {@code World}'s constructor, which fills chunks and lets water run. What
 * RetroTweaks drops for the plants it washes away is spawned before this class has its map of entities: the server
 * stopped, on some seeds. No listener hears of an entity that early, so only the map is left out.
 */
@Mixin(ServerWorld.class)
public class ServerWorldSpawnMixin {
	@Shadow private IntHashMap<Entity> entitiesById;

	@Inject(method = "notifyEntityAdded", at = @At("HEAD"), cancellable = true)
	private void retroapi$beforeTheMap(Entity entity, CallbackInfo ci) {
		if (entitiesById == null) ci.cancel();
	}
}
