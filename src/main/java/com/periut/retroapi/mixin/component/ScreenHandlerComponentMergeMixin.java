package com.periut.retroapi.mixin.component;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.periut.retroapi.component.ComponentMerge;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Slot clicks and shift-click insertion decide "same item" by comparing {@code itemId} (and damage).
 * A stack whose RetroAPI components differ from the one it is compared with reads as a different id
 * here, so the click swaps instead of merging and shift-click looks for another slot: no component
 * data is lost by stacking.
 */
@Mixin(ScreenHandler.class)
public class ScreenHandlerComponentMergeMixin {

	/** Clicking with a cursor stack onto a slot stack: compare the slot stack with the cursor. */
	@WrapOperation(
		method = "onSlotClick",
		at = @At(value = "FIELD", target = "Lnet/minecraft/item/ItemStack;itemId:I", opcode = org.objectweb.asm.Opcodes.GETFIELD))
	private int retroapi$clickIdWithComponents(ItemStack stack, Operation<Integer> original,
			@Local(argsOnly = true) PlayerEntity player) {
		int id = original.call(stack);
		ItemStack cursor = player == null || player.inventory == null ? null : player.inventory.getCursorStack();
		if (cursor != null && stack != cursor && !ComponentMerge.sameComponents(stack, cursor)) {
			return ~id;
		}
		return id;
	}

	/** Shift-click: a slot stack only takes the moved stack if their components match. */
	@WrapOperation(
		method = "insertItem",
		at = @At(value = "FIELD", target = "Lnet/minecraft/item/ItemStack;itemId:I", opcode = org.objectweb.asm.Opcodes.GETFIELD))
	private int retroapi$insertIdWithComponents(ItemStack slotStack, Operation<Integer> original,
			@Local(argsOnly = true) ItemStack moving) {
		int id = original.call(slotStack);
		if (slotStack != moving && !ComponentMerge.sameComponents(slotStack, moving)) {
			return ~id;
		}
		return id;
	}
}
