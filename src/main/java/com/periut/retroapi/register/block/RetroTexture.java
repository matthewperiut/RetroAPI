package com.periut.retroapi.register.block;

import net.ornithemc.osl.core.api.util.NamespacedIdentifier;

/**
 * Represents a registered texture with a mutable sprite index.
 * The {@link #id} field is updated when the atlas is resolved
 * (during StationAPI's TextureRegisterEvent or our own atlas compositing).
 * <p>
 * Pass this object around and read .id at render time to get the correct atlas index.
 */
public class RetroTexture {
	/** The sprite index in the atlas. Updated during texture resolution. */
	public int id;
	/**
	 * The slot handed out at registration, before any atlas resolved. Mods often copy {@code .id} into
	 * an int at that time (a block's {@code textureId}, an icon array); under StationAPI the sprite is
	 * placed at this index when it is free, so such copies keep naming the right sprite.
	 */
	final int registeredId;
	private final NamespacedIdentifier identifier;

	RetroTexture(NamespacedIdentifier identifier, int initialId) {
		this.identifier = identifier;
		this.id = initialId;
		this.registeredId = initialId;
	}

	public NamespacedIdentifier getIdentifier() {
		return identifier;
	}
}
