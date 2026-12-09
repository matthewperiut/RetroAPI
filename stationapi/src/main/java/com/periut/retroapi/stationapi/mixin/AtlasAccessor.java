package com.periut.retroapi.stationapi.mixin;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import net.modificationstation.stationapi.api.client.texture.atlas.Atlas;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * StationAPI's atlas index table, so {@code StationBridgeImpl} can place a RetroAPI sprite at the index
 * RetroAPI handed out at registration instead of the next free one. See {@code StationBridgeImpl#place}.
 */
@Mixin(value = Atlas.class, remap = false)
public interface AtlasAccessor {
	@Accessor("size")
	int retroapi$getSize();

	@Accessor("size")
	void retroapi$setSize(int size);

	@Accessor("textures")
	Int2ObjectMap<Atlas.Sprite> retroapi$getTextures();
}
