package com.periut.retronetwork.warm.mixin;

import com.periut.retroapi.gui.RetroGuis;
import com.periut.retronetwork.warm.WarmGuis;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.screen.ScreenHandler;
import net.ornithemc.osl.core.api.util.NamespacedIdentifier;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Learns which screen a block entity class opens, so warm entries can tell the client (dedicated server only). */
@Mixin(value = RetroGuis.class, remap = false)
public class RetroGuisWarmMixin {
	@Inject(method = "openGUI", at = @At("HEAD"))
	private static void retronetwork$learnGui(PlayerEntity player, NamespacedIdentifier id, Inventory inventory, ScreenHandler container, CallbackInfo ci) {
		// Only a plain click opens early (WarmOpen), so a screen behind a sneaking one says nothing about it.
		if (player != null && player.world != null && !player.world.isRemote && id != null && !player.isSneaking()) {
			WarmGuis.learn(inventory, id.toString());
		}
	}
}
