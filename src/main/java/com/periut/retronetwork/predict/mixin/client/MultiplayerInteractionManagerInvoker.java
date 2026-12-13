package com.periut.retronetwork.predict.mixin.client;

import net.minecraft.client.MultiplayerInteractionManager;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(MultiplayerInteractionManager.class)
public interface MultiplayerInteractionManagerInvoker {
	@Invoker("updateSelectedSlot") void retronetwork$updateSelectedSlot();
}
