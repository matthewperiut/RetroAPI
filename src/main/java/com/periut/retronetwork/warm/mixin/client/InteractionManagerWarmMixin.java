package com.periut.retronetwork.warm.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.periut.retronetwork.warm.client.WarmOpen;

import net.minecraft.block.Block;
import net.minecraft.client.InteractionManager;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** After a block's client-side {@code onUse} accepted a right click: open its screen from the warm cache. */
@Mixin(InteractionManager.class)
public class InteractionManagerWarmMixin {
	@WrapOperation(method = "interactBlock", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/block/Block;onUse(Lnet/minecraft/world/World;IIILnet/minecraft/entity/player/PlayerEntity;)Z"))
	private boolean retronetwork$openWarm(Block block, World world, int x, int y, int z, PlayerEntity player, Operation<Boolean> original) {
		int meta = world.getBlockMeta(x, y, z);
		boolean used = original.call(block, world, x, y, z, player);
		// A click that turned the block (a wrench on a pipe) is not one that opens its screen.
		if (used && world.isRemote && world.getBlockMeta(x, y, z) == meta) WarmOpen.afterUse(world, x, y, z, player);
		return used;
	}
}
