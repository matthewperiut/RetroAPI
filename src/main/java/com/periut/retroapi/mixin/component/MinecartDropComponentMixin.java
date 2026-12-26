package com.periut.retroapi.mixin.component;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.periut.retroapi.component.ComponentNbt;
import com.periut.retroapi.component.RetroComponentHolder;

import net.minecraft.entity.vehicle.MinecartEntity;
import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** {@link ContainerDropComponentMixin} for a chest minecart, which spills in both of these methods. */
@Mixin(MinecartEntity.class)
public class MinecartDropComponentMixin {

	@ModifyExpressionValue(
		method = {"damage", "markDead"},
		at = @At(value = "NEW", target = "(III)Lnet/minecraft/item/ItemStack;"))
	private ItemStack retroapi$dropWithComponents(ItemStack dropped, @Local ItemStack source) {
		RetroComponentHolder src = (RetroComponentHolder) (Object) source;
		ComponentNbt.copyTo((RetroComponentHolder) (Object) dropped, src.retroapi$components(),
			src.retroapi$unknownComponents());
		return dropped;
	}
}
