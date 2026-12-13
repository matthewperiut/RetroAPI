package com.periut.retrotweaks.mixin.world.saving;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.periut.retrotweaks.feature.saving.BackgroundSaving;

import net.minecraft.world.chunk.storage.RegionChunkStorage;
import net.minecraft.world.chunk.storage.RegionIo;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.io.DataOutputStream;
import java.io.File;

/**
 * "Background Saving": the chunk NBT is written uncompressed into a buffer that, on close, queues the
 * compression and region write on the I/O thread. Everything else in {@code saveChunk} (session lock
 * check, NBT build and every mod's hook on it, size on disk) is untouched.
 */
@Mixin(RegionChunkStorage.class)
public class RegionChunkStorageSaveMixin {

	/** Diagnostics only ({@code -Dretrotweaks.saveLog}): every chunk save counts as save work. */
	@com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod(method = "saveChunk")
	private void retrotweaks$timeSave(net.minecraft.world.World world, net.minecraft.world.chunk.Chunk chunk, Operation<Void> original) {
		if (!BackgroundSaving.LOG) {
			original.call(world, chunk);
			return;
		}
		com.periut.retrotweaks.feature.saving.SaveTickLog.begin("chunk save");
		long start = System.nanoTime();
		try {
			original.call(world, chunk);
		} finally {
			long took = System.nanoTime() - start;
			if (took > 4_000_000L) {
				int entities = 0;
				for (java.util.List<?> list : chunk.entities) entities += list.size();
				com.periut.retrotweaks.RetroTweaks.LOGGER.info("[savetick] slow chunk save [{}, {}]: {} ms, {} entities, {} block entities",
					chunk.x, chunk.z, String.format("%.1f", took / 1e6), entities, chunk.blockEntities.size());
			}
			com.periut.retrotweaks.feature.saving.SaveTickLog.end();
		}
	}

	@WrapOperation(method = "saveChunk", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/chunk/storage/RegionIo;getChunkOutputStream(Ljava/io/File;II)Ljava/io/DataOutputStream;"))
	private DataOutputStream retrotweaks$bufferForBackground(File dir, int chunkX, int chunkZ, Operation<DataOutputStream> original) {
		if (!BackgroundSaving.enabled()) {
			if (BackgroundSaving.queued() > 0) {
				BackgroundSaving.flushAll(); // switched off mid-session: older queued copies must land first
			}
			return original.call(dir, chunkX, chunkZ);
		}
		return new DataOutputStream(new BackgroundSaving.PendingChunkStream(RegionIo.getRegionFile(dir, chunkX, chunkZ), chunkX & 31, chunkZ & 31));
	}
}
