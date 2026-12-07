package com.periut.retrotweaks.mixin.server;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.periut.retrotweaks.config.Config;
import com.periut.retrotweaks.feature.threading.ChunkLoadAhead;
import com.periut.retrotweaks.feature.threading.LightQueue;
import com.periut.retrotweaks.feature.threading.LightThread;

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
 */
@Mixin(MinecraftServer.class)
public class ServerLightWindowMixin {

	@Shadow public ServerWorld[] worlds;
	@Shadow public ServerProperties properties;

	@WrapOperation(method = "run", at = @At(value = "INVOKE", target = "Ljava/lang/Thread;sleep(J)V", remap = false))
	private void retrotweaks$lightWhileSleeping(long millis, Operation<Void> original) {
		ServerWorld[] worlds = this.worlds;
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
	}

	/** Vanilla loops here until the queue is empty; one budgeted pass per tick, the rest waits for the sleep. */
	@WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/ServerWorld;doLightingUpdates()Z"))
	private boolean retrotweaks$onePassPerTick(ServerWorld world, Operation<Boolean> original) {
		return original.call(world) && !Config.SYSTEM.threadedLighting;
	}
}
