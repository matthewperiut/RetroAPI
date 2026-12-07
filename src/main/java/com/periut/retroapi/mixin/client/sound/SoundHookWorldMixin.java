package com.periut.retroapi.mixin.client.sound;

import com.periut.retroapi.client.sound.SoundSyncClient;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Stops every hooked sound whenever the client world is replaced or unloaded, and moves the keyed-sound
 * session along (singleplayer start, dimension change, world closed). HEAD, so {@code world} is still the
 * old one. Never cancels.
 */
@Mixin(Minecraft.class)
public class SoundHookWorldMixin {
	@Shadow
	public World world;

	@Inject(method = "setWorld(Lnet/minecraft/world/World;Ljava/lang/String;Lnet/minecraft/entity/player/PlayerEntity;)V", at = @At("HEAD"))
	private void retroapi$stopHookedSounds(World next, String message, PlayerEntity player, CallbackInfo ci) {
		SoundSyncClient.onSetWorld(this.world, next);
	}
}
