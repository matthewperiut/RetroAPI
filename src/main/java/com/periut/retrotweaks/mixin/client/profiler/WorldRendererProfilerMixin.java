package com.periut.retrotweaks.mixin.client.profiler;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.periut.retrotweaks.feature.profiler.FrameProfiler;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;

/** Timing for "Hitch Log"; see {@link FrameProfiler}. */
@Mixin(WorldRenderer.class)
public class WorldRendererProfilerMixin {


	@WrapMethod(method = "compileChunks(Lnet/minecraft/entity/LivingEntity;Z)Z")
	private boolean retrotweaks$timeMESH(LivingEntity camera, boolean force, Operation<Boolean> original) {
		FrameProfiler.begin(FrameProfiler.Section.MESH);
		try {
			return original.call(camera, force);
		} finally {
			FrameProfiler.end(FrameProfiler.Section.MESH);
		}
	}
}
