package net.minecraft.world.storage;

import java.io.File;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.world.WorldProperties;
import net.minecraft.world.chunk.storage.ChunkStorage;
import net.minecraft.world.chunk.storage.RegionChunkStorage;
import net.minecraft.world.chunk.storage.RegionIo;
import net.minecraft.world.dimension.Dimension;
import net.minecraft.world.dimension.NetherDimension;

public class RegionWorldStorage extends AlphaWorldStorage {
	public RegionWorldStorage(File file, String string, boolean bl) {
		super(file, string, (boolean)bl);
	}

	@Override
	public ChunkStorage getChunkStorage(Dimension dimension) {
		File file2 = this.getDirectory();
		if (dimension instanceof NetherDimension) {
			File file3 = new File(file2, "DIM-1");
			file3.mkdirs();
			return new RegionChunkStorage(file3);
		} else {
			return new RegionChunkStorage(file2);
		}
	}

	@Override
	public void save(WorldProperties properties, List players) {
		properties.setVersion(19132);
		super.save(properties, players);
	}

	@Environment(EnvType.SERVER)
	@Override
	public void forceSave() {
		RegionIo.flush();
	}
}
