package com.periut.retroapi.mixin.commands.client;

import com.periut.retroapi.commands.builtin.NoclipCommand;
import com.periut.retroapi.gamemode.RetroFlight;
import com.periut.retroapi.mixin.commands.access.InGameHudAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.PlayerInventory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.entity.player.ClientPlayerEntity;

/**
 * Makes the scroll wheel a throttle while noclip is on.
 *
 * <p>A {@link WrapOperation} on the hotbar scroll rather than an injection into the mouse loop: it takes over
 * exactly the one thing the wheel does in beta and leaves the rest of that loop - the discrete-scroll option,
 * the button events - untouched. Scrolling still changes the held item as soon as flight is off.
 *
 * <p>The readout goes to the HUD's transient overlay line rather than to chat, because a wheel produces a
 * dozen events in a spin and a dozen chat lines would be worse than no readout at all.
 */
@Mixin(Minecraft.class)
public abstract class NoclipScrollMixin {

    @Shadow public ClientPlayerEntity player;
    @Shadow public InGameHud inGameHud;

    @WrapOperation(
            method = "tick",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/entity/player/PlayerInventory;scrollInHotbar(I)V"
            ),
            require = 0
    )
    private void retroapi$scrollSpeed(PlayerInventory inventory, int amount, Operation<Void> original) {
        // Creative flight deliberately does NOT take the wheel (it would make the hotbar unusable);
        // only spectator and /noclip use it as a throttle, as in modern.
        if (this.player == null || !RetroFlight.ignoresBlocks(this.player.name)) {
            original.call(inventory, amount);
            return;
        }

        // Scroll up is a positive wheel delta and means faster, which is the way round every other
        // scroll-as-throttle works.
        double factor = amount > 0 ? NoclipCommand.SPEED_STEP : 1.0 / NoclipCommand.SPEED_STEP;
        double speed = NoclipCommand.changeSpeed(this.player.name, factor);
        String message = speed < 0.0
                ? "Flight speed " + NoclipCommand.format(NoclipCommand.speed(this.player.name)) + "x (limit)"
                : "Flight speed " + NoclipCommand.format(speed) + "x";

        if (this.inGameHud != null) {
            InGameHudAccessor overlay = (InGameHudAccessor) this.inGameHud;
            overlay.spc$setOverlayMessage(message);
            overlay.spc$setOverlayRemaining(40);
            overlay.spc$setOverlayTinted(false);
        }
    }
}
