package com.periut.retrotweaks.mixin.world;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.periut.retrotweaks.feature.threading.ChunkPregen;

import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.source.BiomeSource;

import org.spongepowered.asm.mixin.Mixin;

/**
 * Only applied under StationAPI (see {@code RetroTweaksMixinPlugin}), whose mixin on this method sends
 * every sample to one global biome provider with a scratch buffer of its own. A private
 * {@code BiomeSource} per thread does not help there, so the call is serialized instead. It covers any
 * provider a mod registers, since they are all reached from here.
 */
@Mixin(BiomeSource.class)
public class BiomeSourceStationLockMixin {

	@WrapMethod(method = "getBiomesInArea([Lnet/minecraft/world/biome/Biome;IIII)[Lnet/minecraft/world/biome/Biome;")
	private Biome[] retrotweaks$lockProviders(Biome[] biomes, int x, int z, int width, int depth, Operation<Biome[]> original) {
		ChunkPregen.STATION_LOCK.lock();
		try {
			return original.call(biomes, x, z, width, depth);
		} finally {
			ChunkPregen.STATION_LOCK.unlock();
		}
	}
}
