package com.periut.retronetwork.warm.mixin;

import net.minecraft.block.entity.FurnaceBlockEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** The furnace's private recipe check, for the client-side furnace model. */
@Mixin(FurnaceBlockEntity.class)
public interface FurnaceModelInvoker {
	@Invoker("canAcceptRecipeOutput")
	boolean retronetwork$canSmelt();
}
