package com.periut.retroapi.mixin.minecart;

import com.llamalad7.mixinextras.sugar.Local;
import com.periut.retroapi.minecart.RetroMinecart;
import net.minecraft.entity.vehicle.MinecartEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Calls {@link com.periut.retroapi.minecart.RailHook} for {@link RetroMinecart}s on a rail. Target: the second
 * {@code this.type} read in {@code tick()}, the furnace-push update inside the on-rail branch. It sits after the
 * cart has moved along the rail and before the powered-rail boost, matching Forge's
 * {@code onMinecartPass} call site. Int locals 0..2 are the rail block x, y (already lowered onto the rail), z.
 * Vanilla carts return at the instanceof check in {@code dispatchRailHook}.
 */
@Mixin(MinecartEntity.class)
public abstract class MinecartRailHookMixin {

	@Inject(
		method = "tick",
		at = @At(value = "FIELD", target = "Lnet/minecraft/entity/vehicle/MinecartEntity;type:I", opcode = 180, ordinal = 1)
	)
	private void retroapi$railHook(CallbackInfo ci,
			@Local(ordinal = 0) int railX, @Local(ordinal = 1) int railY, @Local(ordinal = 2) int railZ) {
		if ((Object) this instanceof RetroMinecart) {
			RetroMinecart.dispatchRailHook((MinecartEntity) (Object) this, railX, railY, railZ);
		}
	}
}
