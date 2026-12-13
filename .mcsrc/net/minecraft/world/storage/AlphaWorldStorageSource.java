package net.minecraft.world.storage;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.screen.LoadingDisplay;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtIo;
import net.minecraft.world.WorldProperties;

public class AlphaWorldStorageSource implements WorldStorageSource {
	protected final File dir;

	public AlphaWorldStorageSource(File dir) {
		if (!dir.exists()) {
			dir.mkdirs();
		}

		this.dir = dir;
	}

	@Environment(EnvType.CLIENT)
	@Override
	public String getName() {
		return "Old Format";
	}

	@Environment(EnvType.CLIENT)
	@Override
	public List getAll() {
		ArrayList arrayList = new ArrayList();

		for (int i = 0; i < 5; i++) {
			String string = "World" + (i + 1);
			WorldProperties worldProperties = this.getProperties(string);
			if (worldProperties != null) {
				arrayList.add(new WorldSaveInfo(string, "", worldProperties.setLastPlayed(), worldProperties.getSizeOnDisk(), false));
			}
		}

		return arrayList;
	}

	@Environment(EnvType.CLIENT)
	@Override
	public void flush() {
	}

	@Override
	public WorldProperties getProperties(String saveName) {
		File file2 = new File(this.dir, saveName);
		if (!file2.exists()) {
			return null;
		}

		File file3 = new File(file2, "level.dat");
		if (file3.exists()) {
			try {
				NbtCompound nbtCompound4 = NbtIo.readCompressed(new FileInputStream(file3));
				NbtCompound nbtCompound8 = nbtCompound4.getCompound("Data");
				return new WorldProperties(nbtCompound8);
			} catch (Exception exception5) {
				exception5.printStackTrace();
			}
		}

		file3 = new File(file2, "level.dat_old");
		if (file3.exists()) {
			try {
				NbtCompound nbtCompound6 = NbtIo.readCompressed(new FileInputStream(file3));
				NbtCompound nbtCompound9 = nbtCompound6.getCompound("Data");
				return new WorldProperties(nbtCompound9);
			} catch (Exception exception7) {
				exception7.printStackTrace();
			}
		}

		return null;
	}

	@Environment(EnvType.CLIENT)
	@Override
	public void rename(String saveName, String newName) {
		File file3 = new File(this.dir, saveName);
		if (file3.exists()) {
			File file4 = new File(file3, "level.dat");
			if (file4.exists()) {
				try {
					NbtCompound nbtCompound5 = NbtIo.readCompressed(new FileInputStream(file4));
					NbtCompound nbtCompound7 = nbtCompound5.getCompound("Data");
					nbtCompound7.putString("LevelName", newName);
					NbtIo.writeCompressed(nbtCompound5, new FileOutputStream(file4));
				} catch (Exception exception) {
					exception.printStackTrace();
				}
			}
		}
	}

	@Environment(EnvType.CLIENT)
	@Override
	public void delete(String saveName) {
		File file = new File(this.dir, saveName);
		if (file.exists()) {
			deleteFilesAndDirs(file.listFiles());
			file.delete();
		}
	}

	protected static void deleteFilesAndDirs(File[] files) {
		for (int i = 0; i < files.length; i++) {
			if (files[i].isDirectory()) {
				deleteFilesAndDirs(files[i].listFiles());
			}

			files[i].delete();
		}
	}

	@Override
	public WorldStorage get(String saveName, boolean createPlayerDataDir) {
		return new AlphaWorldStorage(this.dir, saveName, (boolean)createPlayerDataDir);
	}

	@Override
	public boolean needsConversion(String saveName) {
		return false;
	}

	@Override
	public boolean convert(String saveName, LoadingDisplay display) {
		return false;
	}
}
