package com.periut.retroapi.mixin.network;

import com.periut.retroapi.register.blockentity.BlockEntitySyncServer;
import com.periut.retroapi.register.blockentity.RetroSyncedBlockEntity;
import net.minecraft.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * Carries {@link RetroSyncedBlockEntity} state on the per-chunk block-update path.
 *
 * <p>Vanilla calls {@code sendBlockEntityUpdate} in all three of {@code updateChunk}'s branches (one
 * dirty block, a whole changed region, the multi-block delta), so this is the complete "something
 * changed here" hook; vanilla's own body does nothing for modded block entities, whose
 * {@code createUpdatePacket()} is null.
 */
@Mixin(targets = "net.minecraft.server.ChunkMap$TrackedChunk")
public class ChunkMapBlockEntitySyncMixin {

	@Shadow private List players;
	@Shadow private int chunkX;
	@Shadow private int chunkZ;
	@Shadow private short[] dirtyBlocks;
	@Shadow private int dirtyBlockCount;

	@Shadow private void sendBlockEntityUpdate(BlockEntity blockEntity) { }

	/**
	 * Vanilla's multi-block branch (2 to 9 changed blocks in the chunk this tick) works out the block-entity
	 * positions from the change COUNT instead of each changed position, so none of those block entities reach
	 * clients: vanilla signs, and every RetroAPI-synced one (a wire line going dark in one tick stayed lit on
	 * clients). Send them from the real positions; vanilla's own wrong-position sends stay and are harmless.
	 */
	@Unique private int[] retroapi$deltaPos;

	@Inject(method = "updateChunk", at = @At("HEAD"))
	private void retroapi$recordDelta(CallbackInfo ci) {
		this.retroapi$deltaPos = null;
		if (this.dirtyBlockCount < 2 || this.dirtyBlockCount >= 10 || this.players.isEmpty()) {
			return;
		}
		int[] pos = new int[this.dirtyBlockCount * 3];
		for (int k = 0; k < this.dirtyBlockCount; k++) {
			int e = this.dirtyBlocks[k];
			pos[k * 3] = this.chunkX * 16 + (e >> 12 & 15);
			pos[k * 3 + 1] = e & 0xFF;
			pos[k * 3 + 2] = this.chunkZ * 16 + (e >> 8 & 15);
		}
		this.retroapi$deltaPos = pos;
	}

	/** After the delta packet went out: the client must have the blocks before their block-entity data. */
	@Inject(method = "updateChunk", at = @At("RETURN"))
	private void retroapi$sendDeltaBlockEntities(CallbackInfo ci) {
		int[] pos = this.retroapi$deltaPos;
		this.retroapi$deltaPos = null;
		if (pos == null || this.players.isEmpty()) {
			return;
		}
		net.minecraft.world.World world = ((net.minecraft.entity.player.ServerPlayerEntity) this.players.get(0)).world;
		for (int k = 0; k < pos.length; k += 3) {
			BlockEntity be = world.getBlockEntity(pos[k], pos[k + 1], pos[k + 2]);
			if (be != null) {
				this.sendBlockEntityUpdate(be);
			}
		}
	}

	@Inject(method = "sendBlockEntityUpdate", at = @At("HEAD"))
	private void retroapi$syncBlockEntity(BlockEntity blockEntity, CallbackInfo ci) {
		if (blockEntity instanceof RetroSyncedBlockEntity) {
			BlockEntitySyncServer.sendToAll(this.players, blockEntity);
		}
	}
}
