package com.periut.retrotweaks.mixin.world;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.periut.retrotweaks.config.Config;
import com.periut.retrotweaks.feature.threading.ChunkPregen;
import com.periut.retrotweaks.feature.threading.LightQueue;
import com.periut.retrotweaks.feature.threading.LightThread;

import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.LightType;
import net.minecraft.world.World;
import net.minecraft.world.biome.source.BiomeSource;
import net.minecraft.world.chunk.ChunkSource;
import net.minecraft.world.chunk.light.LightUpdate;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.Set;

/**
 * The world's side of {@link LightThread} and {@link ChunkPregen}.
 *
 * <p><b>Lighting.</b> With "Threaded Lighting" on, {@code doLightingUpdates} spends at most the
 * configured budget instead of running 500 updates however long they take, and the same loop is what the
 * light thread runs while the worlds are lent to it. It still returns whether work is left, so the
 * loading screens that loop on it drain the queue exactly as before.
 *
 * <p><b>Chunk loads.</b> See {@link #retrotweaks$spreadSweepLoads}.
 *
 * <p><b>World gen.</b> The three injectors at the bottom do nothing on any thread but the generation
 * thread. There they answer the only world calls vanilla terrain generation makes, so that thread never
 * reads the chunk map or the light queue: its biome source is its own, and the border light updates
 * {@code Chunk.populateHeightMap} asks for are redone by {@link ChunkPregen#take} on the main thread.
 */
@Mixin(World.class)
public abstract class WorldThreadingMixin implements LightQueue {

	/**
	 * Past this many queued updates the main thread ignores its budget. Vanilla throws the whole queue
	 * away at a million, which leaves permanent dark patches; a long frame is the better failure.
	 */
	@Unique private static final int RELIEF = 100_000;

	@Shadow private List<LightUpdate> lightingQueue;

	@Unique private boolean retrotweaks$draining;

	@Override
	public boolean retrotweaks$hasLight() {
		return !this.lightingQueue.isEmpty();
	}

	@Override
	public boolean retrotweaks$drainLight(long deadlineNanos, boolean lent) {
		if (this.retrotweaks$draining) {
			return false;
		}
		this.retrotweaks$draining = true;
		try {
			List<LightUpdate> queue = this.lightingQueue;
			for (int size = queue.size(); size > 0; size = queue.size()) {
				queue.remove(size - 1).updateLight((World) (Object) this);
				if (lent ? LightThread.stop : queue.size() <= RELIEF && System.nanoTime() >= deadlineNanos) {
					break;
				}
			}
			return !queue.isEmpty();
		} finally {
			this.retrotweaks$draining = false;
		}
	}

	@Inject(method = "doLightingUpdates", at = @At("HEAD"), cancellable = true)
	private void retrotweaks$budgetLighting(CallbackInfoReturnable<Boolean> cir) {
		if (Config.SYSTEM.threadedLighting) {
			cir.setReturnValue(this.retrotweaks$drainLight(System.nanoTime() + Config.SYSTEM.lightingBudget * 1_000_000L, false));
		}
	}

	/** Chunks the per-tick sweep around players may load in one tick; the rest wait for the next. */
	@Unique private static final int LOADS_PER_TICK = 2;

	@Shadow protected ChunkSource chunkSource;

	@Unique private int retrotweaks$sweepLoads;

	@Inject(method = "manageChunkUpdatesAndEvents", at = @At("HEAD"))
	private void retrotweaks$resetSweep(CallbackInfo ci) {
		this.retrotweaks$sweepLoads = 0;
	}

	/**
	 * "Chunk Load-Ahead": vanilla lists every chunk within nine of a player and then loads whichever of
	 * them are missing, all in this tick. Leaving a missing one off the list skips only its random ticks,
	 * for a chunk that is not there yet. Anything that needs a chunk now still loads it on the spot.
	 *
	 * <p>ponytail: a fixed count per tick, 40 chunks a second. Make it a budget if fast travel outruns it.
	 */
	@WrapOperation(method = "manageChunkUpdatesAndEvents", at = @At(value = "INVOKE", target = "Ljava/util/Set;add(Ljava/lang/Object;)Z", remap = false))
	private boolean retrotweaks$spreadSweepLoads(Set<Object> active, Object pos, Operation<Boolean> original) {
		if (Config.SYSTEM.chunkLoadAhead && pos instanceof ChunkPos chunk && !this.chunkSource.isChunkLoaded(chunk.x, chunk.z)
			&& ++this.retrotweaks$sweepLoads > LOADS_PER_TICK) {
			return false;
		}
		return original.call(active, pos);
	}

	@ModifyReturnValue(method = "getBiomeSource", at = @At("RETURN"))
	private BiomeSource retrotweaks$pregenBiomes(BiomeSource original) {
		return Thread.currentThread() instanceof ChunkPregen.GenThread thread ? thread.biomes : original;
	}

	@Inject(method = "getTopY(II)I", at = @At("HEAD"), cancellable = true)
	private void retrotweaks$pregenTopY(int x, int z, CallbackInfoReturnable<Integer> cir) {
		if (Thread.currentThread() instanceof ChunkPregen.GenThread) {
			cir.setReturnValue(0);
		}
	}

	@Inject(method = "queueLightUpdate(Lnet/minecraft/world/LightType;IIIIIIZ)V", at = @At("HEAD"), cancellable = true)
	private void retrotweaks$pregenLight(LightType type, int minX, int minY, int minZ, int maxX, int maxY, int maxZ, boolean merge, CallbackInfo ci) {
		if (Thread.currentThread() instanceof ChunkPregen.GenThread) {
			ci.cancel();
		}
	}
}
