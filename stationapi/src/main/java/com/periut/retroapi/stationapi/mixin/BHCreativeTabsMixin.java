package com.periut.retroapi.stationapi.mixin;

import com.periut.retroapi.stationapi.BHCreativeCompat;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Posts BHCreative's tab event where BHCreative did: right after the client's {@code init}. */
@Mixin(Minecraft.class)
public class BHCreativeTabsMixin {
	@Inject(method = "run", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;init()V", shift = At.Shift.AFTER))
	private void retroapi$registerBHCreativeTabs(CallbackInfo ci) {
		BHCreativeCompat.fire();
	}
}
