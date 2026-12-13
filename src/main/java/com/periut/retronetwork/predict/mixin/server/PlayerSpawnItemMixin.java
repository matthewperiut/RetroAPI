package com.periut.retronetwork.predict.mixin.server;

import com.periut.retronetwork.predict.server.DropCapture;

import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Server: hands the item a predicted DROP spawned to {@link DropCapture}. Observes only. */
@Mixin(PlayerEntity.class)
public class PlayerSpawnItemMixin {

	@Inject(method = "spawnItem", at = @At("HEAD"))
	private void retronetwork$captureDrop(ItemEntity item, CallbackInfo ci) {
		DropCapture.offer((PlayerEntity) (Object) this, item);
	}
}
