package com.periut.retronetwork.predict.mixin.client;

import net.minecraft.entity.LivingEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(LivingEntity.class)
public interface LivingEntityInvoker {
	@Invoker("getHurtSound") String retronetwork$getHurtSound();
	@Invoker("getSoundVolume") float retronetwork$getSoundVolume();
	@Accessor("bodyTrackingIncrements") int retronetwork$getLerpSteps();
}
