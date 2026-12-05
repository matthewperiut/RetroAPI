package com.periut.retroapi.mixin.gamemode.client;

import com.periut.retroapi.gamemode.RetroGameMode;
import com.periut.retroapi.gamemode.RetroGameModes;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.SingleplayerInteractionManager;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * One break at a time while the button is held in creative - the singleplayer half.
 *
 * <p>See {@link CreativeBreakCadenceMpMixin} for why this method stands down in creative.
 *
 * <p>Split from its multiplayer twin because each manager declares the method separately.
 */
@Mixin(SingleplayerInteractionManager.class)
public class CreativeBreakCadenceSpMixin {

	@Inject(method = "processBlockBreakingAction", at = @At("HEAD"), cancellable = true)
	private void retroapi$creativeCadence(int x, int y, int z, int side, CallbackInfo ci) {
		final PlayerEntity player = retroapi$player();
		if (player != null && RetroGameModes.get(player) == RetroGameMode.CREATIVE) {
			ci.cancel();
		}
	}

	private static PlayerEntity retroapi$player() {
		final Object game = FabricLoader.getInstance().getGameInstance();
		return game instanceof Minecraft minecraft ? minecraft.player : null;
	}
}
