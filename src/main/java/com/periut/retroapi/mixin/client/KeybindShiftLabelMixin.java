package com.periut.retroapi.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.periut.retroapi.client.input.RetroKeyBindings;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.KeyBinding;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** A binding used with Shift reads "Shift + Z" on the controls screen (RetroKeyBindings). */
@Mixin(GameOptions.class)
public class KeybindShiftLabelMixin {
	@Shadow
	public KeyBinding[] allKeys;

	@ModifyReturnValue(method = "getKeybindKey", at = @At("RETURN"))
	private String retroapi$shiftLabel(String key, int index) {
		return index >= 0 && index < this.allKeys.length && RetroKeyBindings.requiresShift(this.allKeys[index]) ? "Shift + " + key : key;
	}
}
