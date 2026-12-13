package net.minecraft.world.storage;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.logging.Logger;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.api.EnvironmentInterface;
import net.fabricmc.api.EnvironmentInterfaces;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtIo;
import net.minecraft.server.world.PlayerSaveHandler;
import net.minecraft.world.WorldProperties;
import net.minecraft.world.chunk.storage.AlphaChunkStorage;
import net.minecraft.world.chunk.storage.ChunkStorage;
import net.minecraft.world.dimension.Dimension;
import net.minecraft.world.dimension.NetherDimension;
import net.minecraft.world.storage.exception.SessionLockException;

@EnvironmentInterfaces(@EnvironmentInterface(value = EnvType.SERVER, itf = PlayerSaveHandler.class))
public class AlphaWorldStorage implements PlayerSaveHandler, WorldStorage {
	private static final Logger LOGGER = Logger.getLogger("Minecraft");
	private final File dir;
	private final File playerDataDir;
	private final File dataDir;
	private final long startTime = System.currentTimeMillis();

	public AlphaWorldStorage(File savesDir, String name, boolean createPlayerDataDir) {
		this.dir = new File(savesDir, name);
		this.dir.mkdirs();
		this.playerDataDir = new File(this.dir, "players");
		this.dataDir = new File(this.dir, "data");
		this.dataDir.mkdirs();
		if (createPlayerDataDir) {
			this.playerDataDir.mkdirs();
		}

		this.writeSessionLock();
	}

	private void writeSessionLock() {
		try {
			File file1 = new File(this.dir, "session.lock");
			DataOutputStream dataOutputStream4 = new DataOutputStream(new FileOutputStream(file1));

			try {
				dataOutputStream4.writeLong(this.startTime);
			} finally {
				dataOutputStream4.close();
			}
		} catch (IOException iOException) {
			iOException.printStackTrace();
			throw new RuntimeException("Failed to check session lock, aborting");
		}
	}

	protected File getDirectory() {
		return this.dir;
	}

	@Override
	public void checkSessionLock() {
		try {
			File file1 = new File(this.dir, "session.lock");
			DataInputStream dataInputStream4 = new DataInputStream(new FileInputStream(file1));

			try {
				if (dataInputStream4.readLong() != this.startTime) {
					throw new SessionLockException("The save is being accessed from another location, aborting");
				}
			} finally {
				dataInputStream4.close();
			}
		} catch (IOException iOException) {
			throw new SessionLockException("Failed to check session lock, aborting");
		}
	}

	@Override
	public ChunkStorage getChunkStorage(Dimension dimension) {
		if (dimension instanceof NetherDimension) {
			File file = new File(this.dir, "DIM-1");
			file.mkdirs();
			return new AlphaChunkStorage(file, true);
		} else {
			return new AlphaChunkStorage(this.dir, true);
		}
	}

	@Override
	public WorldProperties loadProperties() {
		File file = new File(this.dir, "level.dat");
		if (file.exists()) {
			try {
				NbtCompound nbtCompound2 = NbtIo.readCompressed(new FileInputStream(file));
				NbtCompound nbtCompound6 = nbtCompound2.getCompound("Data");
				return new WorldProperties(nbtCompound6);
			} catch (Exception exception3) {
				exception3.printStackTrace();
			}
		}

		file = new File(this.dir, "level.dat_old");
		if (file.exists()) {
			try {
				NbtCompound nbtCompound4 = NbtIo.readCompressed(new FileInputStream(file));
				NbtCompound nbtCompound7 = nbtCompound4.getCompound("Data");
				return new WorldProperties(nbtCompound7);
			} catch (Exception exception5) {
				exception5.printStackTrace();
			}
		}

		return null;
	}

	@Override
	public void save(WorldProperties properties, List players) {
		NbtCompound nbtCompound3 = properties.asNbt(players);
		NbtCompound nbtCompound4 = new NbtCompound();
		nbtCompound4.put("Data", (NbtElement)nbtCompound3);

		try {
			File file5 = new File(this.dir, "level.dat_new");
			File file8 = new File(this.dir, "level.dat_old");
			File file9 = new File(this.dir, "level.dat");
			NbtIo.writeCompressed(nbtCompound4, new FileOutputStream(file5));
			if (file8.exists()) {
				file8.delete();
			}

			file9.renameTo(file8);
			if (file9.exists()) {
				file9.delete();
			}

			file5.renameTo(file9);
			if (file5.exists()) {
				file5.delete();
			}
		} catch (Exception exception) {
			exception.printStackTrace();
		}
	}

	@Override
	public void save(WorldProperties properties) {
		NbtCompound nbtCompound2 = properties.asNbt();
		NbtCompound nbtCompound3 = new NbtCompound();
		nbtCompound3.put("Data", (NbtElement)nbtCompound2);

		try {
			File file4 = new File(this.dir, "level.dat_new");
			File file7 = new File(this.dir, "level.dat_old");
			File file8 = new File(this.dir, "level.dat");
			NbtIo.writeCompressed(nbtCompound3, new FileOutputStream(file4));
			if (file7.exists()) {
				file7.delete();
			}

			file8.renameTo(file7);
			if (file8.exists()) {
				file8.delete();
			}

			file4.renameTo(file8);
			if (file4.exists()) {
				file4.delete();
			}
		} catch (Exception exception) {
			exception.printStackTrace();
		}
	}

	@Environment(EnvType.SERVER)
	@Override
	public void savePlayerData(PlayerEntity player) {
		try {
			NbtCompound nbtCompound = new NbtCompound();
			player.write(nbtCompound);
			File file5 = new File(this.playerDataDir, "_tmp_.dat");
			File file6 = new File(this.playerDataDir, player.name + ".dat");
			NbtIo.writeCompressed(nbtCompound, new FileOutputStream(file5));
			if (file6.exists()) {
				file6.delete();
			}

			file5.renameTo(file6);
		} catch (Exception exception) {
			LOGGER.warning("Failed to save player data for " + player.name);
		}
	}

	@Environment(EnvType.SERVER)
	@Override
	public void loadPlayerData(PlayerEntity player) {
		NbtCompound nbtCompound = this.loadPlayerData(player.name);
		if (nbtCompound != null) {
			player.read(nbtCompound);
		}
	}

	@Environment(EnvType.SERVER)
	public NbtCompound loadPlayerData(String playerName) {
		try {
			File file = new File(this.playerDataDir, playerName + ".dat");
			if (file.exists()) {
				return NbtIo.readCompressed(new FileInputStream(file));
			}
		} catch (Exception exception) {
			LOGGER.warning("Failed to load player data for " + playerName);
		}

		return null;
	}

	@Environment(EnvType.SERVER)
	@Override
	public PlayerSaveHandler getPlayerSaveHandler() {
		return this;
	}

	@Environment(EnvType.SERVER)
	@Override
	public void forceSave() {
	}

	@Override
	public File getWorldPropertiesFile(String name) {
		return new File(this.dataDir, name + ".dat");
	}
}
