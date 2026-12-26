package com.periut.retroapi.mixin.movement.client;

import com.periut.retroapi.movement.api.EntitySwimming;
import net.minecraft.client.Minecraft;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.entity.LivingEntity;
import org.lwjgl.opengl.GL11;
import org.lwjgl.util.glu.GLU;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import static com.periut.retroapi.movement.RetroMovement.lastMovementFovMultiplier;
import static com.periut.retroapi.movement.RetroMovement.movementFovMultiplier;

@Mixin(value = GameRenderer.class, priority = 900)
public abstract class GameRendererMixin {
    @Shadow
    protected abstract float getFov(float f);

    @Shadow
    private Minecraft client;

    @Shadow
    private float viewDistance;

    /**
     * Beta puts the camera at {@code y - (standingEyeHeight - 1.62)} so that entities with a
     * different eye-height convention (OtherPlayerEntity pins it to 0) still frame at 1.62 above
     * the feet. That normalisation would exactly cancel the swimming pose; reporting the standing
     * height turns the correction into a no-op, which puts the camera on the swimming eye at 0.4
     * above the feet, where modern Minecraft has it.
     */
    @WrapOperation(
            method = "applyCameraTransform",
            at = @At(value = "FIELD", target = "Lnet/minecraft/entity/LivingEntity;standingEyeHeight:F", opcode = Opcodes.GETFIELD)
    )
    private float retroapi$swimCameraEyeHeight(LivingEntity camera, Operation<Float> original) {
        return ((EntitySwimming) camera).isVisuallySwimming() ? 1.62F : original.call(camera);
    }

    @WrapOperation(method = "renderWorld", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/GameRenderer;getFov(F)F"), require = 0)
    public float redirectToCustomFov(GameRenderer instance, float value, Operation<Float> original) {
        // The game's own answer (which other mods may have changed), times the movement effect.
        return original.call(instance, value) * (lastMovementFovMultiplier + (movementFovMultiplier - lastMovementFovMultiplier) * value);
    }

    @Unique
    public float getFovMultiplier(float f, boolean isHand) {
        float fov = getFov(f);
        return isHand ? fov : fov * (lastMovementFovMultiplier + (movementFovMultiplier - lastMovementFovMultiplier) * f);
    }

    @Inject(method = "renderFirstPersonHand", at = @At(value = "HEAD"))
    public void adjustHandFov(float f, int i, CallbackInfo ci) {
        GL11.glMatrixMode(GL11.GL_PROJECTION);
        GL11.glLoadIdentity();
        GLU.gluPerspective(getFovMultiplier(f, true), (float) client.displayWidth / (float) client.displayHeight, 0.05F, viewDistance * 2.0F);
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
    }
}
