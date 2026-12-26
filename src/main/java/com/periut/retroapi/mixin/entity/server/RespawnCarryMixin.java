package com.periut.retroapi.mixin.entity.server;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.periut.retroapi.entity.RespawnCarry;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.server.PlayerManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Dedicated-server respawn: see {@link RespawnCarry}. Done before the new inventory is sent out. */
@Mixin(PlayerManager.class)
public class RespawnCarryMixin {

	@ModifyExpressionValue(
		method = "respawnPlayer",
		at = @At(value = "NEW",
			target = "(Lnet/minecraft/server/MinecraftServer;Lnet/minecraft/world/World;Ljava/lang/String;Lnet/minecraft/server/network/ServerPlayerInteractionManager;)Lnet/minecraft/entity/player/ServerPlayerEntity;"))
	private ServerPlayerEntity retroapi$carryAcrossRespawn(ServerPlayerEntity fresh,
			@Local(argsOnly = true) ServerPlayerEntity dead) {
		RespawnCarry.carry(dead, fresh);
		return fresh;
	}
}
