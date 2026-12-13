package com.periut.retronetwork.predict.mixin.client;

import net.minecraft.entity.projectile.FishingBobberEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Reeling in on the multiplayer client. A vanilla client never gets here (its bobbers have no owner, so the rod
 * never sees a {@code fishHook}); with a predicted cast it does, and the vanilla body would then pull the hooked
 * entity and spawn a caught fish on the client. Here it only takes the bobber away; the catch, the pull and the
 * rod's damage come from the server.
 */
@Mixin(FishingBobberEntity.class)
public class FishingBobberReelGhostMixin {
	@Inject(method = "use", at = @At("HEAD"), cancellable = true)
	private void retronetwork$reelLocally(CallbackInfoReturnable<Integer> cir) {
		FishingBobberEntity self = (FishingBobberEntity) (Object) this;
		if (self.world == null || !self.world.isRemote) return;
		// Out of the world for good: a server copy that was only marked dead would be re-added by ClientWorld.
		self.world.remove(self);
		if (self.owner != null && self.owner.fishHook == self) self.owner.fishHook = null;
		cir.setReturnValue(0);
	}
}
