package com.periut.retroapi.mixin.network;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.periut.retroapi.sound.api.RetroWorldSounds;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Server side: a player's footsteps (and the fizz of a burning player entering water), both played in
 * {@code Entity.move}, go to the other players in range. The walker's own client plays them from its
 * own movement; remote players never run {@code move} on a client, so without this nobody else hears
 * them (vanilla Beta). Mobs are not relayed: every client moves its own copy and steps it itself.
 */
@Mixin(Entity.class)
public class PlayerStepSoundRelayMixin {

	@WrapOperation(method = "move", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/World;playSound(Lnet/minecraft/entity/Entity;Ljava/lang/String;FF)V"))
	private void retroapi$relayPlayerStep(World world, Entity entity, String sound, float volume, float pitch, Operation<Void> original) {
		if (!(entity instanceof PlayerEntity player) || world.isRemote) {
			original.call(world, entity, sound, volume, pitch);
			return;
		}
		Object prev = RetroWorldSounds.beginRelay(player);
		try {
			original.call(world, entity, sound, volume, pitch);
		} finally {
			RetroWorldSounds.endRelay(prev);
		}
	}
}
