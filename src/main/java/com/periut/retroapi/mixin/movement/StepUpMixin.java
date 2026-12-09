package com.periut.retroapi.mixin.movement;

import com.periut.retroapi.gamerule.RetroGameRules;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * Smooth stair climbing, as in release Minecraft.
 *
 * <p>Beta (and 1.0) only lets an entity auto-step when {@code cameraOffset < 0.05F}. Stepping onto a
 * half block (a stair's lower half, a slab) adds about 0.51 to that offset, which decays by x0.4 per
 * move, so the next step is refused for two ticks. The two halves of a stair are only half a block
 * apart: at walking speed (0.22 blocks/tick) and especially sprinting speed (0.29) the next step comes
 * sooner than that, so the player runs into the stair face, has its velocity zeroed and (sprinting)
 * loses the sprint, on every stair. 1.12's {@code Entity.move} has no such condition at all - only
 * {@code stepHeight > 0 && (onGround || landing) && horizontal collision} - and neither does modern.
 *
 * <p>The camera smoothing that offset drives is kept: it simply keeps accumulating while climbing.
 * The bound is raised to 0.5 instead of removed, so even back-to-back steps onto odd block heights
 * cannot push the eye far enough below the head ({@code y - minY < 0.1}) for a server to call it an
 * illegal stance. Sprinting up stairs never gets near it (measured: at most 0.25 at this check, 0.61 just after a step).
 *
 * <p>Only for players, and only while the {@code sprinting} game rule is on, so plain beta keeps
 * beta's stepping. (The server never auto-steps a player itself: ServerPlayerEntity has stepHeight 0.)
 */
@Mixin(Entity.class)
public abstract class StepUpMixin {
    @ModifyConstant(method = "move", constant = @Constant(floatValue = 0.05F))
    private float retroapi$smoothStepUp(float stepCooldown) {
        if ((Object) this instanceof PlayerEntity && RetroGameRules.getBoolean(RetroGameRules.SPRINTING)) {
            return 0.5F;
        }

        return stepCooldown;
    }
}
