package com.periut.retrotweaks.mixin.world;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.periut.retrotweaks.feature.profiler.FrameProfiler;
import net.minecraft.client.gui.screen.LoadingDisplay;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;

/** Timing for "Hitch Log"; see {@link FrameProfiler}. */
@Mixin(World.class)
public class WorldProfilerMixin {


	@WrapMethod(method = "tick()V")
	private void retrotweaks$timeWORLD_TICK(Operation<Void> original) {
		FrameProfiler.begin(FrameProfiler.Section.WORLD_TICK);
		try {
			original.call();
		} finally {
			FrameProfiler.end(FrameProfiler.Section.WORLD_TICK);
		}
	}

	@WrapMethod(method = "tickEntities()V")
	private void retrotweaks$timeENTITIES(Operation<Void> original) {
		FrameProfiler.begin(FrameProfiler.Section.ENTITIES);
		try {
			original.call();
		} finally {
			FrameProfiler.end(FrameProfiler.Section.ENTITIES);
		}
	}

	@WrapMethod(method = "doLightingUpdates()Z")
	private boolean retrotweaks$timeLIGHT(Operation<Boolean> original) {
		FrameProfiler.begin(FrameProfiler.Section.LIGHT);
		try {
			return original.call();
		} finally {
			FrameProfiler.end(FrameProfiler.Section.LIGHT);
		}
	}

	@WrapMethod(method = "saveWithLoadingDisplay")
	private void retrotweaks$timeSAVE(boolean saveEntities, LoadingDisplay display, Operation<Void> original) {
		FrameProfiler.begin(FrameProfiler.Section.SAVE);
		try {
			original.call(saveEntities, display);
		} finally {
			FrameProfiler.end(FrameProfiler.Section.SAVE);
		}
	}

	@WrapMethod(method = "manageChunkUpdatesAndEvents")
	private void retrotweaks$timeCHUNK_TICKS(Operation<Void> original) {
		FrameProfiler.begin(FrameProfiler.Section.CHUNK_TICKS);
		try {
			original.call();
		} finally {
			FrameProfiler.end(FrameProfiler.Section.CHUNK_TICKS);
		}
	}

	@WrapMethod(method = "processScheduledTicks")
	private boolean retrotweaks$timeSCHEDULED(boolean flush, Operation<Boolean> original) {
		FrameProfiler.begin(FrameProfiler.Section.SCHEDULED);
		try {
			return original.call(flush);
		} finally {
			FrameProfiler.end(FrameProfiler.Section.SCHEDULED);
		}
	}
}
