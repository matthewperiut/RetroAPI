package com.periut.retronetwork.tracking.mixin.server;

import net.minecraft.server.MinecraftServer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(MinecraftServer.class)
public interface MinecraftServerTicksAccessor {
	@Accessor("ticks")
	int retronetwork$getTicks();
}
