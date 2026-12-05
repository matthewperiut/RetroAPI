package com.periut.retrotweaks.mixin.client.render;

import com.periut.retrotweaks.feature.render.ItemTint;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.client.texture.TextureManager;

import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Tints the flat inventory sprite of a block that has a colour, which vanilla only ever does for the
 * three-dimensional ones.
 *
 * <p>{@code renderGuiItem} hands "side lit" blocks (full cubes) to
 * {@code BlockRenderManager.render}, which multiplies by {@link Block#getColor(int)}. Everything
 * else - crossed sprites like tall grass and ferns - is drawn as a flat texture that never asks
 * the block for its colour, so a greyscale sprite stays grey.
 *
 * <p>So this sets the colour just before the draw and resets it to white just after, so the next
 * icon is unaffected. Blocks that answer white are skipped.
 */
@Environment(EnvType.CLIENT)
@Mixin(ItemRenderer.class)
public abstract class ItemSpriteTintMixin {


	@Inject(method = "renderGuiItem(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/client/texture/TextureManager;IIIII)V",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/item/ItemRenderer;drawTexture(IIIIII)V"))
	private void retrotweaks$tintSprite(TextRenderer textRenderer, TextureManager textureManager,
			int id, int meta, int texture, int x, int y, CallbackInfo ci) {
		int color = ItemTint.of(id, meta);
		if (color == ItemTint.NONE) return;
		GL11.glColor4f(ItemTint.red(color), ItemTint.green(color), ItemTint.blue(color), 1.0F);
	}

	@Inject(method = "renderGuiItem(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/client/texture/TextureManager;IIIII)V",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/item/ItemRenderer;drawTexture(IIIIII)V",
			shift = At.Shift.AFTER))
	private void retrotweaks$untintSprite(TextRenderer textRenderer, TextureManager textureManager,
			int id, int meta, int texture, int x, int y, CallbackInfo ci) {
		if (ItemTint.of(id, meta) == ItemTint.NONE) return;
		GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
	}

}
