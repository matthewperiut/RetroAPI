package net.minecraft.world.chunk.storage;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.IOException;
import java.lang.ref.Reference;
import java.lang.ref.SoftReference;
import java.util.HashMap;
import java.util.Map;

public class RegionIo {
	private static final Map<File, Reference<RegionFile>> REGION_FILES = new HashMap<>();

	private RegionIo() {
	}

	public static synchronized RegionFile getRegionFile(File worldDir, int chunkX, int chunkZ) {
		File file3 = new File(worldDir, "region");
		File file4 = new File(file3, "r." + (chunkX >> 5) + "." + (chunkZ >> 5) + ".mcr");
		Reference reference = REGION_FILES.get(file4);
		if (reference != null) {
			RegionFile regionFile6 = (RegionFile)reference.get();
			if (regionFile6 != null) {
				return regionFile6;
			}
		}

		if (!file3.exists()) {
			file3.mkdirs();
		}

		if (REGION_FILES.size() >= 256) {
			flush();
		}

		RegionFile regionFile7 = new RegionFile(file4);
		REGION_FILES.put(file4, new SoftReference<>(regionFile7));
		return regionFile7;
	}

	public static synchronized void flush() {
		for (Reference reference : REGION_FILES.values()) {
			try {
				RegionFile regionFile = (RegionFile)reference.get();
				if (regionFile != null) {
					regionFile.close();
				}
			} catch (IOException iOException) {
				iOException.printStackTrace();
			}
		}

		REGION_FILES.clear();
	}

	public static int getChunkSize(File worldDir, int chunkX, int chunkZ) {
		RegionFile regionFile = getRegionFile(worldDir, chunkX, chunkZ);
		return regionFile.resetBytesWritten();
	}

	public static DataInputStream getChunkInputStream(File worldDir, int chunkX, int chunkZ) {
		RegionFile regionFile = getRegionFile(worldDir, chunkX, chunkZ);
		return regionFile.getChunkInputStream(chunkX & 31, chunkZ & 31);
	}

	public static DataOutputStream getChunkOutputStream(File worldDir, int chunkX, int chunkZ) {
		RegionFile regionFile = getRegionFile(worldDir, chunkX, chunkZ);
		return regionFile.getChunkOutputStream(chunkX & 31, chunkZ & 31);
	}
}
