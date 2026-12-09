package com.periut.retroapi.mixin.network;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.periut.retroapi.sound.api.RetroWorldSounds;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerInteractionManager;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;

/**
 * A player's right click: sounds played while the server handles it (placing a block, using an item,
 * using a block) go to every player in range <b>except</b> that player, whose own client ran the same
 * code and already played them (modern {@code level.playSound(player, ...)}). Server-only branches in
 * that code that the actor must also hear use {@link RetroWorldSounds#playToAll}, which overrides this.
 */
@Mixin(ServerPlayerInteractionManager.class)
public class ServerSoundActorMixin {

	@WrapMethod(method = "interactItem")
	private boolean retroapi$relayUseSounds(PlayerEntity player, World world, ItemStack stack, Operation<Boolean> original) {
		Object prev = RetroWorldSounds.beginRelay(player);
		try {
			return original.call(player, world, stack);
		} finally {
			RetroWorldSounds.endRelay(prev);
		}
	}

	@WrapMethod(method = "interactBlock")
	private boolean retroapi$relayPlaceSounds(PlayerEntity player, World world, ItemStack stack, int x, int y, int z, int side, Operation<Boolean> original) {
		Object prev = RetroWorldSounds.beginRelay(player);
		try {
			return original.call(player, world, stack, x, y, z, side);
		} finally {
			RetroWorldSounds.endRelay(prev);
		}
	}
}
