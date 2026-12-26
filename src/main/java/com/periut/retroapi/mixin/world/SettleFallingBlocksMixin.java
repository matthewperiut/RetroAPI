package com.periut.retroapi.mixin.world;

import com.periut.retroapi.RetroAPI;
import net.minecraft.block.Block;
import net.minecraft.block.SandBlock;
import net.minecraft.client.gui.screen.LoadingDisplay;
import net.minecraft.entity.FallingBlockEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.BlockEvent;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Set;
import java.util.TreeSet;

/**
 * Beta never saves scheduled ticks, so sand and gravel still waiting to fall when a world closes hang in the air
 * after it is opened again, until something next to them changes. A new world queues tens of thousands (every
 * gravel vein), so quitting soon after creating one left them all over. They drop at once before a full save:
 * leaving a singleplayer world, a server stop, {@code save-all}.
 *
 * <p>ponytail: falling blocks only, and not on autosave, so a crash can still lose some. Saving every scheduled
 * tick with its chunk, as 1.2 does, is the upgrade if liquids or repeaters need it.
 */
@Mixin(World.class)
public abstract class SettleFallingBlocksMixin {

	@Shadow private TreeSet<BlockEvent> scheduledUpdates;
	@Shadow private Set<BlockEvent> scheduledUpdateSet;

	@Inject(method = "saveWithLoadingDisplay", at = @At("HEAD"))
	private void retroapi$settleFallingBlocks(boolean saveEntities, LoadingDisplay display, CallbackInfo ci) {
		World world = (World) (Object) this;
		if (!saveEntities || world.isRemote) {
			return;
		}
		boolean instantly = SandBlock.fallInstantly;
		SandBlock.fallInstantly = true;
		try {
			this.retroapi$landFalling(world);
			boolean moved = false;
			// Each block that drops queues the one resting on it, so a column takes one pass per block.
			for (int pass = 0; pass < 128 && this.retroapi$dropWaiting(world); pass++) {
				moved = true;
			}
			// The world may be dropped right after this save, and its unfinished light with it.
			long end = System.nanoTime() + 1_000_000_000L;
			while (moved && world.doLightingUpdates() && System.nanoTime() < end) {
			}
		} catch (Throwable t) {
			RetroAPI.LOGGER.error("Could not settle falling blocks before saving; the save goes on", t);
		} finally {
			SandBlock.fallInstantly = instantly;
		}
	}

	/**
	 * Sand already on its way down lands as well. A falling block erases the same block in its own cell on every
	 * tick, so one left in the air would eat a block of the column that settles around it.
	 */
	@Unique
	private void retroapi$landFalling(World world) {
		for (Object entity : world.entities.toArray()) {
			if (!(entity instanceof FallingBlockEntity falling) || !(Block.BLOCKS[falling.blockId] instanceof SandBlock)) {
				continue;
			}
			int x = MathHelper.floor(falling.x);
			int y = MathHelper.floor(falling.y);
			int z = MathHelper.floor(falling.z);
			if (!world.isRegionLoaded(x, y, z, 8)) {
				continue;
			}
			if (falling.timeFalling == 0 && world.getBlockId(x, y, z) == falling.blockId) {
				// Spawned this tick, its block not taken out of the world yet: that one drops instead.
				world.scheduleBlockUpdate(x, y, z, falling.blockId, 0);
			} else if (SandBlock.canFallThrough(world, x, y, z)) {
				while (y > 0 && SandBlock.canFallThrough(world, x, y - 1, z)) {
					y--;
				}
				// As in SandBlock: nothing below at all, and it is gone.
				if (y > 0) {
					world.setBlock(x, y, z, falling.blockId);
				}
			} else {
				continue;
			}
			falling.markDead();
		}
	}

	/** Ticks every waiting falling block once, taken off the queue first as the game does. False if there were none. */
	@Unique
	private boolean retroapi$dropWaiting(World world) {
		boolean any = false;
		for (BlockEvent event : this.scheduledUpdateSet.toArray(new BlockEvent[0])) {
			// Loaded only: reading a block elsewhere would generate its chunk.
			if (Block.BLOCKS[event.blockId] instanceof SandBlock sand && world.isRegionLoaded(event.x, event.y, event.z, 8)
				&& world.getBlockId(event.x, event.y, event.z) == event.blockId) {
				this.scheduledUpdates.remove(event);
				this.scheduledUpdateSet.remove(event);
				sand.onTick(world, event.x, event.y, event.z, world.random);
				any = true;
			}
		}
		return any;
	}
}
