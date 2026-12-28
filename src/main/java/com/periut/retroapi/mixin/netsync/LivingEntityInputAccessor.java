package com.periut.retroapi.mixin.netsync;

import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** A rider's controls, for carrying them to the server. */
@Mixin(LivingEntity.class)
public interface LivingEntityInputAccessor {
	@Accessor("jumping")
	boolean retroapi$jumping();

	@Accessor("jumping")
	void retroapi$setJumping(boolean jumping);

	@Accessor("sidewaysSpeed")
	float retroapi$sidewaysSpeed();

	@Accessor("sidewaysSpeed")
	void retroapi$setSidewaysSpeed(float speed);

	@Accessor("forwardSpeed")
	float retroapi$forwardSpeed();

	@Accessor("forwardSpeed")
	void retroapi$setForwardSpeed(float speed);
}
