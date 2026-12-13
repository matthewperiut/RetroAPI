package net.minecraft.world.chunk.storage;

import java.io.File;
import java.util.regex.Matcher;
import net.minecraft.world.storage.DataFilenameFilter;

class DataFile implements Comparable<DataFile> {
	private final File file;
	private final int chunkX;
	private final int chunkZ;

	public DataFile(File file) {
		this.file = file;
		Matcher matcher = DataFilenameFilter.PATTERN.matcher(file.getName());
		if (matcher.matches()) {
			this.chunkX = Integer.parseInt(matcher.group(1), 36);
			this.chunkZ = Integer.parseInt(matcher.group(2), 36);
		} else {
			this.chunkX = 0;
			this.chunkZ = 0;
		}
	}

	public int compareTo(DataFile dataFile) {
		int i = this.chunkX >> 5;
		int j = dataFile.chunkX >> 5;
		if (i == j) {
			int k = this.chunkZ >> 5;
			int l = dataFile.chunkZ >> 5;
			return k - l;
		} else {
			return i - j;
		}
	}

	public File getFile() {
		return this.file;
	}

	public int getChunkX() {
		return this.chunkX;
	}

	public int getChunkZ() {
		return this.chunkZ;
	}
}
