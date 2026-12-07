package com.periut.retroapi.mixin.client.atlas;

import com.periut.retroapi.client.texture.AtlasExpander;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.periut.retroapi.client.render.RetroBlockColors;
import net.minecraft.block.Block;
import net.minecraft.client.particle.BlockParticle;
import net.minecraft.client.particle.Particle;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(BlockParticle.class)
@Environment(EnvType.CLIENT)
public abstract class BlockParticleMixin extends Particle {
	@Shadow private Block block;

	private BlockParticleMixin(World world, double x, double y, double z, double vx, double vy, double vz) {
		super(world, x, y, z, vx, vy, vz);
	}

	/** Break and hit dust of a block tinted only through RetroBlockColors takes that tint too. */
	@ModifyExpressionValue(
		method = "color",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/block/Block;getColorMultiplier(Lnet/minecraft/world/BlockView;III)I")
	)
	private int retroapi$providerTint(int vanilla, int x, int y, int z) {
		return RetroBlockColors.particleColor(this.block, this.world, x, y, z, vanilla);
	}

	@ModifyConstant(
		method = "render",
		constant = @Constant(floatValue = 16.0F)
	)
	private float retroapi$fixColumnCount(float original) {
		return AtlasExpander.terrainAtlasSize / 16.0F;
	}

	@ModifyConstant(
		method = "render",
		constant = @Constant(floatValue = 0.015609375F)
	)
	private float retroapi$fixSubSpriteSize(float original) {
		return 0.015609375F * 256.0F / AtlasExpander.terrainAtlasSize;
	}
}
