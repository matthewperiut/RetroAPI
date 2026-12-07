package com.periut.retroapi.mixin.client.render;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.periut.retroapi.register.block.RetroBlockParticles;
import com.periut.retroapi.register.block.RetroDisguises;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.client.particle.BlockParticle;
import net.minecraft.client.particle.ParticleManager;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Lets a {@link RetroBlockParticles} block choose its particle sprite per position, for the hit chips and the
 * break cloud. A disguise ({@link DisguisedParticleMixin}) takes precedence: a disguised position already
 * breaks into the disguise's dust.
 *
 * <p>The break cloud may arrive after the block is gone (a server's world event), so the sprite last given
 * while the position was being hit is kept and used when the position no longer answers.
 */
@Mixin(ParticleManager.class)
@Environment(EnvType.CLIENT)
public class BlockParticleTextureMixin {

	@Unique private static int retroapi$lastX, retroapi$lastY, retroapi$lastZ, retroapi$lastId, retroapi$lastTexture = -1;

	@WrapOperation(method = "addBlockBreakingParticles",
		at = @At(value = "NEW", target = "(Lnet/minecraft/world/World;DDDDDDLnet/minecraft/block/Block;II)Lnet/minecraft/client/particle/BlockParticle;"),
		require = 1)
	private BlockParticle retroapi$positionalBreakingParticle(World world, double px, double py, double pz,
			double vx, double vy, double vz, Block block, int side, int meta,
			Operation<BlockParticle> original, int x, int y, int z, int face) {
		BlockParticle particle = original.call(world, px, py, pz, vx, vy, vz, block, side, meta);
		int id = world.getBlockId(x, y, z);
		if (id > 0 && id < Block.BLOCKS.length && Block.BLOCKS[id] instanceof RetroBlockParticles hook
				&& RetroDisguises.at(world, x, y, z) == null) {
			int texture = hook.getParticleTexture(world, x, y, z, face, world.getBlockMeta(x, y, z));
			if (texture >= 0) {
				particle.textureId = texture;
				retroapi$lastX = x;
				retroapi$lastY = y;
				retroapi$lastZ = z;
				retroapi$lastId = id;
				retroapi$lastTexture = texture;
			}
		}
		return particle;
	}

	@WrapOperation(method = "addBlockBreakParticles",
		at = @At(value = "NEW", target = "(Lnet/minecraft/world/World;DDDDDDLnet/minecraft/block/Block;II)Lnet/minecraft/client/particle/BlockParticle;"),
		require = 1)
	private BlockParticle retroapi$positionalBreakParticle(World world, double px, double py, double pz,
			double vx, double vy, double vz, Block block, int side, int meta,
			Operation<BlockParticle> original, int x, int y, int z, int blockId, int blockMeta) {
		BlockParticle particle = original.call(world, px, py, pz, vx, vy, vz, block, side, meta);
		if (blockId <= 0 || blockId >= Block.BLOCKS.length || !(Block.BLOCKS[blockId] instanceof RetroBlockParticles hook)
				|| RetroDisguises.liveOrRemembered(world, x, y, z) != null) {
			return particle;
		}
		int texture = -1;
		// Singleplayer fires the event while the block is still standing; a server's may arrive after.
		if (world.getBlockId(x, y, z) == blockId) {
			texture = hook.getParticleTexture(world, x, y, z, side, blockMeta);
		}
		if (texture < 0 && retroapi$lastTexture >= 0 && retroapi$lastId == blockId
				&& retroapi$lastX == x && retroapi$lastY == y && retroapi$lastZ == z) {
			texture = retroapi$lastTexture;
		}
		if (texture >= 0) {
			particle.textureId = texture;
		}
		return particle;
	}
}
