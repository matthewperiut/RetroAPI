package com.periut.retroapi.mixin.component;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.periut.retroapi.component.ComponentSync;

import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Slot-change detection compares id, count and damage only, so a stack whose RetroAPI components
 * changed (and nothing else) was never resent. Also compare the components here: the tracked copy
 * gets the new components (copy() carries them) and the normal slot update goes out once.
 * Only this call site: the click-ack check compares against a client stack sent without components.
 */
@Mixin(ScreenHandler.class)
public class ScreenHandlerComponentSyncMixin {

	@WrapOperation(
		method = "sendContentUpdates",
		at = @At(value = "INVOKE",
			target = "Lnet/minecraft/item/ItemStack;areEqual(Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ItemStack;)Z"))
	private boolean retroapi$compareComponents(ItemStack tracked, ItemStack current, Operation<Boolean> original) {
		return original.call(tracked, current) && ComponentSync.sameComponents(tracked, current);
	}
}
