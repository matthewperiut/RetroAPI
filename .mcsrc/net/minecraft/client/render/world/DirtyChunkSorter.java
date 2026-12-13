package net.minecraft.client.render.world;

import java.util.Comparator;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.chunk.ChunkBuilder;
import net.minecraft.entity.LivingEntity;

@Environment(EnvType.CLIENT)
public class DirtyChunkSorter implements Comparator<ChunkBuilder> {
	private LivingEntity camera;

	public DirtyChunkSorter(LivingEntity camera) {
		this.camera = camera;
	}

	public int compare(ChunkBuilder chunkBuilder, ChunkBuilder chunkBuilder2) {
		int i = chunkBuilder.inFrustum;
		int j = chunkBuilder2.inFrustum;
		if (i != 0 && j == 0) {
			return 1;
		} else if (j != 0 && i == 0) {
			return -1;
		} else {
			double d = chunkBuilder.squaredDistanceTo(this.camera);
			double e = chunkBuilder2.squaredDistanceTo(this.camera);
			if (d < e) {
				return 1;
			} else if (d > e) {
				return -1;
			} else {
				return chunkBuilder.id < chunkBuilder2.id ? 1 : -1;
			}
		}
	}
}
