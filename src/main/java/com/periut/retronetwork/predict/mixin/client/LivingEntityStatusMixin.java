package com.periut.retronetwork.predict.mixin.client;

import com.periut.retronetwork.predict.client.HitFeedback;
import com.periut.retronetwork.predict.client.HurtTilt;

import net.minecraft.entity.LivingEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Applies the server's hurt status for a hit this client already showed, without playing the hurt sound a
 * second time. Cancels only status 2 for an entity with a predicted hit in the last second.
 */
@Mixin(LivingEntity.class)
public class LivingEntityStatusMixin {

	@Inject(method = "processServerEntityStatus", at = @At("HEAD"), cancellable = true)
	private void retronetwork$confirmPredictedHit(byte status, CallbackInfo ci) {
		if (com.periut.retronetwork.predict.debug.PredictBench.ACTIVE && status == 2) {
			com.periut.retronetwork.predict.RetroPredict.LOGGER.info("[PBENCH] t"
				+ com.periut.retronetwork.predict.client.PredictClient.tickNow() + " hurt status from server e" + ((LivingEntity) (Object) this).id);
			com.periut.retronetwork.predict.debug.PredictBenchCombat.onStatus((LivingEntity) (Object) this);
		}
		if (HitFeedback.confirm((LivingEntity) (Object) this, status)) {
			ci.cancel();
			return;
		}
		if (status == 2) HurtTilt.before((LivingEntity) (Object) this);
	}

	@com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(method = "processServerEntityStatus", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/World;playSound(Lnet/minecraft/entity/Entity;Ljava/lang/String;FF)V"))
	private void retronetwork$statusSound(net.minecraft.world.World world, net.minecraft.entity.Entity entity, String sound, float volume, float pitch,
			com.llamalad7.mixinextras.injector.wrapoperation.Operation<Void> original, byte status) {
		if (!com.periut.retronetwork.predict.client.MobSounds.onStatusSound((LivingEntity) (Object) this, status, sound, volume, pitch)) {
			original.call(world, entity, sound, volume, pitch);
		}
	}

	@Inject(method = "processServerEntityStatus", at = @At("TAIL"))
	private void retronetwork$singleTilt(byte status, CallbackInfo ci) {
		if (status == 2) HurtTilt.after((LivingEntity) (Object) this);
	}
}
