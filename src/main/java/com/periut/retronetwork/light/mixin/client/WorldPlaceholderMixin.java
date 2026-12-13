package com.periut.retronetwork.light.mixin.client;

import com.periut.retronetwork.light.client.LightPlaceholder;

import net.minecraft.world.World;
import net.minecraft.world.chunk.ChunkSource;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link LightPlaceholder}: a chunk stops being one when a packet brings all of it. */
@Mixin(World.class)
public abstract class WorldPlaceholderMixin {

	@Shadow public boolean isRemote;
	@Shadow public abstract ChunkSource getChunkSource();

	@Inject(method = "handleChunkDataUpdate", at = @At("HEAD"))
	private void retronetwork$dataArrived(int x, int y, int z, int sizeX, int sizeY, int sizeZ, byte[] data, CallbackInfo ci) {
		if (!this.isRemote || y > 0 || y + sizeY < 128) return;
		for (int cx = x >> 4; cx <= (x + sizeX - 1) >> 4; cx++) {
			for (int cz = z >> 4; cz <= (z + sizeZ - 1) >> 4; cz++) {
				if (x <= cx * 16 && x + sizeX >= cx * 16 + 16 && z <= cz * 16 && z + sizeZ >= cz * 16 + 16
						&& this.getChunkSource().getChunk(cx, cz) instanceof LightPlaceholder chunk) {
					chunk.retronetwork$setPlaceholder(false);
				}
			}
		}
	}

}
