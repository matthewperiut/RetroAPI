package com.periut.retroapi.mixin.client.atlas;

import com.periut.retroapi.client.texture.AtlasExpander;
import com.periut.retroapi.client.texture.RetroAnimatedTexture;
import net.minecraft.client.resource.pack.TexturePack;
import net.minecraft.client.resource.pack.TexturePacks;
import net.minecraft.client.texture.TextureManager;
import net.minecraft.client.util.GlAllocationUtils;
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.ByteBuffer;
import com.periut.retroapi.RetroAPI;

@Mixin(TextureManager.class)
public abstract class TextureManagerMixin {
	@Shadow
	private TexturePacks texturePacks;

	@Shadow
	public abstract void load(BufferedImage image, int id);

	@Shadow
	@Mutable
	private ByteBuffer imageBuffer;

	/**
	 * Vanilla uploads every texture through a fixed 1 MiB buffer, so nothing above 512x512 fits. The expanded
	 * atlas outgrows that once enough mods add sprites; grow the buffer to fit whatever is being uploaded.
	 */
	@Inject(method = "load(Ljava/awt/image/BufferedImage;I)V", at = @At("HEAD"))
	private void retroapi$growImageBuffer(BufferedImage image, int id, CallbackInfo ci) {
		int bytes = image.getWidth() * image.getHeight() * 4;
		if (this.imageBuffer.capacity() < bytes) {
			this.imageBuffer = GlAllocationUtils.allocateByteBuffer(bytes);
		}
	}

	@Unique
	private int retroapi$terrainTextureId = -1;
	@Unique
	private int retroapi$itemsTextureId = -1;

	@Inject(method = "getTextureId(Ljava/lang/String;)I", at = @At("RETURN"))
	private void retroapi$onLoadTexture(String path, CallbackInfoReturnable<Integer> cir) {
		int textureId = cir.getReturnValueI();

		if ("/terrain.png".equals(path) && retroapi$terrainTextureId == -1) {
			retroapi$terrainTextureId = textureId;
			retroapi$compositeAtlas("/terrain.png", textureId, true);
		} else if ("/gui/items.png".equals(path) && retroapi$itemsTextureId == -1) {
			retroapi$itemsTextureId = textureId;
			retroapi$compositeAtlas("/gui/items.png", textureId, false);
		}
	}

	@Inject(method = "reload", at = @At("RETURN"))
	private void retroapi$onReload(CallbackInfo ci) {
		if (retroapi$terrainTextureId != -1) {
			retroapi$compositeAtlas("/terrain.png", retroapi$terrainTextureId, true);
		}
		if (retroapi$itemsTextureId != -1) {
			retroapi$compositeAtlas("/gui/items.png", retroapi$itemsTextureId, false);
		}
	}

	/**
	 * Drives RetroAPI's atlas animators, which upload themselves rather than ride vanilla's
	 * DynamicTexture loop (its math hardcodes 16px sprites and the 256px atlas; see RetroAnimatedTexture).
	 */
	@Inject(method = "tick", at = @At("RETURN"))
	private void retroapi$tickAnimations(CallbackInfo ci) {
		if (retroapi$terrainTextureId != -1 && !AtlasExpander.terrainAnimators.isEmpty()) {
			GL11.glBindTexture(GL11.GL_TEXTURE_2D, retroapi$terrainTextureId);
			for (RetroAnimatedTexture animator : AtlasExpander.terrainAnimators) {
				animator.tick();
				animator.upload();
			}
		}
		if (retroapi$itemsTextureId != -1 && !AtlasExpander.itemAnimators.isEmpty()) {
			GL11.glBindTexture(GL11.GL_TEXTURE_2D, retroapi$itemsTextureId);
			for (RetroAnimatedTexture animator : AtlasExpander.itemAnimators) {
				animator.tick();
				animator.upload();
			}
		}
	}

	@Unique
	private void retroapi$compositeAtlas(String path, int textureId, boolean isTerrain) {
		try {
			TexturePack pack = texturePacks.selected;
			InputStream is = pack.getResource(path);
			if (is != null) {
				BufferedImage original = ImageIO.read(is);
				is.close();
				BufferedImage modified = isTerrain
					? AtlasExpander.expandTerrainAtlas(original)
					: AtlasExpander.expandItemAtlas(original);
				load(modified, textureId);
			}
		} catch (Exception e) {
			RetroAPI.LOGGER.error("Could not expand the texture atlas", e);
		}
	}
}
