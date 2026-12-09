package com.periut.retrotweaks.mixin.block;

import net.minecraft.block.ChestBlock;
import net.minecraft.block.DispenserBlock;
import net.minecraft.block.FurnaceBlock;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A chest, dispenser or furnace with no block entity no longer crashes when it is replaced.
 *
 * <p>Vanilla's {@code onBreak} for these three spills the block entity's contents without checking it is
 * there. By the time {@code onBreak} runs the position already holds the new block, so the world cannot
 * make a fresh block entity for it and hands back null. A world saved while "Unload Far Chunks" stripped
 * block entities (see {@code ChunkCachePregenMixin}) still has such blocks, and worldgen replacing one
 * (a dungeon overlapping an old dungeon's chest) crashed. With no block entity there is nothing to drop
 * and nothing to remove, so the rest of {@code onBreak} is skipped. Untouched when the block entity exists.
 */
@Mixin({ChestBlock.class, DispenserBlock.class, FurnaceBlock.class})
public class InventoryBlockBreakMixin {

	@Inject(method = "onBreak", at = @At("HEAD"), cancellable = true)
	private void retrotweaks$skipMissingBlockEntity(World world, int x, int y, int z, CallbackInfo ci) {
		if (world.getBlockEntity(x, y, z) == null) {
			ci.cancel();
		}
	}
}
