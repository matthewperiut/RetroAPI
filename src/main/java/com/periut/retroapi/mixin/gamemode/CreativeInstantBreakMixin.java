package com.periut.retroapi.mixin.gamemode;

import com.periut.retroapi.gamemode.RetroGameMode;
import com.periut.retroapi.gamemode.RetroGameModes;
import net.minecraft.block.Block;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Creative breaks everything in one tick, which is what modern means by creative.
 *
 * <p>Large break strength alone is not enough: beta divides it by the block's hardness AND by 100
 * rather than 30 without the right tool, so obsidian and ores would still take several ticks. Modern
 * simply destroys the block when the player has infinite materials, so progress here is "all of it".
 *
 * <p>Common code on purpose: the server recomputes the progress from its own copy of this method
 * before agreeing a block is gone, so both sides must reach the same answer.
 *
 * <p>Unbreakable blocks (hardness below zero: bedrock, RetroAPI's command blocks) are included, as in
 * modern - do not skip them, or a creative player cannot break a command block they just placed.
 */
@Mixin(Block.class)
public class CreativeInstantBreakMixin {
	@Shadow protected float hardness;

	@Inject(method = "getHardness(Lnet/minecraft/entity/player/PlayerEntity;)F",
		at = @At("HEAD"), cancellable = true)
	private void retroapi$creativeBreaksInstantly(PlayerEntity player, CallbackInfoReturnable<Float> cir) {
		if (player != null && RetroGameModes.get(player) == RetroGameMode.CREATIVE) {
			cir.setReturnValue(1.0F);
		}
	}
}
