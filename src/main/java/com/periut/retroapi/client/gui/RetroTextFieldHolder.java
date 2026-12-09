package com.periut.retroapi.client.gui;

/**
 * Implemented by beta's {@code TextFieldWidget}: the {@link RetroTextField} that does its editing, for
 * screens that want more than the widget exposes, such as a placeholder:
 *
 * <pre>{@code
 * ((RetroTextFieldHolder) nameField).retroapi$getRetroField().setHint("Minecraft Server");
 * }</pre>
 */
public interface RetroTextFieldHolder {
    RetroTextField retroapi$getRetroField();
}
