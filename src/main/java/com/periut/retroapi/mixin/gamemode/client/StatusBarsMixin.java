package com.periut.retroapi.mixin.gamemode.client;

import com.periut.retroapi.gamemode.RetroGameModes;
import net.minecraft.client.InteractionManager;
import net.minecraft.client.Minecraft;
import net.fabricmc.loader.api.FabricLoader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * No hearts, armour or air bubbles in creative or spectator.
 *
 * <p>Beta asks {@code InteractionManager.canBeRendered()} before drawing the whole status-bar block
 * (the same hook as modern's {@code hasStatusBars}), so answering it is the entire change.
 */
@Mixin(InteractionManager.class)
public class StatusBarsMixin {

	@Inject(method = "canBeRendered", at = @At("HEAD"), cancellable = true)
	private void retroapi$hideStatusBarsInCreative(CallbackInfoReturnable<Boolean> cir) {
		Object game = FabricLoader.getInstance().getGameInstance();
		if (game instanceof Minecraft minecraft && minecraft.player != null
			&& RetroGameModes.get(minecraft.player.name).isInvulnerable()) {
			cir.setReturnValue(false);
		}
	}
}
