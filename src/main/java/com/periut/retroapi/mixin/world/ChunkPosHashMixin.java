package com.periut.retroapi.mixin.world;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.util.math.ChunkPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * {@code ChunkPos.hashCode()} is {@code x << 16 | z}, which {@code HashMap} folds to about {@code x ^ z}:
 * every chunk on a diagonal shares a bucket. The world's active-chunk set (rebuilt every tick from
 * 361 chunks per player), the spawner's chunk set, each player's chunk set and the multiplayer
 * client's chunk map are all {@code HashSet}/{@code HashMap}s of {@code ChunkPos}, so they degrade to
 * long bucket chains. Only the instance hash is mixed: equality is unchanged, and the static
 * {@code hashCode(x, z)}, which the chunk caches use as their key, is left alone. Nothing in the game
 * or the pack reads the instance hash as a packed position.
 */
@Mixin(ChunkPos.class)
public class ChunkPosHashMixin {
	@ModifyReturnValue(method = "hashCode()I", at = @At("RETURN"))
	private int retroapi$mixHash(int packed) {
		int h = packed * 0x9E3779B9;
		return h ^ h >>> 16;
	}
}
