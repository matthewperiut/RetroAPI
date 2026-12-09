package com.periut.retrotweaks.mixin.world;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.periut.retrotweaks.config.Config;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.world.NaturalSpawner;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * "Chunk Load-Ahead": the mob spawner tries every chunk within eight of a player and, in singleplayer,
 * reading a block in one that is not loaded yet generates it on the spot, in the middle of the tick.
 * A chunk that is not there yet is treated as nowhere to spawn; load-ahead brings it in shortly after.
 * The random numbers drawn are the same either way.
 */
@Mixin(NaturalSpawner.class)
public class NaturalSpawnerLoadMixin {

	@WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;shouldSuffocate(III)Z", ordinal = 0))
	private static boolean retrotweaks$skipUnloadedChunk(World world, int x, int y, int z, Operation<Boolean> original) {
		if (Config.SYSTEM.chunkLoadAhead && !world.isPosLoaded(x, y, z)) {
			return true;
		}
		return original.call(world, x, y, z);
	}

	@WrapMethod(method = "isValidSpawnPos")
	private static boolean retrotweaks$skipUnloadedPos(SpawnGroup group, World world, int x, int y, int z, Operation<Boolean> original) {
		if (Config.SYSTEM.chunkLoadAhead && !world.isPosLoaded(x, y, z)) {
			return false;
		}
		return original.call(group, world, x, y, z);
	}
}
