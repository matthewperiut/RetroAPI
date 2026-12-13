package com.periut.retrotweaks.mixin.world.saving;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.periut.retroapi.storage.SidecarManager;
import com.periut.retrotweaks.RetroTweaks;
import com.periut.retrotweaks.feature.saving.BackgroundSaving;
import com.periut.retrotweaks.feature.saving.SaveTickLog;
import com.periut.retrotweaks.feature.saving.SpreadAutosave;

import net.minecraft.client.gui.screen.LoadingDisplay;
import net.minecraft.world.World;
import net.minecraft.world.chunk.ChunkSource;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The world's side of "Spread Autosave" and "Background Saving".
 *
 * <ul>
 *   <li>The periodic autosave in {@code tick} saves the level at once and then starts a chunk pass that
 *       {@link #retrotweaks$continuePass} runs a little of every tick.
 *   <li>An explicit full save ({@code saveWithLoadingDisplay(true, ..)}: {@code save-all}, server stop,
 *       leaving a singleplayer world) ends with the RetroAPI sidecars snapshotted and every queued
 *       write on disk, so a stop or {@code save-all} followed by a crash loses nothing.
 * </ul>
 */
@Mixin(World.class)
public abstract class WorldSaveMixin {

	@Shadow protected ChunkSource chunkSource;
	@Shadow public boolean isRemote;

	@Shadow
	private void save() {
		throw new AssertionError();
	}

	/** Next chunk-list index of the running autosave pass; -1 when none is running. */
	@Unique private int retrotweaks$saveCursor = -1;
	@Unique private long retrotweaks$passStart;

	@WrapOperation(method = "tick()V", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/World;saveWithLoadingDisplay(ZLnet/minecraft/client/gui/screen/LoadingDisplay;)V"))
	private void retrotweaks$spreadAutosave(World world, boolean saveEntities, LoadingDisplay display, Operation<Void> original) {
		long start = System.nanoTime();
		if (((World) (Object) this).dimension.id == 0) {
			SaveTickLog.autosaveStart = true;
		}
		if (!SpreadAutosave.enabled() || this.isRemote || !(this.chunkSource instanceof SpreadAutosave.Host)) {
			SaveTickLog.begin("vanilla autosave");
			try {
				original.call(world, saveEntities, display);
			} finally {
				SaveTickLog.end();
			}
			if (BackgroundSaving.LOG) {
				RetroTweaks.LOGGER.info("[save] dim {} autosave (vanilla, all at once): {} ms on the main thread",
					((World) (Object) this).dimension.id, String.format("%.2f", (System.nanoTime() - start) / 1e6));
			}
			return;
		}
		if (!this.chunkSource.canSave()) {
			return;
		}
		// Level first, exactly as vanilla's saveWithLoadingDisplay does (mods hook save(), and RetroAPI
		// snapshots its sidecars when level.dat is written); the chunks follow over the next ticks.
		SaveTickLog.begin("level save");
		try {
			this.save();
		} finally {
			SaveTickLog.end();
		}
		if (this.retrotweaks$saveCursor < 0) {
			SpreadAutosave.chunksSaved = 0;
			SpreadAutosave.chunkNanos = 0L;
			this.retrotweaks$passStart = System.nanoTime();
		}
		this.retrotweaks$saveCursor = 0;
		if (BackgroundSaving.LOG) {
			RetroTweaks.LOGGER.info("[save] dim {} autosave: level {} ms (storage.save {} ms, RetroAPI sidecar snapshot {} ms of that); chunk pass starts",
				((World) (Object) this).dimension.id, String.format("%.2f", (System.nanoTime() - start) / 1e6),
				String.format("%.2f", retrotweaks$levelDatNanos / 1e6), String.format("%.2f", SidecarManager.lastSaveNanos / 1e6));
		}
	}

	@Unique private static long retrotweaks$levelDatNanos;

	/** Diagnostics only: level.dat's share of {@code save()} (RetroAPI's sidecar snapshot rides on it). */
	@WrapOperation(method = "save()V", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/storage/WorldStorage;save(Lnet/minecraft/world/WorldProperties;Ljava/util/List;)V"))
	private void retrotweaks$timeLevelDat(net.minecraft.world.storage.WorldStorage storage, net.minecraft.world.WorldProperties properties,
		java.util.List<?> players, Operation<Void> original) {
		long start = System.nanoTime();
		original.call(storage, properties, players);
		retrotweaks$levelDatNanos = System.nanoTime() - start;
	}

	@Inject(method = "tick()V", at = @At("TAIL"))
	private void retrotweaks$continuePass(CallbackInfo ci) {
		if (!this.isRemote) {
			SaveTickLog.begin("commit");
			try {
				BackgroundSaving.commitIfDue();
			} finally {
				SaveTickLog.end();
			}
		}
		int cursor = this.retrotweaks$saveCursor;
		if (cursor < 0) {
			return;
		}
		if (!this.chunkSource.canSave() || !(this.chunkSource instanceof SpreadAutosave.Host host)) {
			this.retrotweaks$saveCursor = -1;
			return;
		}
		SaveTickLog.begin("pass slice");
		try {
			cursor = host.retrotweaks$saveSome(cursor, System.nanoTime() + SpreadAutosave.BUDGET_NANOS);
			if (cursor < 0) {
				SidecarManager.saveAll();
			}
		} finally {
			SaveTickLog.end();
		}
		this.retrotweaks$saveCursor = cursor;
		if (cursor < 0) {
			// Sidecars after their chunks: same FIFO queue, so on disk the chunk is never newer than
			// the sidecar snapshot that follows it for longer than one queue drain.
			if (BackgroundSaving.LOG) {
				RetroTweaks.LOGGER.info("[save] dim {} chunk pass done: {} chunks, {} ms main thread over {} ms; sidecars {} ms; io queue {} (io {} chunks {} ms, {} superseded)",
					((World) (Object) this).dimension.id, SpreadAutosave.chunksSaved,
					String.format("%.2f", SpreadAutosave.chunkNanos / 1e6),
					(System.nanoTime() - this.retrotweaks$passStart) / 1_000_000L,
					String.format("%.2f", SidecarManager.lastSaveNanos / 1e6),
					BackgroundSaving.queued(), BackgroundSaving.IO_CHUNKS.get(),
					BackgroundSaving.IO_NANOS.get() / 1_000_000L, BackgroundSaving.IO_SKIPPED.get());
			}
		}
	}

	@Inject(method = "saveWithLoadingDisplay", at = @At("TAIL"))
	private void retrotweaks$flushOnFullSave(boolean saveEntities, LoadingDisplay display, CallbackInfo ci) {
		if (!saveEntities || this.isRemote) {
			return;
		}
		// A full save just went through every chunk: a running pass has nothing left to do.
		this.retrotweaks$saveCursor = -1;
		long start = System.nanoTime();
		BackgroundSaving.flushAll();
		if (BackgroundSaving.LOG) {
			RetroTweaks.LOGGER.info("[save] dim {} full save flushed to disk in {} ms",
				((World) (Object) this).dimension.id, String.format("%.2f", (System.nanoTime() - start) / 1e6));
		}
	}
}
