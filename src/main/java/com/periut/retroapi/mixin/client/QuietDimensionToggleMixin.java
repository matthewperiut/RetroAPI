package com.periut.retroapi.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.io.PrintStream;

/** Drops vanilla's "Toggling dimension!!" stdout line on every portal trip. */
@Mixin(Minecraft.class)
@Environment(EnvType.CLIENT)
public class QuietDimensionToggleMixin {
	@WrapOperation(method = "changeDimension",
		at = @At(value = "INVOKE", target = "Ljava/io/PrintStream;println(Ljava/lang/String;)V"))
	private void retroapi$quietToggle(PrintStream out, String line, Operation<Void> original) {
		if (!"Toggling dimension!!".equals(line)) {
			original.call(out, line);
		}
	}
}
