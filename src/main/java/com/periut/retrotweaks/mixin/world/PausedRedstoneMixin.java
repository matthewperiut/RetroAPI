package com.periut.retrotweaks.mixin.world;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import net.minecraft.block.Block;
import net.minecraft.block.RepeaterBlock;
import net.minecraft.world.BlockEvent;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Set;
import java.util.TreeSet;

/**
 * Redstone near unloaded chunks waits instead of stopping for good.
 *
 * <p>Vanilla throws a scheduled block tick away when a chunk within eight blocks is not loaded. A repeater, torch
 * or button only changes in that tick and nothing asks for another, so a clock at home was frozen once "Unload Far
 * Chunks" had unloaded it (vanilla singleplayer never unloads; a vanilla server has the same loss). The tick stays
 * queued instead and is tried again every second.
 *
 * <p>Redstone only: a flame on netherrack ticks forever, and keeping every one the player ever walked past would
 * grow the queue for as long as the game runs.
 */
@Mixin(World.class)
public abstract class PausedRedstoneMixin {

	@Shadow private TreeSet<BlockEvent> scheduledUpdates;
	@Shadow private Set<BlockEvent> scheduledUpdateSet;

	@Shadow public abstract long getTime();

	/** The second check is the one for the queue; the first runs the tick on the spot during world generation. */
	@WrapOperation(method = "scheduleBlockUpdate", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/World;isRegionLoaded(IIIIII)Z", ordinal = 1))
	private boolean retrotweaks$queueRedstone(World world, int minX, int minY, int minZ, int maxX, int maxY, int maxZ,
			Operation<Boolean> original, int x, int y, int z, int id, int tickRate) {
		return original.call(world, minX, minY, minZ, maxX, maxY, maxZ) || retrotweaks$isRedstone(id);
	}

	@WrapOperation(method = "processScheduledTicks", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/World;isRegionLoaded(IIIIII)Z"))
	private boolean retrotweaks$keepRedstone(World world, int minX, int minY, int minZ, int maxX, int maxY, int maxZ,
			Operation<Boolean> original, @Local BlockEvent event) {
		if (original.call(world, minX, minY, minZ, maxX, maxY, maxZ)) {
			return true;
		}
		// Already taken off the queue here, so its time may change.
		if (retrotweaks$isRedstone(event.blockId)) {
			event.ticks = this.getTime() + 20L;
			this.scheduledUpdates.add(event);
			this.scheduledUpdateSet.add(event);
		}
		return false;
	}

	@Unique
	private static boolean retrotweaks$isRedstone(int id) {
		// Beta's repeater says it emits no power; wire asks for it by id.
		return id > 0 && Block.BLOCKS[id] != null
			&& (Block.BLOCKS[id].canEmitRedstonePower() || Block.BLOCKS[id] instanceof RepeaterBlock);
	}
}
