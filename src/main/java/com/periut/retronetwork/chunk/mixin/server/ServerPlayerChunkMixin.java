package com.periut.retronetwork.chunk.mixin.server;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.periut.retronetwork.chunk.server.ChunkPlayer;
import com.periut.retronetwork.chunk.server.ChunkSender;
import com.periut.retronetwork.chunk.server.ChunkStats;
import com.periut.retronetwork.chunk.server.PlayerChunkState;

import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.network.packet.s2c.play.ChunkDataS2CPacket;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Hands chunk sending to {@link ChunkSender}. Vanilla sends at most one chunk per call of {@code playerTick},
 * which only runs when a movement packet arrives, and only while fewer than 4 world packets are queued.
 * With the Paced Chunk Sender on, that block sees an empty queue and does nothing; with it off, vanilla runs
 * unchanged (the build is only timed for the {@code [RCHUNK]} log).
 */
@Mixin(ServerPlayerEntity.class)
public abstract class ServerPlayerChunkMixin implements ChunkPlayer {

	@Unique private final PlayerChunkState retronetwork$chunkState = new PlayerChunkState();

	@Override
	public PlayerChunkState retronetwork$chunkState() {
		return this.retronetwork$chunkState;
	}

	@ModifyExpressionValue(method = "playerTick", at = @At(value = "INVOKE", target = "Ljava/util/List;isEmpty()Z"))
	private boolean retronetwork$pacedSenderOwnsChunks(boolean empty) {
		return empty || ChunkSender.active();
	}

	@WrapOperation(method = "playerTick", at = @At(value = "NEW",
		target = "(IIIIIILnet/minecraft/world/World;)Lnet/minecraft/network/packet/s2c/play/ChunkDataS2CPacket;"))
	private ChunkDataS2CPacket retronetwork$timeVanillaBuild(int x, int y, int z, int sx, int sy, int sz, World world,
			Operation<ChunkDataS2CPacket> original) {
		long t0 = System.nanoTime();
		ChunkDataS2CPacket packet = original.call(x, y, z, sx, sy, sz, world);
		ChunkStats.vanillaChunk((ServerPlayerEntity) (Object) this, System.nanoTime() - t0, packet.size() - 17);
		return packet;
	}
}
