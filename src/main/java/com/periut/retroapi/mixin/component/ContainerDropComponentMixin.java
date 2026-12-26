package com.periut.retroapi.mixin.component;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.periut.retroapi.component.ComponentNbt;
import com.periut.retroapi.component.RetroComponentHolder;

import net.minecraft.block.ChestBlock;
import net.minecraft.block.DispenserBlock;
import net.minecraft.block.FurnaceBlock;
import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A broken chest, dispenser or furnace drops {@code new ItemStack(id, count, damage)} for each stack
 * inside, which loses the data components (a filled backpack came out empty). Copy them over, as
 * {@link PlayerInventoryComponentMixin} does for pickup.
 */
@Mixin({ChestBlock.class, DispenserBlock.class, FurnaceBlock.class})
public class ContainerDropComponentMixin {

	@ModifyExpressionValue(
		method = "onBreak",
		at = @At(value = "NEW", target = "(III)Lnet/minecraft/item/ItemStack;"))
	private ItemStack retroapi$dropWithComponents(ItemStack dropped, @Local ItemStack source) {
		RetroComponentHolder src = (RetroComponentHolder) (Object) source;
		ComponentNbt.copyTo((RetroComponentHolder) (Object) dropped, src.retroapi$components(),
			src.retroapi$unknownComponents());
		return dropped;
	}
}
