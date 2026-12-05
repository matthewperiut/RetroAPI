package com.periut.retrotweaks.mixin.entity;

import com.periut.retrotweaks.config.Config;

import com.periut.retrotweaks.mixin.client.MinecraftAccessor;

import net.minecraft.client.Minecraft;
import net.minecraft.client.network.MultiplayerClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;

import org.lwjgl.input.Keyboard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Ctrl + the drop key throws the whole stack rather than one item. From InventoryTweaks.
 *
 * <p>Done as two synthetic slot clicks - pick the stack up, then click outside the window - so a
 * vanilla server understands it without a new packet.
 *
 * <p>Targets both PlayerEntity (singleplayer) and MultiplayerClientPlayerEntity, whose
 * dropSelectedItem is a full override that never calls super.
 */
@Mixin({MultiplayerClientPlayerEntity.class, PlayerEntity.class})
public class PlayerDropStackMixin {

	@Inject(method = "dropSelectedItem", at = @At("HEAD"), cancellable = true)
	private void retrotweaks$dropWholeStack(CallbackInfo ci) {
		if (!Config.INVENTORY.modern.ctrlDropWholeStack) return;
		if (!Keyboard.isKeyDown(Keyboard.KEY_LCONTROL) && !Keyboard.isKeyDown(Keyboard.KEY_RCONTROL)) return;

		Minecraft minecraft = MinecraftAccessor.retrotweaks$getInstance();
		if (minecraft == null || minecraft.player == null || minecraft.interactionManager == null) return;

		PlayerEntity player = (PlayerEntity) (Object) this;
		// 36 is where the hotbar starts in the player screen handler; -999 means "outside the window".
		minecraft.interactionManager.clickSlot(0, 36 + player.inventory.selectedSlot, 0, false, minecraft.player);
		minecraft.interactionManager.clickSlot(0, -999, 0, false, minecraft.player);
		ci.cancel();
	}
}
