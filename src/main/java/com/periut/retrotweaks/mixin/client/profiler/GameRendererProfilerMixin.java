package com.periut.retrotweaks.mixin.client.profiler;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.periut.retrotweaks.feature.profiler.FrameProfiler;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;

/** Timing for "Hitch Log"; see {@link FrameProfiler}. */
@Mixin(GameRenderer.class)
public class GameRendererProfilerMixin {


	@WrapMethod(method = "onFrameUpdate(F)V")
	private void retrotweaks$timeRENDER(float tickDelta, Operation<Void> original) {
		FrameProfiler.begin(FrameProfiler.Section.RENDER);
		try {
			original.call(tickDelta);
		} finally {
			FrameProfiler.end(FrameProfiler.Section.RENDER);
		}
	}
}
