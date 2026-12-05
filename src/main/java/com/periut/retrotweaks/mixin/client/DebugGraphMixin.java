package com.periut.retrotweaks.mixin.client;

import com.periut.retrotweaks.config.Config;
import com.periut.retrotweaks.feature.options.ModKeyBindings;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.option.GameOptions;

import org.lwjgl.input.Keyboard;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Separates the debug overlay from the profiler graph. From MojangFix.
 *
 * <p>In b1.7.3 F3 toggles both at once. With "Modern Debug Graph" on, F3 shows the text and
 * Shift+F3 adds the graph. With "Debug Graph Needs Shift+F3" off, the dedicated key
 * ({@link ModKeyBindings#DEBUG_GRAPH}) toggles the graph and F3 only gates whether it is drawn.
 */
@Environment(EnvType.CLIENT)
@Mixin(Minecraft.class)
public class DebugGraphMixin {

	@Unique
	private static boolean retrotweaks$graphVisible;

	/** Records whether shift was held for the F3 press that is about to be handled. */
	@WrapOperation(method = "tick", at = @At(value = "FIELD",
		target = "Lnet/minecraft/client/option/GameOptions;debugHud:Z", opcode = Opcodes.PUTFIELD), require = 0)
	private void retrotweaks$noteShift(GameOptions options, boolean value, Operation<Void> original) {
		original.call(options, value);
		if (Config.HUD.debug.enableDebugGraph && Config.HUD.debug.debugGraphModernToggle) {
			retrotweaks$graphVisible = value && (Keyboard.isKeyDown(Keyboard.KEY_LSHIFT) || Keyboard.isKeyDown(Keyboard.KEY_RSHIFT));
		}
	}

	/** Toggles the graph on its dedicated key when "Debug Graph Needs Shift+F3" is off. */
	@Inject(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;isWorldRemote()Z", ordinal = 0))
	private void retrotweaks$onDebugGraphKey(CallbackInfo ci) {
		if (!Config.HUD.debug.enableDebugGraph || Config.HUD.debug.debugGraphModernToggle) return;
		if (Keyboard.getEventKey() == ModKeyBindings.DEBUG_GRAPH.code) {
			retrotweaks$graphVisible = !retrotweaks$graphVisible;
		}
	}

	/** Whether the profiler graph is drawn this frame. */
	@WrapOperation(method = "run", at = @At(value = "FIELD",
		target = "Lnet/minecraft/client/option/GameOptions;debugHud:Z", opcode = Opcodes.GETFIELD), require = 0)
	private boolean retrotweaks$graphVisible(GameOptions options, Operation<Boolean> original) {
		return original.call(options) && (!Config.HUD.debug.enableDebugGraph || retrotweaks$graphVisible);
	}
}
