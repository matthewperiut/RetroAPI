package com.periut.retroapi.mixin.gamemode.client;

import com.periut.retroapi.gamemode.RetroGameMode;
import com.periut.retroapi.gamemode.RetroGameModes;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MultiplayerInteractionManager;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * One break at a time while the button is held in creative - the multiplayer half.
 *
 * <p>Beta breaks a held-down block through <b>two</b> paths, and a one-hit creative break is hit by
 * both: {@code Minecraft.tick} re-fires {@code handleMouseClick} every {@code tps / 4} (five) ticks,
 * which reaches {@code attackBlock}; and {@code handleMouseDown} calls
 * {@code processBlockBreakingAction} EVERY tick, which for a one-hit block also ends at
 * {@code attackBlock}. Two breakers at different rates give a fast, uneven rhythm.
 *
 * <p>So in creative this method does nothing and the five-tick click repeat is the whole cadence,
 * within a tick of modern's {@code destroyDelay = 5}. Survival is untouched, and breaking particles
 * still come because {@code handleMouseDown} spawns those itself.
 *
 * <p>Split from its singleplayer twin because each manager declares the method separately.
 */
@Mixin(MultiplayerInteractionManager.class)
public class CreativeBreakCadenceMpMixin {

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
