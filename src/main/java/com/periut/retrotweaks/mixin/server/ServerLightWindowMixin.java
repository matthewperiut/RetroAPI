package com.periut.retrotweaks.mixin.server;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.periut.retrotweaks.config.Config;
import com.periut.retrotweaks.feature.threading.ChunkLoadAhead;
import com.periut.retrotweaks.feature.threading.LightQueue;
import com.periut.retrotweaks.feature.threading.LightThread;
import com.periut.retrotweaks.feature.threading.ServerChunkQueue;
import com.periut.retrotweaks.RetroTweaks;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ServerProperties;
import net.minecraft.world.ServerWorld;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Server half of "Threaded Lighting": lends the worlds to {@link LightThread} for the sleep between ticks,
 * and stops a tick from draining the whole light queue however long that takes.
 *
 * <p>Also the run loop's side of {@link ServerChunkQueue}: in the first half of the idle time between two
 * ticks, each wake-up of the loop loads one waiting chunk instead of sleeping. The loop then comes straight
 * back round, so the player packets RetroNetwork applies at every wake-up ({@code ServerPacketDrainMixin})
 * are handled between any two chunks; the second half of the idle time stays with the light thread.
 */
@Mixin(MinecraftServer.class)
public class ServerLightWindowMixin {

	@Shadow public ServerWorld[] worlds;
	@Shadow public ServerProperties properties;

	@WrapOperation(method = "run", at = @At(value = "INVOKE", target = "Ljava/lang/Thread;sleep(J)V", remap = false))
	private void retrotweaks$lightWhileSleeping(long millis, Operation<Void> original) {
		ServerWorld[] worlds = this.worlds;
		if (worlds != null && this.retrotweaks$chunkSlice(worlds)) {
			return;
		}
		boolean lent = Config.SYSTEM.threadedLighting && worlds != null && LightThread.lend(retrotweaks$lightQueues(worlds));
		try {
			original.call(millis);
		} finally {
			if (lent) {
				LightThread.reclaim();
			}
		}
	}

	@Unique
	private static LightQueue[] retrotweaks$lightQueues(ServerWorld[] worlds) {
		LightQueue[] queues = new LightQueue[worlds.length];
		for (int i = 0; i < worlds.length; i++) {
			queues[i] = (LightQueue) worlds[i];
		}
		return queues;
	}

	@Inject(method = "tick", at = @At("HEAD"))
	private void retrotweaks$viewDistance(CallbackInfo ci) {
		ChunkLoadAhead.viewChunks = this.properties.getProperty("view-distance", 10);
		this.retrotweaks$tickStart = System.nanoTime();
	}

	// ------------------------------------------------------------------ chunk slices and the tick log

	/** Past this many waiting light updates the idle time all goes to the light thread. */
	@Unique private static final int LIGHT_FIRST = 50_000;

	@Unique private long retrotweaks$tickStart;
	@Unique private long retrotweaks$tickEnd;
	@Unique private int retrotweaks$statTicks;
	@Unique private long retrotweaks$statNanos;
	@Unique private long retrotweaks$statMax;
	@Unique private int retrotweaks$statSlices;
	@Unique private long retrotweaks$statSliceNanos;
	@Unique private long retrotweaks$statSliceMax;

	@Unique
	private boolean retrotweaks$chunkSlice(ServerWorld[] worlds) {
		if (!ServerChunkQueue.enabled() || this.retrotweaks$tickEnd == 0L) {
			return false;
		}
		long now = System.nanoTime();
		long due = this.retrotweaks$tickStart + 50_000_000L;
		if (now >= this.retrotweaks$tickEnd + (due - this.retrotweaks$tickEnd) / 2) {
			return false;
		}
		int light = 0;
		for (ServerWorld world : worlds) {
			if (world != null) {
				light += ((LightQueue) world).retrotweaks$lightBacklog();
			}
		}
		if (light > LIGHT_FIRST) {
			return false;
		}
		for (ServerWorld world : worlds) {
			if (world != null && ((ServerChunkQueue.Host) world.chunkCache).retrotweaks$queueSlice()) {
				long took = System.nanoTime() - now;
				this.retrotweaks$statSlices++;
				this.retrotweaks$statSliceNanos += took;
				this.retrotweaks$statSliceMax = Math.max(this.retrotweaks$statSliceMax, took);
				return true;
			}
		}
		return false;
	}

	@Inject(method = "tick", at = @At("RETURN"))
	private void retrotweaks$tickLog(CallbackInfo ci) {
		long end = System.nanoTime();
		this.retrotweaks$tickEnd = end;
		long took = end - this.retrotweaks$tickStart;
		this.retrotweaks$statTicks++;
		this.retrotweaks$statNanos += took;
		this.retrotweaks$statMax = Math.max(this.retrotweaks$statMax, took);
		if (this.retrotweaks$statTicks < 200) {
			return;
		}
		if (Boolean.TRUE.equals(Config.SYSTEM.serverTickLog) || Boolean.getBoolean("retrotweaks.tickLog")) {
			int queued = 0;
			int light = 0;
			for (ServerWorld world : this.worlds) {
				if (world != null) {
					queued += ((ServerChunkQueue.Host) world.chunkCache).retrotweaks$chunkQueue().size();
					light += ((LightQueue) world).retrotweaks$lightBacklog();
				}
			}
			RetroTweaks.LOGGER.info("[tick] 200 ticks: mspt avg {} max {} | between-tick chunk slices {} ({} ms, max {} ms) | chunks queued {} loaded by queue {} urgent {} | light queue {}",
				String.format("%.1f", this.retrotweaks$statNanos / 1e6 / this.retrotweaks$statTicks), this.retrotweaks$statMax / 1_000_000L,
				this.retrotweaks$statSlices, this.retrotweaks$statSliceNanos / 1_000_000L, this.retrotweaks$statSliceMax / 1_000_000L,
				queued, ServerChunkQueue.loadedByQueue, ServerChunkQueue.loadedUrgent, light);
		}
		this.retrotweaks$statTicks = 0;
		this.retrotweaks$statNanos = 0L;
		this.retrotweaks$statMax = 0L;
		this.retrotweaks$statSlices = 0;
		this.retrotweaks$statSliceNanos = 0L;
		this.retrotweaks$statSliceMax = 0L;
	}

	/** Vanilla loops here until the queue is empty; one budgeted pass per tick, the rest waits for the sleep. */
	@WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/ServerWorld;doLightingUpdates()Z"))
	private boolean retrotweaks$onePassPerTick(ServerWorld world, Operation<Boolean> original) {
		return original.call(world) && !Config.SYSTEM.threadedLighting;
	}
}
