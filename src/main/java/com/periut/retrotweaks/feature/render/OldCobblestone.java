package com.periut.retrotweaks.feature.render;

import com.periut.retroapi.compat.StationBridge;
import com.periut.retroapi.compat.StationBridges;
import com.periut.retrotweaks.RetroTweaks;
import com.periut.retrotweaks.compat.Mods;
import com.periut.retrotweaks.config.Config;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.Arrays;

/**
 * "Use Old Cobblestone Texture" ({@link Config.Textures#oldCobblestoneTexture}): the Beta 1.6 cobblestone tile
 * (Beta 1.7 redrew it) in terrain slot 16. Blocks and the cobblestone item icon both sample that one tile, so
 * nothing else needs touching, and UVs never change, so no chunk has to be rebuilt.
 *
 * <p>Only the default pack's tile is swapped: a pack whose tile is not byte-for-byte vanilla b1.7.3's is left
 * alone. The pack's own tile is kept so turning the option off puts it back.
 *
 * <p>Without StationAPI the vanilla TextureManager uploads the atlas (RetroAPI's expanded one included) and
 * {@code OldCobblestoneTextureMixin} patches the image on its way up. Under StationAPI the arsenic atlas
 * holds {@code minecraft:block/cobblestone} as its own sprite, patched through the StationAPI bridge. Live
 * toggles are a glTexSubImage2D of that one tile from {@link #tick}, which RetroDragon's texture shadow and
 * mip rebuild follow.
 */
@Environment(EnvType.CLIENT)
public final class OldCobblestone {
	private OldCobblestone() {}

	private static final String SPRITE = "minecraft:block/cobblestone";
	private static final String OLD_TILE = "/assets/" + RetroTweaks.MOD_ID + "/textures/legacy/cobblestone_b1.6.png";
	/** {@code Arrays.hashCode} of vanilla b1.7.3's cobblestone tile (terrain.png 0,16 16x16) as ARGB. */
	private static final int VANILLA_HASH = 1440267384;
	private static final int TILE = 16;

	private static int[] oldTile;
	private static boolean oldTileLoaded;

	/** The active pack's tile, as it was before this replaced it. */
	private static int[] original;
	/** The active pack's tile is vanilla's, so it may be swapped. */
	private static boolean replaceable;
	/** The old tile is what is on the GPU now. */
	private static boolean applied;
	/** Vanilla path: the terrain texture's GL name. */
	private static int terrainGlId = -1;
	/** StationAPI path: the sprite handle last seen; a new one means the atlas was rebuilt. */
	private static Object stationSprite;

	private static boolean wanted() {
		return Boolean.TRUE.equals(Config.TEXTURES.oldCobblestoneTexture);
	}

	private static boolean isVanilla(int[] tile) {
		return tile != null && tile.length == TILE * TILE && Arrays.hashCode(tile) == VANILLA_HASH;
	}

	private static int[] oldTile() {
		if (!oldTileLoaded) {
			oldTileLoaded = true;
			try (InputStream in = OldCobblestone.class.getResourceAsStream(OLD_TILE)) {
				BufferedImage image = in == null ? null : ImageIO.read(in);
				if (image != null && image.getWidth() == TILE && image.getHeight() == TILE) {
					oldTile = image.getRGB(0, 0, TILE, TILE, null, 0, TILE);
				} else {
					RetroTweaks.LOGGER.warn("Old cobblestone texture {} is missing or not 16x16", OLD_TILE);
				}
			} catch (Exception e) {
				RetroTweaks.LOGGER.warn("Could not read the old cobblestone texture", e);
			}
		}
		return oldTile;
	}

	/**
	 * Vanilla path, from {@code TextureManager.load(BufferedImage, int)} for the terrain texture: remembers the
	 * pack's tile and returns the image to upload (a patched copy when the option is on).
	 */
	public static BufferedImage onTerrainUpload(BufferedImage image, int glId) {
		terrainGlId = glId;
		applied = false;
		if (image.getWidth() < TILE || image.getHeight() < 2 * TILE) {
			replaceable = false;
			return image;
		}
		original = image.getRGB(0, TILE, TILE, TILE, null, 0, TILE);
		replaceable = isVanilla(original);
		if (!replaceable || !wanted() || oldTile() == null) {
			return image;
		}
		// A copy: the image may be paletted, or held elsewhere (RetroAPI's diagnostics, a pack cache).
		BufferedImage patched = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_ARGB);
		patched.getGraphics().drawImage(image, 0, 0, null);
		patched.setRGB(0, TILE, TILE, TILE, oldTile, 0, TILE);
		applied = true;
		return patched;
	}

	/** Client tick: picks up a rebuilt StationAPI atlas and applies a toggled option. */
	public static void tick(Minecraft minecraft) {
		if (Mods.HAS_STATIONAPI) {
			tickStation();
			return;
		}
		if (terrainGlId < 0 || !replaceable || wanted() == applied || oldTile() == null) {
			return;
		}
		boolean want = wanted();
		uploadTile(terrainGlId, want ? oldTile : original,
			minecraft.options != null && minecraft.options.anaglyph3d);
		applied = want;
	}

	private static void tickStation() {
		StationBridge bridge = StationBridges.get();
		Object sprite = bridge.atlasSprite(SPRITE);
		if (sprite == null) {
			return;
		}
		if (sprite != stationSprite) {
			stationSprite = sprite;
			original = bridge.atlasSpritePixels(sprite);
			replaceable = isVanilla(original);
			applied = false;
		}
		if (!replaceable || wanted() == applied || oldTile() == null) {
			return;
		}
		boolean want = wanted();
		if (bridge.uploadAtlasSprite(sprite, want ? oldTile : original)) {
			applied = want;
		} else {
			replaceable = false; // logged once by the bridge; stop retrying every tick
		}
	}

	/** Uploads one 16x16 tile at terrain slot 16 the way TextureManager.load would have. */
	private static void uploadTile(int glId, int[] argb, boolean anaglyph) {
		ByteBuffer buffer = BufferUtils.createByteBuffer(argb.length * 4);
		for (int c : argb) {
			int a = c >>> 24, r = c >> 16 & 0xFF, g = c >> 8 & 0xFF, b = c & 0xFF;
			if (anaglyph) {
				int nr = (r * 30 + g * 59 + b * 11) / 100;
				int ng = (r * 30 + g * 70) / 100;
				int nb = (r * 30 + b * 70) / 100;
				r = nr;
				g = ng;
				b = nb;
			}
			buffer.put((byte) r).put((byte) g).put((byte) b).put((byte) a);
		}
		buffer.flip();
		GL11.glBindTexture(GL11.GL_TEXTURE_2D, glId);
		GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, TILE, TILE, TILE, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, buffer);
	}
}
