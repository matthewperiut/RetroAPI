package com.periut.retroapi.mixin.gamemode.client;

import com.periut.retroapi.gamemode.RetroGameMode;
import com.periut.retroapi.gamemode.RetroGameModes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.entity.player.PlayerEntity;
import net.fabricmc.loader.api.FabricLoader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A spectator is invisible to everyone but themselves.
 *
 * <p>Deliberately not {@code require = 0}: if the signature ever moves this should fail loudly at
 * load rather than silently leave spectators visible.
 *
 * <p>Beta has no invisibility of any kind, so the renderer is simply told to draw nothing. The
 * player's own body is exempt: beta only draws it in third person, where seeing yourself is the point.
 */
@Mixin(PlayerEntityRenderer.class)
public class SpectatorRenderMixin {

	@Inject(method = "render(Lnet/minecraft/entity/player/PlayerEntity;DDDFF)V", at = @At("HEAD"), cancellable = true)
	private void retroapi$hideSpectators(PlayerEntity player, double x, double y, double z, float yaw, float delta, CallbackInfo ci) {
		if (player != null && RetroGameModes.get(player) == RetroGameMode.SPECTATOR && player != self()) {
			ci.cancel();
		}
	}

	private static PlayerEntity self() {
		Object game = FabricLoader.getInstance().getGameInstance();
		return game instanceof Minecraft minecraft ? minecraft.player : null;
	}
}
