package com.periut.retrotweaks.mixin.world;

import com.periut.retrotweaks.config.Config;
import com.periut.retrotweaks.feature.light.PendingLight;

import net.minecraft.world.LightType;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The chunk's half of {@link PendingLight}. */
@Mixin(Chunk.class)
public abstract class ChunkPendingLightMixin implements PendingLight {

	@Shadow public World world;
	@Shadow @Final public int x;
	@Shadow @Final public int z;

	@Shadow protected abstract void lightGaps(int x, int z);

	/** Freshly generated: the gap updates of its {@code populateHeightMap} were (mostly) dropped. */
	@Unique private boolean retrotweaks$gapsPending;
	/**
	 * Skipped columns, by light type: 256 lowest y then 256 highest y, index {@code z << 4 | x}. Null until
	 * something is skipped; a column with nothing has min > max.
	 */
	@Unique private short[] retrotweaks$skippedSky;
	@Unique private short[] retrotweaks$skippedBlock;

	@Override
	public void retrotweaks$generated() {
		if (!this.world.dimension.hasCeiling && Config.BUGFIXES.chunkBorderLightFix) {
			this.retrotweaks$gapsPending = true;
		}
	}

	@Inject(method = "load", at = @At("TAIL"))
	private void retrotweaks$neighboursArrived(CallbackInfo ci) {
		PendingLight.chunkLoaded(this.world, this.x, this.z);
	}

	@Override
	public boolean retrotweaks$lightPending() {
		return this.retrotweaks$gapsPending || this.retrotweaks$skippedSky != null || this.retrotweaks$skippedBlock != null;
	}

	@Override
	public void retrotweaks$deferLight(LightType type, int localX, int minY, int maxY, int localZ) {
		short[] columns = type == LightType.SKY ? this.retrotweaks$skippedSky : this.retrotweaks$skippedBlock;
		if (columns == null) {
			columns = new short[512];
			java.util.Arrays.fill(columns, 0, 256, Short.MAX_VALUE);
			java.util.Arrays.fill(columns, 256, 512, Short.MIN_VALUE);
			if (type == LightType.SKY) {
				this.retrotweaks$skippedSky = columns;
			} else {
				this.retrotweaks$skippedBlock = columns;
			}
		}
		int i = localZ << 4 | localX;
		columns[i] = (short) Math.min(columns[i], minY);
		columns[i + 256] = (short) Math.max(columns[i + 256], maxY);
	}

	@Override
	public void retrotweaks$flushLight() {
		if (this.retrotweaks$gapsPending) {
			this.retrotweaks$gapsPending = false;
			for (int localX = 0; localX < 16; localX++) {
				for (int localZ = 0; localZ < 16; localZ++) {
					this.lightGaps(localX, localZ);
				}
			}
		}
		this.retrotweaks$requeue(LightType.SKY, this.retrotweaks$skippedSky);
		this.retrotweaks$skippedSky = null;
		this.retrotweaks$requeue(LightType.BLOCK, this.retrotweaks$skippedBlock);
		this.retrotweaks$skippedBlock = null;
	}

	@Unique
	private void retrotweaks$requeue(LightType type, short[] columns) {
		if (columns == null) {
			return;
		}
		for (int i = 0; i < 256; i++) {
			if (columns[i] <= columns[i + 256]) {
				int bx = this.x * 16 + (i & 15);
				int bz = this.z * 16 + (i >> 4);
				this.world.queueLightUpdate(type, bx, columns[i], bz, bx, columns[i + 256], bz);
			}
		}
	}
}
