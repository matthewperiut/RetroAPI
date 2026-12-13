package com.periut.retrotweaks.mixin.world.saving;

import com.periut.retrotweaks.feature.saving.BackgroundSaving;

import net.minecraft.world.chunk.storage.RegionFile;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.RandomAccessFile;
import java.util.ArrayList;
import java.util.concurrent.atomic.AtomicReferenceArray;

/** "Background Saving": a region file's chunks waiting for the I/O thread, and its write state. */
@Mixin(RegionFile.class)
public abstract class RegionFileMixin implements BackgroundSaving.Region {

	@Shadow private RandomAccessFile randomAccessFile;
	@Shadow @Final private int[] chunkBlockInfo;
	@Shadow @Final private int[] chunkSaveTimes;
	@Shadow private ArrayList<Boolean> blockEmptyFlags;
	@Shadow private int bytesWritten;

	@Unique private final AtomicReferenceArray<byte[]> retrotweaks$pending = new AtomicReferenceArray<>(1024);

	/** A save still waiting for the I/O thread is the chunk's current copy. Runs under the region's lock. */
	@Inject(method = "getChunkInputStream", at = @At("HEAD"), cancellable = true)
	private void retrotweaks$readPending(int chunkX, int chunkZ, CallbackInfoReturnable<DataInputStream> cir) {
		if (chunkX < 0 || chunkX >= 32 || chunkZ < 0 || chunkZ >= 32) {
			return;
		}
		byte[] raw = this.retrotweaks$pending.get(chunkX + chunkZ * 32);
		if (raw != null) {
			cir.setReturnValue(new DataInputStream(new ByteArrayInputStream(raw)));
		}
	}

	@Inject(method = "hasChunkData", at = @At("RETURN"), cancellable = true)
	private void retrotweaks$hasPending(int chunkX, int chunkZ, CallbackInfoReturnable<Boolean> cir) {
		if (!cir.getReturnValueZ() && chunkX >= 0 && chunkX < 32 && chunkZ >= 0 && chunkZ < 32
			&& this.retrotweaks$pending.get(chunkX + chunkZ * 32) != null) {
			cir.setReturnValue(true);
		}
	}

	@Override
	public AtomicReferenceArray<byte[]> retrotweaks$pending() {
		return this.retrotweaks$pending;
	}

	@Override
	public RandomAccessFile retrotweaks$file() {
		return this.randomAccessFile;
	}

	@Override
	public int[] retrotweaks$chunkBlockInfo() {
		return this.chunkBlockInfo;
	}

	@Override
	public int[] retrotweaks$chunkSaveTimes() {
		return this.chunkSaveTimes;
	}

	@Override
	public ArrayList<Boolean> retrotweaks$blockEmptyFlags() {
		return this.blockEmptyFlags;
	}

	@Override
	public void retrotweaks$addBytesWritten(int bytes) {
		synchronized (this) {
			this.bytesWritten += bytes;
		}
	}
}
