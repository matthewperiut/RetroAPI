package com.periut.retroapi.mixin.client;

import com.periut.retroapi.client.gui.RetroKeys;
import com.periut.retroapi.client.gui.RetroTextField;
import com.periut.retroapi.client.gui.RetroTextFieldHolder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import org.lwjgl.input.Mouse;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Backs beta's text field with a {@link RetroTextField}: a movable cursor, selection (shift, mouse drag,
 * double-click), the clipboard chords and a highlight, instead of a string that only grows and shrinks
 * at its end. World name and seed, server address, and any mod's {@code TextFieldWidget} get it.
 *
 * <p>The widget's own {@code text} stays the source of truth: it is copied into the field before every
 * use and back after every edit, so code that reads or sets it directly keeps working.
 * {@link RetroTextField#enhanceVanillaFields} turns all of this off.
 */
@Mixin(TextFieldWidget.class)
public abstract class TextFieldWidgetMixin extends DrawContext implements RetroTextFieldHolder {
    @Shadow @Final private TextRenderer textRenderer;
    @Shadow @Final private int x;
    @Shadow @Final private int y;
    @Shadow @Final private int width;
    @Shadow @Final private int height;
    @Shadow private String text;
    @Shadow private int maxLength;
    @Shadow public boolean focused;
    @Shadow public boolean enabled;
    @Shadow private Screen parent;

    @Unique
    private RetroTextField retroapi$field;
    /** A left press landed in the box and the button has not been released since. */
    @Unique
    private boolean retroapi$dragging;

    @Override
    public RetroTextField retroapi$getRetroField() {
        if (retroapi$field == null) {
            // Vanilla draws its text 4px in from either edge.
            retroapi$field = new RetroTextField(textRenderer, Math.max(1, width - 8));
        }
        final String current = text == null ? "" : text;
        // Vanilla's 0 means unlimited; text set from code may already be longer than the limit.
        retroapi$field.setMaxLength(Math.max(maxLength > 0 ? maxLength : Short.MAX_VALUE, current.length()));
        if (!current.equals(retroapi$field.getText())) {
            retroapi$field.setText(current);
        }
        return retroapi$field;
    }

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void retroapi$keyPressed(final char character, final int keyCode, final CallbackInfo ci) {
        if (!RetroTextField.enhanceVanillaFields) {
            return;
        }
        ci.cancel();
        if (!enabled || !focused) {
            return;
        }
        // LWJGL 2 reports Tab as the character 9; SDL (retrodragon) only as the key.
        if (character == '\t' || keyCode == RetroKeys.TAB) {
            parent.handleTab();
            return;
        }
        final RetroTextField field = retroapi$getRetroField();
        field.keyPressed(character, keyCode);
        text = field.getText();
    }

    /** Vanilla has just decided focus; a left press in the box also places the cursor. */
    @Inject(method = "mouseClicked", at = @At("TAIL"))
    private void retroapi$placeCursor(final int mouseX, final int mouseY, final int button, final CallbackInfo ci) {
        retroapi$dragging = false;
        if (!RetroTextField.enhanceVanillaFields || !focused || button != 0) {
            return;
        }
        retroapi$getRetroField().click(mouseX - (x + 4), RetroKeys.isShiftDown());
        retroapi$dragging = true;
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void retroapi$tick(final CallbackInfo ci) {
        if (RetroTextField.enhanceVanillaFields) {
            retroapi$getRetroField().tick();
        }
    }

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void retroapi$render(final CallbackInfo ci) {
        if (!RetroTextField.enhanceVanillaFields || !enabled) {
            return;
        }
        ci.cancel();
        final RetroTextField field = retroapi$getRetroField();

        // Beta reports presses and releases, nothing in between: follow a held button frame by frame.
        if (retroapi$dragging) {
            if (Mouse.isButtonDown(0) && focused) {
                final Minecraft minecraft = (Minecraft) FabricLoader.getInstance().getGameInstance();
                if (minecraft != null && minecraft.displayWidth > 0) {
                    final int mouseX = Mouse.getX() * parent.width / minecraft.displayWidth;
                    field.click(mouseX - (x + 4), true);
                }
            } else {
                retroapi$dragging = false;
            }
        }

        fill(x - 1, y - 1, x + width + 1, y + height + 1, 0xFFA0A0A0);
        fill(x, y, x + width, y + height, 0xFF000000);
        field.setFocused(focused);
        field.render(x + 4, y + (height - 8) / 2);
    }
}
