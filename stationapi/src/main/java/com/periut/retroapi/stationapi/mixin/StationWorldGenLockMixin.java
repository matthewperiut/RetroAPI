package com.periut.retroapi.stationapi.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.periut.retrotweaks.feature.threading.ChunkPregen;

import net.minecraft.world.World;
import net.modificationstation.stationapi.impl.worldgen.WorldGeneratorImpl;

import org.spongepowered.asm.mixin.Mixin;

/**
 * StationAPI's terrain height pass keeps its interpolators and their biome cache in statics. Serialized
 * with the main thread's own use so RetroTweaks' "Threaded World Gen" can run under StationAPI; the other
 * half is {@code BiomeSourceStationLockMixin} in core. {@code ChunkPregen} stands down when this mod, and
 * so this lock, is missing.
 *
 * <p>ponytail: that cache is cleared whenever the asking {@code BiomeSource} changes, so the two threads
 * evict each other when both generate at once. Correct, just slower; wrap the cache if it ever shows.
 */
@Mixin(value = WorldGeneratorImpl.class, remap = false)
public class StationWorldGenLockMixin {

	@WrapMethod(method = "updateNoise", remap = false)
	private static void retrotweaks$lockInterpolators(World world, int chunkX, int chunkZ, double[] data, Operation<Void> original) {
		ChunkPregen.STATION_LOCK.lock();
		try {
			original.call(world, chunkX, chunkZ, data);
		} finally {
			ChunkPregen.STATION_LOCK.unlock();
		}
	}
}
