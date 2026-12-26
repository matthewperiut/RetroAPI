package com.periut.retroapi.mixin.entity.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.periut.retroapi.entity.RespawnCarry;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** Singleplayer respawn: see {@link RespawnCarry}. On a server the server does it and sends the result. */
@Mixin(Minecraft.class)
public class RespawnCarryMixin {

	@Shadow public World world;
	@Shadow public ClientPlayerEntity player;

	/** {@code this.player} is still the dead player here: the new one is assigned after this returns. */
	@ModifyExpressionValue(
		method = "respawnPlayer",
		at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/InteractionManager;createPlayer(Lnet/minecraft/world/World;)Lnet/minecraft/entity/player/PlayerEntity;"))
	private PlayerEntity retroapi$carryAcrossRespawn(PlayerEntity fresh) {
		if (this.player != null && !this.world.isRemote) {
			RespawnCarry.carry(this.player, fresh);
		}
		return fresh;
	}
}
