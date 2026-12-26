package com.periut.retroapi.mixin.world;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.List;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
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
 * <p>A queued block entity also gets its world at once: vanilla sets that only when it reaches the chunk, so
 * whoever found it here and used it crashed.
 *
 * <p>Additive: cancels only while the deferred queue is active and a live queued block entity is at the
 * position (newest first); otherwise vanilla runs unchanged.
 *
 * <p>The tick loop's own clean-up has the same blind spot, see {@link #retroapi$keepReplacement}.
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

	/**
	 * Not where there is only a client's empty chunk: vanilla puts the block entity in the tick list anyway, with no
	 * world and at 0,0,0, and its first tick crashes. RetroDragon gets there by drawing a chunk that has just been
	 * unloaded: the block entities in it are gone, so the chunk asks each block for a new one.
	 */
	@Inject(method = "setBlockEntity(IIILnet/minecraft/block/entity/BlockEntity;)V", at = @At("HEAD"), cancellable = true)
	private void retroapi$worldForQueued(int x, int y, int z, BlockEntity blockEntity, CallbackInfo ci) {
		World world = (World) (Object) this;
		if (world.getChunk(x >> 4, z >> 4).isEmpty()) {
			ci.cancel();
		} else if (this.processingDeferred && blockEntity != null) {
			blockEntity.world = world;
		}
	}

	/**
	 * The loop drops a removed block entity from its chunk by position. One replaced from inside another's tick
	 * can still be in the list a tick later, with the replacement already in the chunk, and vanilla then removes
	 * that one: a wire's covers were gone when a turtle dug out the block under the wire.
	 */
	@WrapOperation(method = "tickEntities", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/chunk/Chunk;removeBlockEntityAt(III)V"))
	private void retroapi$keepReplacement(Chunk chunk, int x, int y, int z, Operation<Void> original) {
		BlockEntity there = chunk.blockEntities.get(new BlockPos(x, y, z));
		if (there == null || there.isRemoved()) {
			original.call(chunk, x, y, z);
		}
	}
}
