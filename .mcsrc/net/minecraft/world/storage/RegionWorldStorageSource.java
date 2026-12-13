package net.minecraft.world.storage;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.zip.GZIPInputStream;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.screen.LoadingDisplay;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.WorldProperties;
import net.minecraft.world.chunk.storage.DataFile;
import net.minecraft.world.chunk.storage.RegionFile;
import net.minecraft.world.chunk.storage.RegionIo;

public class RegionWorldStorageSource extends AlphaWorldStorageSource {
	public RegionWorldStorageSource(File file) {
		super(file);
	}

	@Environment(EnvType.CLIENT)
	@Override
	public String getName() {
		return "Scaevolus' McRegion";
	}

	@Environment(EnvType.CLIENT)
	@Override
	public List getAll() {
		ArrayList arrayList = new ArrayList();
		File[] files2 = this.dir.listFiles();

		for (File file : files2) {
			if (file.isDirectory()) {
				String string7 = file.getName();
				WorldProperties worldProperties = this.getProperties(string7);
				if (worldProperties != null) {
					int k = worldProperties.getVersion() != 19132 ? 1 : 0;
					String string10 = worldProperties.getName();
					if (string10 == null || MathHelper.isNullOrEmpty(string10)) {
						string10 = string7;
					}

					arrayList.add(new WorldSaveInfo(string7, string10, worldProperties.setLastPlayed(), worldProperties.getSizeOnDisk(), (boolean)k));
				}
			}
		}

		return arrayList;
	}

	@Environment(EnvType.CLIENT)
	@Override
	public void flush() {
		RegionIo.flush();
	}

	@Override
	public WorldStorage get(String saveName, boolean createPlayerDataDir) {
		return new RegionWorldStorage(this.dir, saveName, (boolean)createPlayerDataDir);
	}

	@Override
	public boolean needsConversion(String saveName) {
		WorldProperties worldProperties = this.getProperties(saveName);
		return worldProperties != null && worldProperties.getVersion() == 0;
	}

	@Override
	public boolean convert(String saveName, LoadingDisplay display) {
		display.progressStagePercentage(0);
		ArrayList arrayList3 = new ArrayList();
		ArrayList arrayList4 = new ArrayList();
		ArrayList arrayList5 = new ArrayList();
		ArrayList arrayList6 = new ArrayList();
		File file7 = new File(this.dir, saveName);
		File file8 = new File(file7, "DIM-1");
		System.out.println("Scanning folders...");
		this.collectData(file7, arrayList3, arrayList4);
		if (file8.exists()) {
			this.collectData(file8, arrayList5, arrayList6);
		}

		int i = arrayList3.size() + arrayList5.size() + arrayList4.size() + arrayList6.size();
		System.out.println("Total conversion count is " + i);
		this.writeDimensionData(file7, arrayList3, 0, i, display);
		this.writeDimensionData(file8, arrayList5, arrayList3.size(), i, display);
		WorldProperties worldProperties = this.getProperties(saveName);
		worldProperties.setVersion(19132);
		WorldStorage worldStorage = this.get(saveName, false);
		worldStorage.save(worldProperties);
		this.deleteData(arrayList4, arrayList3.size() + arrayList5.size(), i, display);
		if (file8.exists()) {
			this.deleteData(arrayList6, arrayList3.size() + arrayList5.size() + arrayList4.size(), i, display);
		}

		return true;
	}

	private void collectData(File dir, ArrayList<DataFile> dimensions, ArrayList<File> data) {
		DimensionFileFilter dimensionFileFilter = new DimensionFileFilter(null);
		DataFilenameFilter dataFilenameFilter = new DataFilenameFilter(null);
		File[] files6 = dir.listFiles(dimensionFileFilter);

		for (File file10 : files6) {
			data.add(file10);
			File[] files11 = file10.listFiles(dimensionFileFilter);

			for (File file15 : files11) {
				File[] files16 = file15.listFiles(dataFilenameFilter);

				for (File file20 : files16) {
					dimensions.add(new DataFile(file20));
				}
			}
		}
	}

	private void writeDimensionData(File dir, ArrayList<DataFile> datafiles, int index, int total, LoadingDisplay display) {
		Collections.sort(datafiles);
		byte[] bs = new byte[4096];

		for (DataFile dataFile : datafiles) {
			int i = dataFile.getChunkX();
			int j = dataFile.getChunkZ();
			RegionFile regionFile = RegionIo.getRegionFile(dir, i, j);
			if (!regionFile.hasChunkData(i & 31, j & 31)) {
				try {
					DataInputStream dataInputStream = new DataInputStream(new GZIPInputStream(new FileInputStream(dataFile.getFile())));
					DataOutputStream dataOutputStream = regionFile.getChunkOutputStream(i & 31, j & 31);
					int l = 0;

					while ((l = dataInputStream.read(bs)) != -1) {
						dataOutputStream.write(bs, 0, l);
					}

					dataOutputStream.close();
					dataInputStream.close();
				} catch (IOException iOException) {
					iOException.printStackTrace();
				}
			}

			index++;
			int k = (int)Math.round(100.0 * index / total);
			display.progressStagePercentage(k);
		}

		RegionIo.flush();
	}

	private void deleteData(ArrayList<File> files, int index, int total, LoadingDisplay display) {
		for (File file : files) {
			File[] files7 = file.listFiles();
			deleteFilesAndDirs(files7);
			file.delete();
			index++;
			int i = (int)Math.round(100.0 * index / total);
			display.progressStagePercentage(i);
		}
	}
}
