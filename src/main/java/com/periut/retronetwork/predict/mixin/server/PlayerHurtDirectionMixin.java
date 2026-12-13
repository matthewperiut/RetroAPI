package com.periut.retronetwork.predict.mixin.server;

import com.periut.retronetwork.predict.PredictChannels;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.world.World;
import net.ornithemc.osl.networking.api.server.ServerPlayNetworking;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Sends a hurt player its hurt direction ({@link PredictChannels#HURT}), as modern's
 * {@code ClientboundHurtAnimationPacket} does: Beta's server computes {@code damagedSwingDir} in {@code damage()}
 * (toward the attacker, or 0/180 at random without one) but only singleplayer ever draws it.
 */
@Mixin(LivingEntity.class)
public class PlayerHurtDirectionMixin {

	@Unique private boolean retronetwork$hurt;

	/** The new-hurt branch: the status 2 that starts the client's tilt goes out here. */
	@Inject(method = "damage", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/World;broadcastEntityEvent(Lnet/minecraft/entity/Entity;B)V"))
	private void retronetwork$hurtStarted(Entity source, int amount, CallbackInfoReturnable<Boolean> cir) {
		this.retronetwork$hurt = true;
	}

	/** After damagedSwingDir is set (it is computed after the status goes out). */
	@Inject(method = "damage", at = @At("RETURN"))
	private void retronetwork$sendDirection(Entity source, int amount, CallbackInfoReturnable<Boolean> cir) {
		if (!this.retronetwork$hurt) return;
		this.retronetwork$hurt = false;
		if (!((Object) this instanceof ServerPlayerEntity player)) return;
		if (!ServerPlayNetworking.isPlayReady(player, PredictChannels.PREDICT_ACK)) return;
		final float dir = player.damagedSwingDir;
		ServerPlayNetworking.send(player, PredictChannels.PREDICT_ACK, out -> {
			out.writeVarInt(PredictChannels.HURT);
			out.writeVarInt(0);
			out.writeFloat(dir);
		});
	}
}
