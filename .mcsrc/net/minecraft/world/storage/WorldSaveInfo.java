package net.minecraft.world.storage;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class WorldSaveInfo implements Comparable<WorldSaveInfo> {
	private final String saveName;
	private final String name;
	private final long lastPlayed;
	private final long size;
	private final boolean sameVersion;

	public WorldSaveInfo(String fileName, String name, long lastPlayed, long size, boolean sameVersion) {
		this.saveName = fileName;
		this.name = name;
		this.lastPlayed = lastPlayed;
		this.size = size;
		this.sameVersion = (boolean)sameVersion;
	}

	public String getSaveName() {
		return this.saveName;
	}

	public String getName() {
		return this.name;
	}

	public long getSize() {
		return this.size;
	}

	public boolean isSameVersion() {
		return this.sameVersion;
	}

	public long getLastPlayed() {
		return this.lastPlayed;
	}

	public int compareTo(WorldSaveInfo worldSaveInfo) {
		if (this.lastPlayed < worldSaveInfo.lastPlayed) {
			return 1;
		} else {
			return this.lastPlayed > worldSaveInfo.lastPlayed ? -1 : this.saveName.compareTo(worldSaveInfo.saveName);
		}
	}
}
