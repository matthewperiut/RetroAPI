/*
 * Companion to ArmorStatsMixin's modernArmorDefensePoints (from MiscTweaks): makes the HUD armor
 * bar (PlayerInventory.getTotalArmorDurability()) reflect protection points alone, by reading
 * every armor piece's damage as 0 so the wear term of vanilla's formula drops out.
 */
package com.periut.retrotweaks.mixin.entity;

import com.periut.retrotweaks.config.Config;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PlayerInventory.class)
public abstract class PlayerInventoryArmorMixin {

	@WrapOperation(
			method = "getTotalArmorDurability",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/item/ItemStack;getDamage2()I")
	)
	private int retrotweaks$modernArmorDurability(ItemStack instance, Operation<Integer> original) {
		return Config.EQUIPMENT.modernArmorDefensePoints ? 0 : original.call(instance);
	}
}
