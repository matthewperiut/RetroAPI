package com.periut.retroapi.facepart.client;

import com.periut.retroapi.facepart.FaceParts;
import com.periut.retroapi.register.rendertype.BlockRenderContext;

/**
 * Draws one type's face parts into the chunk mesh at a host's position, after the host drew itself.
 * {@code sides} is the mask of sides holding this type (all of them in one call, so the parts can be fitted
 * together). In the block-breaking pass ({@code RetroBlockRendererAccess.retroapi$getTextureOverride() >= 0})
 * {@code sides} is only the part being broken: draw its geometry with the override sprite.
 */
@FunctionalInterface
public interface FacePartRenderer {
	void render(BlockRenderContext ctx, FaceParts parts, int sides);
}
