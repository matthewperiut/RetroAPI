package com.periut.retroapi.mixin.movement.client;

import com.periut.retroapi.movement.api.EntitySprinting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.entity.player.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import static com.periut.retroapi.movement.RetroMovement.lastMovementFovMultiplier;
import static com.periut.retroapi.movement.RetroMovement.movementFovMultiplier;

@Mixin(GameRenderer.class)
public class GameRendererMixinCaptureVar {
    @Shadow private Minecraft client;

    @Inject(method = "updateCamera", at = @At("HEAD"))
    void tick(CallbackInfo ci) {
        updateMovementFovMultiplier();
    }

    /** Eases the FOV multiplier towards 1.15 while sprinting, 1 otherwise. */
    @Unique
    private void updateMovementFovMultiplier() {
        ClientPlayerEntity player = (ClientPlayerEntity) client.camera;
        float target = ((EntitySprinting) (Object) player).isSprinting() ? 1.15f : 1.f;
        lastMovementFovMultiplier = movementFovMultiplier;
        movementFovMultiplier += (target - movementFovMultiplier) * 0.5f;
    }
}
