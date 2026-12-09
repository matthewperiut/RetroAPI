package com.periut.retrotweaks.mixin.client.render;

import com.llamalad7.mixinextras.sugar.Local;
import com.periut.retrotweaks.feature.render.OldCobblestone;
import net.minecraft.client.texture.TextureManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.awt.image.BufferedImage;
import java.util.HashMap;

/**
 * Every upload of the vanilla terrain atlas (the first load, RetroAPI's expanded composite, a pack switch or
 * texture reload) goes through {@code load(BufferedImage, int)}; swap the cobblestone tile on its way up.
 * Vanilla's very first terrain upload runs before the id is in {@code textures}, but RetroAPI composites and
 * uploads it again straight after, by which point it is. Under StationAPI "/terrain.png" never enters
 * {@code textures} (arsenic answers it with its own atlas), so this does nothing there.
 */
@Mixin(TextureManager.class)
public abstract class OldCobblestoneTextureMixin {
	@Shadow
	private HashMap<String, Integer> textures;

	@ModifyVariable(method = "load(Ljava/awt/image/BufferedImage;I)V", at = @At("HEAD"), argsOnly = true)
	private BufferedImage retrotweaks$oldCobblestone(BufferedImage image, @Local(argsOnly = true) int id) {
		Integer terrain = this.textures.get("/terrain.png");
		return terrain != null && terrain == id ? OldCobblestone.onTerrainUpload(image, id) : image;
	}
}
