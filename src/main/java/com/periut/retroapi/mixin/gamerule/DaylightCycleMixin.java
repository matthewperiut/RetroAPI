package com.periut.retroapi.mixin.gamerule;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.periut.retroapi.gamerule.HeldSun;
import com.periut.retroapi.gamerule.RetroGameRules;
import net.minecraft.world.BlockEvent;
import net.minecraft.world.World;
import net.minecraft.world.WorldProperties;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Set;

/**
 * {@code doDaylightCycle}: the sun stops moving, the clock does not (see {@link HeldSun}).
 *
 * <p>{@code World.tick} writes the time twice. With the rule off, the ordinary one-tick advance is held back from
 * the sky and the jump to morning after a night's sleep is skipped, so neither moves the sun. {@code /time set}
 * writes it elsewhere and still works, which is the behaviour modern has.
 */
@Mixin(World.class)
public abstract class DaylightCycleMixin {

	@Shadow protected WorldProperties properties;
	@Shadow private Set<BlockEvent> scheduledUpdateSet;

	@WrapOperation(
		method = "tick",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/WorldProperties;setTime(J)V")
	)
	private void retroapi$doDaylightCycle(WorldProperties properties, long time, Operation<Void> original) {
		if (!RetroGameRules.getBoolean(RetroGameRules.DO_DAYLIGHT_CYCLE)) {
			if (time - properties.getTime() != 1L) {
				return;
			}
			((HeldSun) properties).retroapi$holdSun(1L);
		}
		original.call(properties, time);
	}

	/**
	 * With the rule on again, the clock jumps forward to the time of day the sky shows and the lag is gone. Beta and
	 * its mods read the time of day off the clock (sleep skips to the next multiple of 24000), so a lasting lag would
	 * have everyone wake up in the dark. Scheduled ticks move with the clock.
	 */
	@Inject(method = "tick", at = @At("HEAD"))
	private void retroapi$catchUpWithSun(CallbackInfo ci) {
		HeldSun sun = (HeldSun) this.properties;
		long held = sun.retroapi$heldSun();
		if (held == 0L || !RetroGameRules.getBoolean(RetroGameRules.DO_DAYLIGHT_CYCLE)) {
			return;
		}
		long skip = Math.floorMod(-held, 24000L);
		for (BlockEvent event : this.scheduledUpdateSet) {
			event.ticks += skip;
		}
		this.properties.setTime(this.properties.getTime() + skip);
		sun.retroapi$holdSun(-held);
	}

	@WrapOperation(
		method = "getTime(F)F",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/WorldProperties;getTime()J")
	)
	private long retroapi$skyTime(WorldProperties properties, Operation<Long> original) {
		return original.call(properties) - ((HeldSun) properties).retroapi$heldSun();
	}

	/**
	 * Turning the clock back (EE2's Watch of Time does it every tick) used to strand every scheduled tick until
	 * the clock caught up, and a stranded one also blocks new ones for its block. They move back with it; all
	 * by the same amount, so their order in the queue holds. Torch burnout is stamped with the clock too, and would
	 * keep torches off until the clock caught up.
	 */
	@Inject(method = "setTime(J)V", at = @At("HEAD"))
	private void retroapi$rewindScheduledTicks(long time, CallbackInfo ci) {
		long change = time - this.properties.getTime();
		if (change < 0) {
			for (BlockEvent event : this.scheduledUpdateSet) {
				event.ticks += change;
			}
			RedstoneTorchBlockAccessor.retroapi$getBurnoutEntries().clear();
		}
	}

	/** This one moves the scheduled ticks itself. Server only, so the client has no such method to find. */
	@WrapOperation(
		method = "synchronizeTimeAndUpdates",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;setTime(J)V"),
		require = 0
	)
	private void retroapi$ticksAlreadyMoved(World world, long time, Operation<Void> original) {
		this.properties.setTime(time);
	}
}
