package com.periut.retroapi.mixin.client;

import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A container keeps the stacks of a mod that is not installed (see {@code register.ItemStackMixin}). They have no
 * {@code Item}, so drawing one, its tooltip or a shift-click on it crashed the game. Such a slot is left blank and is
 * never under the mouse: every slot lookup of HandledScreen goes through {@code isPointOverSlot}.
 */
@Mixin(HandledScreen.class)
public class HandledScreenMissingItemMixin {

	@Unique
	private static boolean retroapi$itemMissing(Slot slot) {
		ItemStack stack = slot.getStack();
		return stack != null && stack.getItem() == null;
	}

	@Inject(method = "drawSlot(Lnet/minecraft/screen/slot/Slot;)V", at = @At("HEAD"), cancellable = true)
	private void retroapi$blankMissingItem(Slot slot, CallbackInfo ci) {
		if (retroapi$itemMissing(slot)) {
			ci.cancel();
		}
	}

	@Inject(method = "isPointOverSlot(Lnet/minecraft/screen/slot/Slot;II)Z", at = @At("HEAD"), cancellable = true)
	private void retroapi$skipMissingItem(Slot slot, int x, int y, CallbackInfoReturnable<Boolean> cir) {
		if (retroapi$itemMissing(slot)) {
			cir.setReturnValue(false);
		}
	}
}
