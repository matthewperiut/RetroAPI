package com.periut.retroapi.register.rendertype;

/**
 * Implemented by a block of a custom render type whose item form depends on the metadata.
 *
 * <p>Beta's {@code Block.setupRenderBoundingBox()} takes no metadata, so a block that shares one id
 * across differently-shaped metas (a slab-like monitor at meta 0, a full cube at meta 3) could only draw
 * one shape as an item. When the block implements this, RetroAPI calls it instead of
 * {@code setupRenderBoundingBox()} before drawing the item, with the stack's metadata.
 */
public interface ItemRenderBounds {
	/** Set the block's bounding box ({@code setBoundingBox}) for the item form of {@code meta}. */
	void setupItemRenderBounds(int meta);
}
