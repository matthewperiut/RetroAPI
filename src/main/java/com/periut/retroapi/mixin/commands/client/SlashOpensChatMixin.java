package com.periut.retroapi.mixin.commands.client;

import com.periut.retroapi.client.gui.RetroKeys;
import com.periut.retroapi.commands.client.gui.RetroChatScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.option.GameOptions;
import org.lwjgl.input.Keyboard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Pressing '/' in game opens chat with the slash already typed, as modern versions do.
 *
 * <p>Runs for each key press made with no screen open, just before beta's own chat-key check. The typed
 * character decides, so it is whatever key makes '/' on the player's layout (Shift+7 on German, for
 * one). When no character came with the press (an SDL window that does not attach one while the game
 * has the mouse) the US position of the slash key is the fallback.
 */
@Mixin(Minecraft.class)
public class SlashOpensChatMixin {
    @Shadow
    public Screen currentScreen;
    @Shadow
    public GameOptions options;

    @Shadow
    public void setScreen(final Screen screen) {
    }

    @Inject(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;isWorldRemote()Z", ordinal = 0))
    private void retroapi$slashOpensChat(final CallbackInfo ci) {
        if (currentScreen != null) {
            return;
        }
        final int key = Keyboard.getEventKey();
        final char typed = Keyboard.getEventCharacter();
        final boolean slash = typed == '/' || typed == '\0' && key == RetroKeys.SLASH;
        // Bound to the chat key itself, the slash is beta's to handle.
        if (slash && key != options.chatKey.code) {
            setScreen(RetroChatScreen.openedBySlash());
        }
    }
}
