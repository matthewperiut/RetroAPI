package com.periut.retroapi.client.input;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.client.option.KeyBinding;

/** Key bindings only used together with Shift: the controls screen shows them as "Shift + Z". */
public final class RetroKeyBindings {
	private static final Set<KeyBinding> SHIFT = Collections.newSetFromMap(new WeakHashMap<>());

	private RetroKeyBindings() {
	}

	/** Marks a binding as pressed with Shift; the mod still checks Shift itself. Returns the binding. */
	public static KeyBinding requireShift(KeyBinding binding) {
		SHIFT.add(binding);
		return binding;
	}

	public static boolean requiresShift(KeyBinding binding) {
		return SHIFT.contains(binding);
	}
}
