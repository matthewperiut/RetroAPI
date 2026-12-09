package com.periut.retroapi.stationapi;

import net.modificationstation.stationapi.api.client.StationRenderAPI;
import net.modificationstation.stationapi.api.client.texture.NativeImage;
import net.modificationstation.stationapi.api.client.texture.Sprite;
import net.modificationstation.stationapi.api.client.texture.SpriteAtlasTexture;
import net.modificationstation.stationapi.api.client.texture.atlas.Atlases;
import net.modificationstation.stationapi.api.util.Identifier;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.nio.ByteOrder;

/**
 * Client half of {@code StationBridge#atlasSprite} / {@code atlasSpritePixels} / {@code uploadAtlasSprite}:
 * reads and rewrites one sprite of StationAPI's game atlas (terrain and items share it) in place. Only
 * {@link StationBridgeImpl} names this class, and only from those client calls, so a dedicated server never
 * links the renderer types.
 */
final class StationAtlasSprites {
	private static final Logger LOGGER = LogManager.getLogger("RetroAPI/StationAPI");
	/** NativeImage keeps RGBA bytes in a native-order buffer, so getColor is ABGR on little-endian machines. */
	private static final boolean LITTLE = ByteOrder.nativeOrder() == ByteOrder.LITTLE_ENDIAN;
	private static boolean warned;

	private StationAtlasSprites() {}

	private static SpriteAtlasTexture atlas() {
		return StationRenderAPI.getBakedModelManager().getAtlas(Atlases.GAME_ATLAS_TEXTURE);
	}

	static Object sprite(String id) {
		try {
			SpriteAtlasTexture atlas = atlas();
			if (atlas == null) return null;
			Sprite sprite = atlas.getSprite(Identifier.of(id));
			// A missing id answers the missing sprite; only hand out the one asked for.
			return sprite != null && Identifier.of(id).equals(sprite.getContents().getId()) ? sprite : null;
		} catch (RuntimeException e) {
			// Before the first resource reload the baked model manager has no atlases yet.
			return null;
		}
	}

	static int[] pixels(Object handle) {
		try {
			NativeImage image = ((Sprite) handle).getContents().getBaseFrame();
			int w = image.getWidth(), h = image.getHeight();
			if (w != h) return null;
			int[] argb = new int[w * h];
			for (int y = 0; y < h; y++) {
				for (int x = 0; x < w; x++) {
					argb[y * w + x] = toArgb(image.getColor(x, y));
				}
			}
			return argb;
		} catch (RuntimeException e) {
			warn("read", e);
			return null;
		}
	}

	static boolean upload(Object handle, int[] argb) {
		try {
			Sprite sprite = (Sprite) handle;
			NativeImage image = sprite.getContents().getBaseFrame();
			int w = image.getWidth(), h = image.getHeight();
			if (argb.length != w * h) return false;
			for (int y = 0; y < h; y++) {
				for (int x = 0; x < w; x++) {
					image.setColor(x, y, fromArgb(argb[y * w + x]));
				}
			}
			// Sprite.upload is a glTexSubImage2D into the bound texture (as the atlas's own animation tick does).
			atlas().bindTexture();
			sprite.upload();
			return true;
		} catch (RuntimeException e) {
			warn("upload", e);
			return false;
		}
	}

	private static int toArgb(int c) {
		if (!LITTLE) return (c >>> 8) | (c << 24); // RGBA -> ARGB
		return (c & 0xFF00FF00) | ((c >> 16) & 0xFF) | ((c & 0xFF) << 16); // ABGR -> ARGB
	}

	private static int fromArgb(int c) {
		if (!LITTLE) return (c << 8) | (c >>> 24);
		return (c & 0xFF00FF00) | ((c >> 16) & 0xFF) | ((c & 0xFF) << 16);
	}

	private static void warn(String what, RuntimeException e) {
		if (!warned) {
			warned = true;
			LOGGER.warn("Could not {} a StationAPI atlas sprite", what, e);
		}
	}
}
