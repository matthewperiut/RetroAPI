package com.periut.retronetwork.light.mixin.server;

import com.periut.retronetwork.light.server.LightDirty;
import com.periut.retronetwork.light.server.LightSyncServer;

import net.minecraft.world.LightType;
import net.minecraft.world.chunk.Chunk;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Records which light sections of a server chunk changed, for {@link LightSyncServer}: every light write
 * ({@code setLight}, which {@code World.setLight} and so every light update goes through) and the sky
 * light {@code updateHeightMap} writes straight into the column when a block changes the height map.
 */
@Mixin(Chunk.class)
public abstract class ChunkLightDirtyMixin implements LightDirty {

	@Shadow public abstract int getLight(LightType type, int x, int y, int z);
	@Shadow public abstract int getHeight(int x, int z);

	/** Bits 0-7 sky, 8-15 block. */
	@Unique private int retronetwork$lightDirty;
	@Unique private int retronetwork$heightBefore;

	@Unique
	private void retronetwork$mark(int bits) {
		int before = this.retronetwork$lightDirty;
		if ((before | bits) != before) {
			this.retronetwork$lightDirty = before | bits;
			if (before == 0) LightSyncServer.dirtied((Chunk) (Object) this);
		}
	}

	@Override
	public int retronetwork$takeLightDirty() {
		int bits = this.retronetwork$lightDirty;
		this.retronetwork$lightDirty = 0;
		return bits;
	}

	@Inject(method = "setLight", at = @At("HEAD"))
	private void retronetwork$lightChanged(LightType type, int x, int y, int z, int value, CallbackInfo ci) {
		if (y >= 0 && y < 128 && LightSyncServer.active() && this.getLight(type, x, y, z) != value) {
			this.retronetwork$mark(1 << ((y >> 4) + (type == LightType.BLOCK ? 8 : 0)));
		}
	}

	@Inject(method = "updateHeightMap", at = @At("HEAD"))
	private void retronetwork$heightBefore(int x, int y, int z, CallbackInfo ci) {
		this.retronetwork$heightBefore = this.getHeight(x, z);
	}

	/** The column's sky light was rewritten from the lower of the two heights (less up to 15 below it) to the higher. */
	@Inject(method = "updateHeightMap", at = @At("RETURN"))
	private void retronetwork$heightChanged(int x, int y, int z, CallbackInfo ci) {
		int after = this.getHeight(x, z);
		int before = this.retronetwork$heightBefore;
		if (after != before && LightSyncServer.active()) {
			int low = Math.max(0, Math.min(before, after) - 16) >> 4;
			int high = Math.min(127, Math.max(before, after)) >> 4;
			int bits = 0;
			for (int s = low; s <= high; s++) bits |= 1 << s;
			this.retronetwork$mark(bits);
		}
	}
}
