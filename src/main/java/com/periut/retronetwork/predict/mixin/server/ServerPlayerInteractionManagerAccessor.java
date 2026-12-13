package com.periut.retronetwork.predict.mixin.server;

import net.minecraft.server.network.ServerPlayerInteractionManager;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ServerPlayerInteractionManager.class)
public interface ServerPlayerInteractionManagerAccessor {
	@Accessor("mining") boolean retronetwork$isMining();
	@Accessor("miningX") int retronetwork$getMiningX();
	@Accessor("miningY") int retronetwork$getMiningY();
	@Accessor("miningZ") int retronetwork$getMiningZ();
}
