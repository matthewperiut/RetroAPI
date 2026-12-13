package com.periut.retrotweaks.mixin.world;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.periut.retroapi.register.block.RetroPositionalLuminance;
import com.periut.retrotweaks.config.Config;
import net.minecraft.block.Block;
import net.minecraft.world.LightType;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * "Skip Unchanged Light". Vanilla queues a sky and a block light update and re-checks the height gaps
 * for every block change, whatever changed. Light is computed from two numbers per block, its opacity
 * and its luminance, so swapping a block for one with the same two (stone for ore, most of world
 * decoration) cannot change it. Those are skipped; the height map check stays, it is a comparison.
 */
@Mixin(Chunk.class)
public class ChunkSameLightMixin {

	/** Whether the block change in progress leaves light alone. Saved and restored, as onBreak can nest. */
	@Unique private boolean retrotweaks$sameLight;

	@Unique
	private boolean retrotweaks$sameLight(int x, int y, int z, int rawId) {
		if (!Config.SYSTEM.skipUnchangedLight || rawId < 0 || rawId > 255) {
			return false;
		}
		// The block being replaced, read through getBlockId: a RetroAPI extended block (id > 255) is 0 in the raw
		// byte array, so reading the array took removing modded stone for air -> air, and the opening stayed dark.
		int old = ((Chunk) (Object) this).getBlockId(x, y, z);
		if (old < 0 || old >= Block.BLOCKS_LIGHT_OPACITY.length) {
			return false;
		}
		return Block.BLOCKS_LIGHT_OPACITY[old] == Block.BLOCKS_LIGHT_OPACITY[rawId]
			&& Block.BLOCKS_LIGHT_LUMINANCE[old] == 0 && Block.BLOCKS_LIGHT_LUMINANCE[rawId] == 0
			&& !(Block.BLOCKS[old] instanceof RetroPositionalLuminance) && !(Block.BLOCKS[rawId] instanceof RetroPositionalLuminance);
	}

	@WrapMethod(method = "setBlock(IIII)Z")
	private boolean retrotweaks$noteSameLight(int x, int y, int z, int rawId, Operation<Boolean> original) {
		boolean outer = this.retrotweaks$sameLight;
		this.retrotweaks$sameLight = this.retrotweaks$sameLight(x, y, z, rawId);
		try {
			return original.call(x, y, z, rawId);
		} finally {
			this.retrotweaks$sameLight = outer;
		}
	}

	@WrapMethod(method = "setBlock(IIIII)Z")
	private boolean retrotweaks$noteSameLightMeta(int x, int y, int z, int rawId, int meta, Operation<Boolean> original) {
		boolean outer = this.retrotweaks$sameLight;
		this.retrotweaks$sameLight = this.retrotweaks$sameLight(x, y, z, rawId);
		try {
			return original.call(x, y, z, rawId, meta);
		} finally {
			this.retrotweaks$sameLight = outer;
		}
	}

	@WrapOperation(method = {"setBlock(IIII)Z", "setBlock(IIIII)Z"},
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;queueLightUpdate(Lnet/minecraft/world/LightType;IIIIII)V"))
	private void retrotweaks$skipLight(World world, LightType type, int x1, int y1, int z1, int x2, int y2, int z2, Operation<Void> original) {
		if (!this.retrotweaks$sameLight) {
			original.call(world, type, x1, y1, z1, x2, y2, z2);
		}
	}

	@WrapOperation(method = {"setBlock(IIII)Z", "setBlock(IIIII)Z"},
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/chunk/Chunk;lightGaps(II)V"))
	private void retrotweaks$skipGaps(Chunk chunk, int x, int z, Operation<Void> original) {
		if (!this.retrotweaks$sameLight) {
			original.call(chunk, x, z);
		}
	}
}
