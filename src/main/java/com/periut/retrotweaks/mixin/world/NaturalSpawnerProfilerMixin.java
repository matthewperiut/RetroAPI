package com.periut.retrotweaks.mixin.world;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.periut.retrotweaks.feature.profiler.FrameProfiler;
import net.minecraft.world.NaturalSpawner;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;

/** Timing for "Hitch Log"; see {@link FrameProfiler}. */
@Mixin(NaturalSpawner.class)
public class NaturalSpawnerProfilerMixin {

	@WrapMethod(method = "tick")
	private static int retrotweaks$timeSPAWNING(World world, boolean monsters, boolean animals, Operation<Integer> original) {
		FrameProfiler.begin(FrameProfiler.Section.SPAWNING);
		try {
			return original.call(world, monsters, animals);
		} finally {
			FrameProfiler.end(FrameProfiler.Section.SPAWNING);
		}
	}
}
