package com.periut.retronetwork.chunk.mixin.server;

import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.ServerPlayerEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(ServerPlayerEntity.class)
public interface ServerPlayerEntityInvoker {
	@Invoker("updateBlockEntity")
	void retronetwork$updateBlockEntity(BlockEntity blockEntity);
}
