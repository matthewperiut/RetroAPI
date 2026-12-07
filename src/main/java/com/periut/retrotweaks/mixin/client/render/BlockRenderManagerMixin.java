package com.periut.retrotweaks.mixin.client.render;

import com.periut.retrotweaks.config.Config;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import net.minecraft.block.Block;
import net.minecraft.block.FenceBlock;
import net.minecraft.block.GrassBlock;
import net.minecraft.client.color.world.GrassColors;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.block.BlockRenderManager;
import net.minecraft.world.BlockView;

import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * UniTweaks-derived fixes to the block renderer: fence bottom-face lighting, the grass block item's
 * tinted top, and the missing bottom face of a torch's flame quad.
 *
 * <p>Fences: the four getLuminance lookups that shade a fence's bottom-face vertices sample the
 * block below instead of the fence's own cell, so they're pushed up by one for fences.
 *
 * <p>UniTweaks patches the same instructions, so the whole class is skipped when it is installed
 * (see {@code RetroTweaksMixinPlugin.UNITWEAKS_SUPERSEDED_MIXINS}). The rotated-log renderer must
 * NOT stand down with it, which is why that lives in {@link RotatedLogRenderMixin}.
 */
@Mixin(BlockRenderManager.class)
public abstract class BlockRenderManagerMixin {

	@Shadow public boolean inventoryColorEnabled;

	// Grass block item, top face - the other half of "Grass Block Item Fix" (GrassBlockMixin supplies
	// the texture). The inventory renderer multiplies the whole block by Block.getColor(meta), which
	// GrassBlock leaves white; overriding getColor would tint all six faces, dirt sides included, so
	// the tint goes on just before the top face and comes off after it.
	//
	// The tessellator reads the GL colour at draw(), not when vertices are submitted, so the tint is
	// removed after the draw() following renderTopFace. A flag tracks this rather than an ordinal:
	// render() calls renderTopFace for four block shapes.
	//
	// The colour is scaled like vanilla's: by brightness when inventoryColorEnabled is set, else not
	// at all. That flag must NOT gate the tint - ItemRenderer clears it for the inventory icon.

	@Unique
	private boolean retrotweaks$grassTopTinted;

	@Inject(method = "render(Lnet/minecraft/block/Block;IF)V", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/render/block/BlockRenderManager;renderTopFace(Lnet/minecraft/block/Block;DDDI)V"))
	private void retrotweaks$tintGrassTop(Block block, int meta, float brightness, CallbackInfo ci) {
		if (!Config.BUGFIXES.grassBlockItemFix || !(block instanceof GrassBlock)) return;
		int color = GrassColors.getColor(0.5, 1.0);
		float scale = retrotweaks$itemColorScale(brightness);
		GL11.glColor4f((color >> 16 & 255) / 255.0F * scale,
			(color >> 8 & 255) / 255.0F * scale,
			(color & 255) / 255.0F * scale, 1.0F);
		retrotweaks$grassTopTinted = true;
	}

	@Inject(method = "render(Lnet/minecraft/block/Block;IF)V", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/render/Tessellator;draw()V", shift = At.Shift.AFTER))
	private void retrotweaks$untintAfterGrassTop(Block block, int meta, float brightness, CallbackInfo ci) {
		if (!retrotweaks$grassTopTinted) return;
		retrotweaks$grassTopTinted = false;
		// Back to white, scaled exactly as the tint was, for the remaining faces.
		float scale = retrotweaks$itemColorScale(brightness);
		GL11.glColor4f(scale, scale, scale, 1.0F);
	}

	@Unique
	private float retrotweaks$itemColorScale(float brightness) {
		return this.inventoryColorEnabled ? brightness : 1.0F;
	}

	// Computed once by the first of the four lookups below
	@Unique
	private boolean retrotweaks$isFence = false;

	@WrapOperation(method = "renderSmooth", at = @At(value = "INVOKE", target = "Lnet/minecraft/block/Block;getLuminance(Lnet/minecraft/world/BlockView;III)F", ordinal = 7))
	private float retrotweaks$fenceLuminance1(Block block, BlockView blockView, int x, int y, int z, Operation<Float> original) {
		retrotweaks$isFence = block instanceof FenceBlock && Config.BUGFIXES.fenceLightingFix;
		return original.call(block, blockView, x, retrotweaks$isFence ? y + 1 : y, z);
	}

	@WrapOperation(method = "renderSmooth", at = @At(value = "INVOKE", target = "Lnet/minecraft/block/Block;getLuminance(Lnet/minecraft/world/BlockView;III)F", ordinal = 8))
	private float retrotweaks$fenceLuminance2(Block block, BlockView blockView, int x, int y, int z, Operation<Float> original) {
		return original.call(block, blockView, x, retrotweaks$isFence ? y + 1 : y, z);
	}

	@WrapOperation(method = "renderSmooth", at = @At(value = "INVOKE", target = "Lnet/minecraft/block/Block;getLuminance(Lnet/minecraft/world/BlockView;III)F", ordinal = 9))
	private float retrotweaks$fenceLuminance3(Block block, BlockView blockView, int x, int y, int z, Operation<Float> original) {
		return original.call(block, blockView, x, retrotweaks$isFence ? y + 1 : y, z);
	}

	@WrapOperation(method = "renderSmooth", at = @At(value = "INVOKE", target = "Lnet/minecraft/block/Block;getLuminance(Lnet/minecraft/world/BlockView;III)F", ordinal = 10))
	private float retrotweaks$fenceLuminance4(Block block, BlockView blockView, int x, int y, int z, Operation<Float> original) {
		return original.call(block, blockView, x, retrotweaks$isFence ? y + 1 : y, z);
	}

	/**
	 * The tilted-torch flame quad has no bottom face, so a wall torch seen from below shows a gap.
	 * Adds the missing quad after the flame's fourth vertex. From UniTweaks.
	 */
	@Inject(method = "renderTiltedTorch", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/render/Tessellator;vertex(DDDDD)V", ordinal = 3, shift = At.Shift.AFTER))
	private void retrotweaks$torchBottomFace(Block block, double x, double y, double z, double xTilt, double zTilt, CallbackInfo ci,
			@Local Tessellator tessellator,
			@Local(ordinal = 13) double l,
			@Local(ordinal = 5) double d,
			@Local(ordinal = 6) double e,
			@Local(ordinal = 7) double f17,
			@Local(ordinal = 8) double g18
	) {
		if (!Config.BUGFIXES.torchBottomFaceFix) return;

		// 4 sprite pixels. e..g18 is vanilla's 2-pixel flame-top span already scaled to whatever atlas is
		// bound (RetroAPI's grown terrain atlas rewrites the 256 divisors), so derive it rather than 4/256.
		float shift = (float) (2.0 * (g18 - e));

		tessellator.vertex(x + l + xTilt, y, z - l + zTilt, f17, e + shift);
		tessellator.vertex(x + l + xTilt, y, z + l + zTilt, f17, g18 + shift);
		tessellator.vertex(x - l + xTilt, y, z + l + zTilt, d, g18 + shift);
		tessellator.vertex(x - l + xTilt, y, z - l + zTilt, d, e + shift);
	}
}
