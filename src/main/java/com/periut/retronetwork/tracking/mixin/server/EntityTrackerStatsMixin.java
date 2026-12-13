package com.periut.retronetwork.tracking.mixin.server;

import com.periut.retronetwork.tracking.server.PerPlayerTracking;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.entity.EntityTracker;
import net.minecraft.server.entity.EntityTrackerEntry;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Set;

/** The [TRACK] stats line, and the {@code -Dretronetwork.tracking.dump} position dump for convergence tests. */
@Mixin(EntityTracker.class)
public abstract class EntityTrackerStatsMixin {
	@Shadow private Set<EntityTrackerEntry> entries;
	@Shadow private MinecraftServer world;
	@Shadow private int dimensionId;

	@Inject(method = "tick", at = @At("TAIL"))
	private void retronetwork$trackingStats(CallbackInfo ci) {
		PerPlayerTracking.tickStats();
		if (PerPlayerTracking.DUMP != null && this.dimensionId == 0) {
			PerPlayerTracking.dump(this.world, this.entries);
		}
	}
}
