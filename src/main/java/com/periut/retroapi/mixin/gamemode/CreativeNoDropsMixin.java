package com.periut.retroapi.mixin.gamemode;

import com.periut.retroapi.gamemode.RetroGameMode;
import com.periut.retroapi.gamemode.RetroGameModes;
import net.minecraft.block.Block;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Breaking a block in creative drops nothing, as in modern.
 *
 * <p>{@code Block.afterBreak} is where beta drops the items and both sides run it after a player
 * mines a block, so this covers the client's break path and the server's {@code tryBreakBlock} alike.
 * Breaks without a player (explosions, {@code /setblock destroy}, pistons) still drop normally.
 */
@Mixin(Block.class)
public class CreativeNoDropsMixin {

	@Inject(method = "afterBreak", at = @At("HEAD"), cancellable = true)
	private void retroapi$noCreativeDrops(World world, PlayerEntity player, int x, int y, int z, int meta, CallbackInfo ci) {
		if (player != null && RetroGameModes.get(player) == RetroGameMode.CREATIVE) {
			ci.cancel();
		}
	}
}
