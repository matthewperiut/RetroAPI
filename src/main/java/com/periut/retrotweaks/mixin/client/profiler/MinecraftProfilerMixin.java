package com.periut.retrotweaks.mixin.client.profiler;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.periut.retrotweaks.feature.profiler.FrameProfiler;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;

/** Timing for "Hitch Log"; see {@link FrameProfiler}. */
@Mixin(Minecraft.class)
public class MinecraftProfilerMixin {


	@WrapMethod(method = "tick()V")
	private void retrotweaks$timeTICK(Operation<Void> original) {
		FrameProfiler.begin(FrameProfiler.Section.TICK);
		try {
			original.call();
		} finally {
			FrameProfiler.end(FrameProfiler.Section.TICK);
		}
	}
}
