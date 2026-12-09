package com.periut.retroapi.facepart.client;

import com.periut.retroapi.facepart.FacePartHit;
import com.periut.retroapi.facepart.FacePartHost;
import com.periut.retroapi.facepart.FaceParts;
import com.periut.retroapi.facepart.RetroFaceParts;
import com.periut.retroapi.register.rendertype.BlockRenderContext;
import com.periut.retroapi.register.rendertype.RetroBlockRendererAccess;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.util.hit.HitResult;

/**
 * Client half of {@link RetroFaceParts}: renderers by part type id, and the call a host's chunk renderer makes.
 *
 * <pre>
 * boolean renderMyHost(BlockRenderContext ctx) {
 *     if (RetroFacePartRenderers.isBreakingPart(ctx)) {
 *         return RetroFacePartRenderers.render(ctx);   // crack on the part only, not on the host
 *     }
 *     ... draw the host ...
 *     RetroFacePartRenderers.render(ctx);
 *     return true;
 * }
 * </pre>
 */
public final class RetroFacePartRenderers {
	private static final Map<String, FacePartRenderer> RENDERERS = new ConcurrentHashMap<>();

	private RetroFacePartRenderers() {
	}

	/** Called by RetroAPI's client init. */
	public static void init() {
		RetroFaceParts.clientTarget = RetroFacePartRenderers::crosshair;
	}

	public static void register(String typeId, FacePartRenderer renderer) {
		RENDERERS.put(typeId, renderer);
	}

	/** The client's crosshair target, or null. */
	public static HitResult crosshair() {
		Object game = FabricLoader.getInstance().getGameInstance();
		return game instanceof Minecraft mc ? mc.crosshairTarget : null;
	}

	private static int crackSprite(BlockRenderContext ctx) {
		return ctx.getBlockRenderer() instanceof RetroBlockRendererAccess a ? a.retroapi$getTextureOverride() : -1;
	}

	/** The side of the part at ctx's position under the crosshair, or -1. */
	private static int targetedSide(BlockRenderContext ctx, FaceParts parts) {
		HitResult hit = crosshair();
		if (hit instanceof FacePartHit fh && hit.blockX == ctx.getX() && hit.blockY == ctx.getY() && hit.blockZ == ctx.getZ()
			&& parts.has(fh.facePart)) {
			return fh.facePart;
		}
		return -1;
	}

	/** True in the block-breaking pass when the player is breaking a face part here (not the host). */
	public static boolean isBreakingPart(BlockRenderContext ctx) {
		FacePartHost h = RetroFaceParts.hostAt(ctx.getWorld(), ctx.getX(), ctx.getY(), ctx.getZ());
		return h != null && crackSprite(ctx) >= 0 && targetedSide(ctx, h.getFaceParts()) >= 0;
	}

	/**
	 * Draws the parts of the host at ctx's position. In the block-breaking pass only the part being broken
	 * (nothing when the host itself is being broken). True when something was drawn.
	 */
	public static boolean render(BlockRenderContext ctx) {
		FacePartHost h = RetroFaceParts.hostAt(ctx.getWorld(), ctx.getX(), ctx.getY(), ctx.getZ());
		if (h == null) {
			return false;
		}
		FaceParts parts = h.getFaceParts();
		int todo = parts.mask();
		if (crackSprite(ctx) >= 0) {
			int side = targetedSide(ctx, parts);
			todo = side < 0 ? 0 : 1 << side;
		}
		boolean drew = false;
		while (todo != 0) {
			String type = parts.getType(Integer.numberOfTrailingZeros(todo));
			int sides = 0;
			for (int s = 0; s < 6; s++) {
				if ((todo & 1 << s) != 0 && type.equals(parts.getType(s))) {
					sides |= 1 << s;
				}
			}
			todo &= ~sides;
			FacePartRenderer r = RENDERERS.get(type);
			if (r != null) {
				r.render(ctx, parts, sides);
				drew = true;
			}
		}
		return drew;
	}
}
