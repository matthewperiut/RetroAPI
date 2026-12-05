package com.periut.retrotweaks.mixin.entity;

import com.periut.retrotweaks.config.Config;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Step assist and fence jumping. From UniTweaks.
 *
 * <p>Step height is set every tick, so toggling the option takes effect immediately and sneaking
 * drops it back to vanilla.
 */
@Mixin(PlayerEntity.class)
public abstract class PlayerMovementMixin extends Entity {

	protected PlayerMovementMixin(World world) {
		super(world);
	}

	@Inject(method = "tick", at = @At("HEAD"))
	private void retrotweaks$stepAssist(CallbackInfo ci) {
		this.stepHeight = Config.GAMEPLAY.stepAssist && !this.isSneaking() ? 1.0F : 0.5F;
	}

	@Inject(method = "jump", at = @At("TAIL"))
	private void retrotweaks$fenceJump(CallbackInfo ci) {
		// A jump clears a 1.5-block fence less a rounding error; this nudge closes the gap.
		if (Config.GAMEPLAY.fenceJumping) this.velocityY += 0.002F;
	}
}
