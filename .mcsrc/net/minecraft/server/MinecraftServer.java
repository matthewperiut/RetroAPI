package net.minecraft.server;

import java.awt.GraphicsEnvironment;
import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.InetAddress;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Random;
import java.util.logging.Level;
import java.util.logging.Logger;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.screen.LoadingDisplay;
import net.minecraft.network.packet.s2c.play.WorldTimeUpdateS2CPacket;
import net.minecraft.server.command.Command;
import net.minecraft.server.command.CommandOutput;
import net.minecraft.server.command.ServerCommandHandler;
import net.minecraft.server.dedicated.gui.DedicatedServerGui;
import net.minecraft.server.entity.EntityTracker;
import net.minecraft.server.network.ConnectionListener;
import net.minecraft.server.world.ReadOnlyServerWorld;
import net.minecraft.server.world.ServerWorldEventListener;
import net.minecraft.stat.Stats;
import net.minecraft.util.Tickable;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.ServerWorld;
import net.minecraft.world.storage.RegionWorldStorage;
import net.minecraft.world.storage.RegionWorldStorageSource;
import net.minecraft.world.storage.WorldStorageSource;
import net.ornithemc.osl.crashreports.impl.server.MinecraftServerExtensionImpl;
import net.ornithemc.osl.executors.api.MainThreadExecutor;

@Environment(EnvType.SERVER)
public class MinecraftServer implements Runnable, CommandOutput, MinecraftServerExtensionImpl, MainThreadExecutor {
	public static Logger LOGGER = Logger.getLogger("Minecraft");
	public static HashMap<String, Integer> GIVE_COMMANDS_COOLDOWNS = new HashMap<>();
	public ConnectionListener connections;
	public ServerProperties properties;
	public ServerWorld[] worlds;
	public PlayerManager playerManager;
	private ServerCommandHandler commandHandler;
	private boolean running = true;
	public boolean stopped = false;
	int ticks = 0;
	public String progressMessage;
	public int progress;
	private List<Tickable> tickables = new ArrayList<>();
	private List<Command> pendingCommands = Collections.synchronizedList(new ArrayList<>());
	public EntityTracker[] entityTrackers = new EntityTracker[2];
	public boolean onlineMode;
	public boolean spawnAnimals;
	public boolean pvpEnabled;
	public boolean flightEnabled;

	public MinecraftServer() {
		new Thread() {
			{
				thread0.setDaemon(true);
				thread0.start();
			}

			@Override
			public void run() {
				while (true) {
					try {
						Thread.sleep(2147483647L);
					} catch (InterruptedException interruptedException) {
					}
				}
			}
		};
	}

	private boolean init() throws IOException {
		this.commandHandler = new ServerCommandHandler(this);
		Thread thread1 = new Thread() {
			@Override
			public void run() {
				BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(System.in));
				String string = null;

				try {
					while (!MinecraftServer.this.stopped && MinecraftServer.this.running && (string = bufferedReader.readLine()) != null) {
						MinecraftServer.this.queueCommands(string, MinecraftServer.this);
					}
				} catch (IOException iOException) {
					iOException.printStackTrace();
				}
			}
		};
		thread1.setDaemon(true);
		thread1.start();
		ServerLog.init();
		LOGGER.info("Starting minecraft server version Beta 1.7.3");
		if (Runtime.getRuntime().maxMemory() / 1024L / 1024L < 512L) {
			LOGGER.warning("**** NOT ENOUGH RAM!");
			LOGGER.warning("To start the server with more ram, launch it as \"java -Xmx1024M -Xms1024M -jar minecraft_server.jar\"");
		}

		LOGGER.info("Loading properties");
		this.properties = new ServerProperties(new File("server.properties"));
		String string2 = this.properties.getProperty("server-ip", "");
		this.onlineMode = this.properties.getProperty("online-mode", true);
		this.spawnAnimals = this.properties.getProperty("spawn-animals", true);
		this.pvpEnabled = this.properties.getProperty("pvp", true);
		this.flightEnabled = this.properties.getProperty("allow-flight", false);
		Object object = null;
		if (string2.length() > 0) {
			object = InetAddress.getByName(string2);
		}

		int i = this.properties.getProperty("server-port", 25565);
		LOGGER.info("Starting Minecraft server on " + (string2.length() == 0 ? "*" : string2) + ":" + i);

		try {
			this.connections = new ConnectionListener(this, (InetAddress)object, i);
		} catch (IOException iOException) {
			LOGGER.warning("**** FAILED TO BIND TO PORT!");
			LOGGER.log(Level.WARNING, "The exception was: " + iOException.toString());
			LOGGER.warning("Perhaps a server is already running on that port?");
			return false;
		}

		if (!this.onlineMode) {
			LOGGER.warning("**** SERVER IS RUNNING IN OFFLINE/INSECURE MODE!");
			LOGGER.warning("The server will make no attempt to authenticate usernames. Beware.");
			LOGGER.warning(
				"While this makes the game possible to play without internet access, it also opens up the ability for hackers to connect with any username they choose."
			);
			LOGGER.warning("To change this, set \"online-mode\" to \"true\" in the server.settings file.");
		}

		this.playerManager = new PlayerManager(this);
		this.entityTrackers[0] = new EntityTracker(this, 0);
		this.entityTrackers[1] = new EntityTracker(this, -1);
		long l = System.nanoTime();
		String string8 = this.properties.getProperty("level-name", "world");
		String string9 = this.properties.getProperty("level-seed", "");
		long m = new Random().nextLong();
		if (string9.length() > 0) {
			try {
				m = Long.parseLong(string9);
			} catch (NumberFormatException numberFormatException) {
				m = string9.hashCode();
			}
		}

		LOGGER.info("Preparing level \"" + string8 + "\"");
		this.loadWorld(new RegionWorldStorageSource(new File(".")), string8, m);
		LOGGER.info("Done (" + (System.nanoTime() - l) + "ns)! For help, type \"help\" or \"?\"");
		return true;
	}

	private void loadWorld(WorldStorageSource storageSource, String worldDir, long seed) {
		if (storageSource.needsConversion(worldDir)) {
			LOGGER.info("Converting map!");
			storageSource.convert(worldDir, new LoadingDisplay() {
				private long f_70113284 = System.currentTimeMillis();

				@Override
				public void progressStartNoAbort(String title) {
				}

				@Override
				public void progressStagePercentage(int percentage) {
					if (System.currentTimeMillis() - loadingDisplay0.f_70113284 >= 1000L) {
						loadingDisplay0.f_70113284 = System.currentTimeMillis();
						MinecraftServer.LOGGER.info("Converting... " + percentage + "%");
					}
				}

				@Override
				public void progressStage(String stage) {
				}
			});
		}

		this.worlds = new ServerWorld[2];
		RegionWorldStorage regionWorldStorage = new RegionWorldStorage(new File("."), worldDir, true);

		for (int i = 0; i < this.worlds.length; i++) {
			if (i == 0) {
				this.worlds[i] = new ServerWorld(this, regionWorldStorage, worldDir, i == 0 ? 0 : -1, seed);
			} else {
				this.worlds[i] = new ReadOnlyServerWorld(this, regionWorldStorage, worldDir, i == 0 ? 0 : -1, seed, this.worlds[0]);
			}

			this.worlds[i].addEventListener(new ServerWorldEventListener(this, this.worlds[i]));
			this.worlds[i].difficulty = this.properties.getProperty("spawn-monsters", true) ? 1 : 0;
			this.worlds[i].allowSpawning(this.properties.getProperty("spawn-monsters", true), this.spawnAnimals);
			this.playerManager.saveAllPlayers(this.worlds);
		}

		int var18 = 196;
		long l6 = System.currentTimeMillis();

		for (int j = 0; j < this.worlds.length; j++) {
			LOGGER.info("Preparing start region for level " + j);
			if (j == 0 || this.properties.getProperty("allow-nether", true)) {
				ServerWorld serverWorld = this.worlds[j];
				Vec3i vec3i = serverWorld.getSpawnPos();

				for (int k = -var18; k <= var18 && this.running; k += 16) {
					for (int l11 = -var18; l11 <= var18 && this.running; l11 += 16) {
						long m12 = System.currentTimeMillis();
						if (m12 < l6) {
							l6 = m12;
						}

						if (m12 > l6 + 1000L) {
							int m13 = (var18 * 2 + 1) * (var18 * 2 + 1);
							int n = (k + var18) * (var18 * 2 + 1) + l11 + 1;
							this.logProgress("Preparing spawn area", n * 100 / m13);
							l6 = m12;
						}

						serverWorld.chunkCache.loadChunk(vec3i.x + k >> 4, vec3i.z + l11 >> 4);

						while (serverWorld.doLightingUpdates() && this.running) {
						}
					}
				}
			}
		}

		this.clearProgress();
	}

	private void logProgress(String progressType, int progress) {
		this.progressMessage = progressType;
		this.progress = progress;
		LOGGER.info(progressType + ": " + progress + "%");
	}

	private void clearProgress() {
		this.progressMessage = null;
		this.progress = 0;
	}

	private void saveWorlds() {
		LOGGER.info("Saving chunks");

		for (int i = 0; i < this.worlds.length; i++) {
			ServerWorld serverWorld = this.worlds[i];
			serverWorld.saveWithLoadingDisplay(true, null);
			serverWorld.forceSave();
		}
	}

	private void shutdown() {
		LOGGER.info("Stopping server");
		if (this.playerManager != null) {
			this.playerManager.savePlayers();
		}

		for (int i = 0; i < this.worlds.length; i++) {
			ServerWorld serverWorld = this.worlds[i];
			if (serverWorld != null) {
				this.saveWorlds();
			}
		}
	}

	public void stop() {
		this.running = false;
	}

	@Override
	public void run() {
		try {
			if (this.init()) {
				long l = System.currentTimeMillis();
				long m = 0L;

				while (this.running) {
					long n = System.currentTimeMillis();
					long o = n - l;
					if (o > 2000L) {
						LOGGER.warning("Can't keep up! Did the system time change, or is the server overloaded?");
						o = 2000L;
					}

					if (o < 0L) {
						LOGGER.warning("Time ran backwards! Did the system time change?");
						o = 0L;
					}

					m += o;
					l = n;
					if (this.worlds[0].canSkipNight()) {
						this.tick();
						m = 0L;
					} else {
						while (m > 50L) {
							m -= 50L;
							this.tick();
						}
					}

					Thread.sleep(1L);
				}
			} else {
				while (this.running) {
					this.runPendingCommands();

					try {
						Thread.sleep(10L);
					} catch (InterruptedException interruptedException2) {
						interruptedException2.printStackTrace();
					}
				}
			}
		} catch (Throwable throwable4) {
			throwable4.printStackTrace();
			LOGGER.log(Level.SEVERE, "Unexpected exception", throwable4);

			while (this.running) {
				this.runPendingCommands();

				try {
					Thread.sleep(10L);
				} catch (InterruptedException interruptedException5) {
					interruptedException5.printStackTrace();
				}
			}
		} finally {
			try {
				this.shutdown();
				this.stopped = true;
			} catch (Throwable throwable12) {
				throwable12.printStackTrace();
			} finally {
				System.exit(0);
			}
		}
	}

	private void tick() {
		ArrayList arrayList = new ArrayList();

		for (String string : GIVE_COMMANDS_COOLDOWNS.keySet()) {
			int j = GIVE_COMMANDS_COOLDOWNS.get(string);
			if (j > 0) {
				GIVE_COMMANDS_COOLDOWNS.put(string, j - 1);
			} else {
				arrayList.add(string);
			}
		}

		for (int i = 0; i < arrayList.size(); i++) {
			GIVE_COMMANDS_COOLDOWNS.remove(arrayList.get(i));
		}

		Box.resetCacheCount();
		Vec3d.resetCacheCount();
		this.ticks++;

		for (int var7 = 0; var7 < this.worlds.length; var7++) {
			if (var7 == 0 || this.properties.getProperty("allow-nether", true)) {
				ServerWorld serverWorld = this.worlds[var7];
				if (this.ticks % 20 == 0) {
					this.playerManager.sendToDimension(new WorldTimeUpdateS2CPacket(serverWorld.getTime()), serverWorld.dimension.id);
				}

				serverWorld.tick();

				while (serverWorld.doLightingUpdates()) {
				}

				serverWorld.tickEntities();
			}
		}

		this.connections.tick();
		this.playerManager.updateAllChunks();

		for (int var8 = 0; var8 < this.entityTrackers.length; var8++) {
			this.entityTrackers[var8].tick();
		}

		for (int var9 = 0; var9 < this.tickables.size(); var9++) {
			this.tickables.get(var9).tick();
		}

		try {
			this.runPendingCommands();
		} catch (Exception exception) {
			LOGGER.log(Level.WARNING, "Unexpected exception while parsing console command", exception);
		}
	}

	public void queueCommands(String string, CommandOutput commandOutput) {
		this.pendingCommands.add(new Command(string, commandOutput));
	}

	public void runPendingCommands() {
		while (this.pendingCommands.size() > 0) {
			Command command = this.pendingCommands.remove(0);
			this.commandHandler.executeCommand(command);
		}
	}

	public void addTickable(Tickable tickable) {
		this.tickables.add(tickable);
	}

	public static void main(String[] args) {
		Stats.initialize();

		try {
			final MinecraftServer minecraftServer = new MinecraftServer();
			if (!GraphicsEnvironment.isHeadless() && (args.length <= 0 || !args[0].equals("nogui"))) {
				DedicatedServerGui.create(minecraftServer);
			}

			(new Thread("Server thread") {
				@Override
				public void run() {
					minecraftServer.run();
				}
			}).start();
		} catch (Exception exception) {
			LOGGER.log(Level.SEVERE, "Failed to start the minecraft server", exception);
		}
	}

	public File getFile(String path) {
		return new File(path);
	}

	@Override
	public void sendMessage(String message) {
		LOGGER.info(message);
	}

	public void warn(String message) {
		LOGGER.warning(message);
	}

	@Override
	public String getName() {
		return "CONSOLE";
	}

	public ServerWorld getWorld(int dimensionId) {
		return dimensionId == -1 ? this.worlds[1] : this.worlds[0];
	}

	public EntityTracker getEntityTracker(int dimensionId) {
		return dimensionId == -1 ? this.entityTrackers[1] : this.entityTrackers[0];
	}
}
