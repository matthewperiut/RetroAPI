package com.periut.retrotweaks.mixin.world;

import net.minecraft.world.chunk.storage.RegionChunkStorage;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.io.File;

/** The world folder a region storage reads from, so "Server Chunk Queue" can tell saved chunks from new ones. */
@Mixin(RegionChunkStorage.class)
public interface RegionChunkStorageAccessor {
	@Accessor("dir")
	File retrotweaks$getDir();
}
