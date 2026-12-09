package com.periut.retroapi.mixin.world;

import java.util.List;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Lets {@code World.getBlockEntity} see a block entity placed during the block entity tick.
 *
 * <p>While the world ticks block entities, beta's {@code World.setBlockEntity} only queues a new block entity
 * ({@code blockEntityUpdateQueue}) and puts it in the chunk after the tick loop. Anything that moves or places
 * a block with a block entity from inside a block entity's tick (turtles, frame motors, quarries, builders)
 * then cannot find the block entity it just placed: the chunk sees a block-entity block with no entity, calls
 * the block's {@code onPlaced} again and creates a second one, and code that looks the entity up from there
 * can recurse forever. 1.2.5 searched its {@code addedTileEntityList} in this case; this does the same.
 *
 * <p>Additive: cancels only while the deferred queue is active and a live queued block entity is at the
 * position (newest first); otherwise vanilla runs unchanged.
 */
@Mixin(World.class)
public abstract class WorldQueuedBlockEntityMixin {
	@Shadow private boolean processingDeferred;
	@Shadow private List<BlockEntity> blockEntityUpdateQueue;

	@Inject(method = "getBlockEntity(III)Lnet/minecraft/block/entity/BlockEntity;", at = @At("HEAD"), cancellable = true)
	private void retroapi$findQueuedBlockEntity(int x, int y, int z, CallbackInfoReturnable<BlockEntity> cir) {
		if (!this.processingDeferred || this.blockEntityUpdateQueue.isEmpty()) {
			return;
		}
		for (int i = this.blockEntityUpdateQueue.size() - 1; i >= 0; i--) {
			BlockEntity be = this.blockEntityUpdateQueue.get(i);
			if (be.x == x && be.y == y && be.z == z && !be.isRemoved()) {
				cir.setReturnValue(be);
				return;
			}
		}
	}
}
