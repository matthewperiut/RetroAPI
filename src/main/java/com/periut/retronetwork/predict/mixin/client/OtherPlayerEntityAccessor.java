package com.periut.retronetwork.predict.mixin.client;

import net.minecraft.client.network.OtherPlayerEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(OtherPlayerEntity.class)
public interface OtherPlayerEntityAccessor {
	@Accessor("lerpSteps") int retronetwork$getLerpSteps();
}
