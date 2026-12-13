package com.periut.retronetwork.predict.mixin.client;

import com.periut.retronetwork.predict.client.ScreenPredictions;

import net.minecraft.block.ChestBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChestBlock.class)
public class ChestBlockPredictMixin {
	/** Reached only once every "a block above stops it" check passed: where the server opens the window. */
	@Inject(method = "onUse", at = @At(value = "FIELD", target = "Lnet/minecraft/world/World;isRemote:Z"))
	private void retronetwork$openChestNow(World world, int x, int y, int z, PlayerEntity player, CallbackInfoReturnable<Boolean> cir) {
		if (world.isRemote && ((Object) this).getClass() == ChestBlock.class) {
			ScreenPredictions.openChest(world, x, y, z, player, ((ChestBlock) (Object) this).id);
		}
	}
}
