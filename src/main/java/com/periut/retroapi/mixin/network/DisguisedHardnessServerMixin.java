package com.periut.retroapi.mixin.network;

import com.periut.retroapi.register.block.RetroDisguises;
import net.minecraft.block.Block;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerInteractionManager;
import net.minecraft.world.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

/**
 * Dedicated-server half of the disguised breaking speed. See {@code DisguisedHardnessMpMixin}, which is
 * the same redirect on the client's interaction manager.
 *
 * <p>Without this the server times a disguised block against the frame's own hardness while the client
 * uses the worn block's, so a break finishes on the client and then waits out the server's timer.
 *
 * <p>The server asks in three places and all three need the same answer: the instant break on the first
 * click, the 0.7 threshold that lets a fast break finish early, and the tick timer itself. Only the
 * position differs: the click handlers are told where the player is digging, the per-tick update reads
 * the dig in progress.
 */
@Mixin(ServerPlayerInteractionManager.class)
public class DisguisedHardnessServerMixin {

	@Shadow private ServerWorld world;
	@Shadow private int miningX;
	@Shadow private int miningY;
	@Shadow private int miningZ;

	/** First click: decides whether the block goes instantly. */
	@WrapOperation(method = "onBlockBreakingAction",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/block/Block;getHardness(Lnet/minecraft/entity/player/PlayerEntity;)F"))
	private float retroapi$startHardness(Block block, PlayerEntity player, Operation<Float> original,
			int x, int y, int z, int side) {
		return retroapi$hardness(block, player, x, y, z);
	}

	/** Continued digging: decides whether the break finishes early. */
	@WrapOperation(method = "continueMining",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/block/Block;getHardness(Lnet/minecraft/entity/player/PlayerEntity;)F"))
	private float retroapi$continueHardness(Block block, PlayerEntity player, Operation<Float> original,
			int x, int y, int z) {
		return retroapi$hardness(block, player, x, y, z);
	}

	/** The tick timer, which is what actually breaks the block. */
	@WrapOperation(method = "update",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/block/Block;getHardness(Lnet/minecraft/entity/player/PlayerEntity;)F"))
	private float retroapi$updateHardness(Block block, PlayerEntity player, Operation<Float> original) {
		return retroapi$hardness(block, player, this.miningX, this.miningY, this.miningZ);
	}

	@Unique
	private float retroapi$hardness(Block block, PlayerEntity player, int x, int y, int z) {
		Block worn = this.world == null ? null : RetroDisguises.at(this.world, x, y, z);
		return worn == null
			? com.periut.retroapi.register.block.RetroPositionalHardness.breakingDelta(block, player, this.world, x, y, z)
			: RetroDisguises.breakingDelta(player, block, worn);
	}
}
