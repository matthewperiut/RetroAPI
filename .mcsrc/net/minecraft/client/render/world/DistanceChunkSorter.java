package net.minecraft.client.render.world;

import java.util.Comparator;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.chunk.ChunkBuilder;
import net.minecraft.entity.Entity;

@Environment(EnvType.CLIENT)
public class DistanceChunkSorter implements Comparator<ChunkBuilder> {
	private double cameraX;
	private double cameraY;
	private double cameraZ;

	public DistanceChunkSorter(Entity camera) {
		this.cameraX = -camera.x;
		this.cameraY = -camera.y;
		this.cameraZ = -camera.z;
	}

	public int compare(ChunkBuilder chunkBuilder, ChunkBuilder chunkBuilder2) {
		double d = chunkBuilder.centerX + this.cameraX;
		double e = chunkBuilder.centerY + this.cameraY;
		double f = chunkBuilder.centerZ + this.cameraZ;
		double g = chunkBuilder2.centerX + this.cameraX;
		double h = chunkBuilder2.centerY + this.cameraY;
		double i = chunkBuilder2.centerZ + this.cameraZ;
		return (int)((d * d + e * e + f * f - (g * g + h * h + i * i)) * 1024.0);
	}
}
