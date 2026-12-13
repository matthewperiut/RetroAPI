package net.minecraft.client;

import java.awt.BorderLayout;
import java.awt.Canvas;
import java.awt.Color;
import java.awt.Component;
import java.awt.Frame;
import java.awt.Graphics;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.net.HttpURLConnection;
import java.net.URL;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.achievement.Achievements;
import net.minecraft.block.Block;
import net.minecraft.client.color.world.FoliageColors;
import net.minecraft.client.color.world.GrassColors;
import net.minecraft.client.color.world.WaterColors;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.gui.hud.toast.AchievementToast;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.screen.ConnectScreen;
import net.minecraft.client.gui.screen.DeathScreen;
import net.minecraft.client.gui.screen.FatalErrorScreen;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.OutOfMemoryScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.SleepingChatScreen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.screen.world.WorldSaveConflictScreen;
import net.minecraft.client.input.KeyboardInput;
import net.minecraft.client.network.ClientNetworkHandler;
import net.minecraft.client.network.MultiplayerClientPlayerEntity;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.Option;
import net.minecraft.client.particle.ParticleManager;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.OpenGlCapabilities;
import net.minecraft.client.render.ProgressRenderError;
import net.minecraft.client.render.ProgressRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.block.BlockRenderManager;
import net.minecraft.client.render.chunk.ChunkBuilder;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.render.texture.ClockSprite;
import net.minecraft.client.render.texture.CompassSprite;
import net.minecraft.client.render.texture.FireSprite;
import net.minecraft.client.render.texture.LavaSideSprite;
import net.minecraft.client.render.texture.LavaSprite;
import net.minecraft.client.render.texture.NetherPortalSprite;
import net.minecraft.client.render.texture.WaterSideSprite;
import net.minecraft.client.render.texture.WaterSprite;
import net.minecraft.client.resource.ResourceDownloadThread;
import net.minecraft.client.resource.pack.TexturePacks;
import net.minecraft.client.sound.SoundManager;
import net.minecraft.client.texture.TextureManager;
import net.minecraft.client.util.GlAllocationUtils;
import net.minecraft.client.util.ScreenScaler;
import net.minecraft.client.util.Session;
import net.minecraft.client.util.Timer;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.stat.PlayerStats;
import net.minecraft.stat.Stats;
import net.minecraft.stat.achievement.AchievementStatFormatter;
import net.minecraft.util.OperatingSystem;
import net.minecraft.util.crash.CrashReport;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.hit.HitResultType;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.World;
import net.minecraft.world.chunk.ChunkSource;
import net.minecraft.world.chunk.LegacyChunkCache;
import net.minecraft.world.dimension.Dimension;
import net.minecraft.world.dimension.PortalForcer;
import net.minecraft.world.storage.RegionWorldStorageSource;
import net.minecraft.world.storage.WorldStorage;
import net.minecraft.world.storage.WorldStorageSource;
import net.minecraft.world.storage.exception.SessionLockException;
import net.ornithemc.osl.crashreports.impl.client.MinecraftExtensionImpl;
import net.ornithemc.osl.executors.api.MainThreadExecutor;
import org.lwjgl.LWJGLException;
import org.lwjgl.input.Controllers;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.DisplayMode;
import org.lwjgl.opengl.GL11;
import org.lwjgl.util.glu.GLU;

@Environment(EnvType.CLIENT)
public abstract class Minecraft
	implements Runnable,
	MinecraftExtensionImpl,
	MainThreadExecutor,
	net.ornithemc.osl.resource.loader.impl.client.MinecraftExtensionImpl {
	public static byte[] MEMORY_RESERVED_FOR_CRASH = new byte[10485760];
	private static Minecraft INSTANCE;
	public InteractionManager interactionManager;
	private boolean fullscreen = false;
	private boolean crashed = false;
	public int displayWidth;
	public int displayHeight;
	private OpenGlCapabilities openGlCapabilities;
	private Timer timer = new Timer(20.0F);
	public World world;
	public WorldRenderer worldRenderer;
	public ClientPlayerEntity player;
	public LivingEntity camera;
	public ParticleManager particleManager;
	public Session session = null;
	public String hostAddress;
	public Canvas canvas;
	public boolean isApplet = true;
	public volatile boolean paused = false;
	public TextureManager textureManager;
	public TextRenderer textRenderer;
	public Screen currentScreen = null;
	public ProgressRenderer progressRenderer = new ProgressRenderer(this);
	public GameRenderer gameRenderer;
	private ResourceDownloadThread resourceDownloadThread;
	private int ticksPlayed = 0;
	private int attackCooldown = 0;
	private int initWidth;
	private int initHeight;
	public AchievementToast toast = new AchievementToast(this);
	public InGameHud inGameHud;
	public boolean skipGameRender = false;
	public BipedEntityModel bipedModel = new BipedEntityModel(0.0F);
	public HitResult crosshairTarget = null;
	public GameOptions options;
	protected MinecraftApplet applet;
	public SoundManager soundManager = new SoundManager();
	public Mouse mouse;
	public TexturePacks texturePacks;
	private File runDirectory;
	private WorldStorageSource worldStorageSource;
	public static long[] frameTimes = new long[512];
	public static long[] tickTimes = new long[512];
	public static int frameTimeIndex = 0;
	public static long failedSessionCheckTime = 0L;
	public PlayerStats stats;
	private String startupServerAddress;
	private int startupServerPort;
	private WaterSprite waterSprite = new WaterSprite();
	private LavaSprite lavaSprite = new LavaSprite();
	private static File runDirectoryCache = null;
	public volatile boolean running = true;
	public String debugText = "";
	boolean screenshotKeyDown = false;
	long timeAfterLastTick = -1L;
	public boolean focused = false;
	private int lastClickTicks = 0;
	public boolean raining = false;
	long lastTickTime = System.currentTimeMillis();
	private int joinPlayerCounter = 0;

	public Minecraft(Component component, Canvas canvas, MinecraftApplet applet, int width, int height, boolean fullscreen) {
		Stats.initialize();
		this.initHeight = height;
		this.fullscreen = (boolean)fullscreen;
		this.applet = applet;
		new Thread("Timer hack thread") {
			{
				thread0.setDaemon(true);
				thread0.start();
			}

			@Override
			public void run() {
				while (Minecraft.this.running) {
					try {
						Thread.sleep(2147483647L);
					} catch (InterruptedException interruptedException) {
					}
				}
			}
		};
		this.canvas = canvas;
		this.displayWidth = width;
		this.displayHeight = height;
		this.fullscreen = (boolean)fullscreen;
		if (applet == null || "true".equals(applet.getParameter("stand-alone"))) {
			this.isApplet = false;
		}

		INSTANCE = this;
	}

	public void gameCrashed(CrashReport crashReport) {
		this.crashed = true;
		this.handleCrash(crashReport);
	}

	public abstract void handleCrash(CrashReport crashReport);

	public void setStartupServer(String address, int port) {
		this.startupServerAddress = address;
		this.startupServerPort = port;
	}

	public void init() throws LWJGLException {
		if (this.canvas != null) {
			Graphics graphics = this.canvas.getGraphics();
			if (graphics != null) {
				graphics.setColor(Color.BLACK);
				graphics.fillRect(0, 0, this.displayWidth, this.displayHeight);
				graphics.dispose();
			}

			Display.setParent(this.canvas);
		} else if (this.fullscreen) {
			Display.setFullscreen(true);
			this.displayWidth = Display.getDisplayMode().getWidth();
			this.displayHeight = Display.getDisplayMode().getHeight();
			if (this.displayWidth <= 0) {
				this.displayWidth = 1;
			}

			if (this.displayHeight <= 0) {
				this.displayHeight = 1;
			}
		} else {
			Display.setDisplayMode(new DisplayMode(this.displayWidth, this.displayHeight));
		}

		Display.setTitle("Minecraft Minecraft Beta 1.7.3");

		try {
			Display.create();
		} catch (LWJGLException lWJGLException) {
			lWJGLException.printStackTrace();

			try {
				Thread.sleep(1000L);
			} catch (InterruptedException var5) {
			}

			Display.create();
		}

		this.runDirectory = getRunDirectory();
		this.worldStorageSource = new RegionWorldStorageSource(new File(this.runDirectory, "saves"));
		this.options = new GameOptions(this, this.runDirectory);
		this.texturePacks = new TexturePacks(this, this.runDirectory);
		this.textureManager = new TextureManager(this.texturePacks, this.options);
		this.textRenderer = new TextRenderer(this.options, "/font/default.png", this.textureManager);
		WaterColors.setColorMap(this.textureManager.getColors("/misc/watercolor.png"));
		GrassColors.setColorMap(this.textureManager.getColors("/misc/grasscolor.png"));
		FoliageColors.setColorMap(this.textureManager.getColors("/misc/foliagecolor.png"));
		this.gameRenderer = new GameRenderer(this);
		EntityRenderDispatcher.INSTANCE.heldItemRenderer = new HeldItemRenderer(this);
		this.stats = new PlayerStats(this.session, this.runDirectory);
		Achievements.OPEN_INVENTORY.setTranslationHelper(new AchievementStatFormatter() {
			@Override
			public String format(String text) {
				return String.format(text, Keyboard.getKeyName(Minecraft.this.options.inventoryKey.code));
			}
		});
		this.renderLoadingScreen();
		Keyboard.create();
		org.lwjgl.input.Mouse.create();
		this.mouse = new Mouse(this.canvas);

		try {
			Controllers.create();
		} catch (Exception exception) {
			exception.printStackTrace();
		}

		this.logGlError("Pre startup");
		GL11.glEnable(3553);
		GL11.glShadeModel(7425);
		GL11.glClearDepth(1.0);
		GL11.glEnable(2929);
		GL11.glDepthFunc(515);
		GL11.glEnable(3008);
		GL11.glAlphaFunc(516, 0.1F);
		GL11.glCullFace(1029);
		GL11.glMatrixMode(5889);
		GL11.glLoadIdentity();
		GL11.glMatrixMode(5888);
		this.logGlError("Startup");
		this.openGlCapabilities = new OpenGlCapabilities();
		this.soundManager.loadSounds(this.options);
		this.textureManager.addDynamicTexture(this.lavaSprite);
		this.textureManager.addDynamicTexture(this.waterSprite);
		this.textureManager.addDynamicTexture(new NetherPortalSprite());
		this.textureManager.addDynamicTexture(new CompassSprite(this));
		this.textureManager.addDynamicTexture(new ClockSprite(this));
		this.textureManager.addDynamicTexture(new WaterSideSprite());
		this.textureManager.addDynamicTexture(new LavaSideSprite());
		this.textureManager.addDynamicTexture(new FireSprite(0));
		this.textureManager.addDynamicTexture(new FireSprite(1));
		this.worldRenderer = new WorldRenderer(this, this.textureManager);
		GL11.glViewport(0, 0, this.displayWidth, this.displayHeight);
		this.particleManager = new ParticleManager(this.world, this.textureManager);

		try {
			this.resourceDownloadThread = new ResourceDownloadThread(this.runDirectory, this);
			this.resourceDownloadThread.start();
		} catch (Exception var3) {
		}

		this.logGlError("Post startup");
		this.inGameHud = new InGameHud(this);
		if (this.startupServerAddress != null) {
			this.setScreen(new ConnectScreen(this, this.startupServerAddress, this.startupServerPort));
		} else {
			this.setScreen(new TitleScreen());
		}
	}

	private void renderLoadingScreen() throws LWJGLException {
		ScreenScaler screenScaler = new ScreenScaler(this.options, this.displayWidth, this.displayHeight);
		GL11.glClear(16640);
		GL11.glMatrixMode(5889);
		GL11.glLoadIdentity();
		GL11.glOrtho(0.0, screenScaler.rawScaledWidth, screenScaler.rawScaledHeight, 0.0, 1000.0, 3000.0);
		GL11.glMatrixMode(5888);
		GL11.glLoadIdentity();
		GL11.glTranslatef(0.0F, 0.0F, -2000.0F);
		GL11.glViewport(0, 0, this.displayWidth, this.displayHeight);
		GL11.glClearColor(0.0F, 0.0F, 0.0F, 0.0F);
		Tessellator tessellator = Tessellator.INSTANCE;
		GL11.glDisable(2896);
		GL11.glEnable(3553);
		GL11.glDisable(2912);
		GL11.glBindTexture(3553, this.textureManager.getTextureId("/title/mojang.png"));
		tessellator.startQuads();
		tessellator.color(16777215);
		tessellator.vertex(0.0, this.displayHeight, 0.0, 0.0, 0.0);
		tessellator.vertex(this.displayWidth, this.displayHeight, 0.0, 0.0, 0.0);
		tessellator.vertex(this.displayWidth, 0.0, 0.0, 0.0, 0.0);
		tessellator.vertex(0.0, 0.0, 0.0, 0.0, 0.0);
		tessellator.draw();
		int i = 256;
		int j = 256;
		GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
		tessellator.color(16777215);
		this.draw((screenScaler.getScaledWidth() - i) / 2, (screenScaler.getScaledHeight() - j) / 2, 0, 0, i, j);
		GL11.glDisable(2896);
		GL11.glDisable(2912);
		GL11.glEnable(3008);
		GL11.glAlphaFunc(516, 0.1F);
		Display.swapBuffers();
	}

	public void draw(int x, int y, int u, int v, int width, int height) {
		float f = 0.00390625F;
		float g = 0.00390625F;
		Tessellator tessellator = Tessellator.INSTANCE;
		tessellator.startQuads();
		tessellator.vertex(x + 0, y + height, 0.0, (u + 0) * f, (v + height) * g);
		tessellator.vertex(x + width, y + height, 0.0, (u + width) * f, (v + height) * g);
		tessellator.vertex(x + width, y + 0, 0.0, (u + width) * f, (v + 0) * g);
		tessellator.vertex(x + 0, y + 0, 0.0, (u + 0) * f, (v + 0) * g);
		tessellator.draw();
	}

	public static File getRunDirectory() {
		if (runDirectoryCache == null) {
			runDirectoryCache = getApplicationDirectory("minecraft");
		}

		return runDirectoryCache;
	}

	// $VF: Unable to simplify switch on enum
	// Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
	public static File getApplicationDirectory(String name) {
		String string1 = System.getProperty("user.home", ".");
		File file2;
		switch (getOperatingSystem()) {
			case LINUX:
			case SOLARIS:
				file2 = new File(string1, '.' + name + '/');
				break;
			case WINDOWS:
				String string7 = System.getenv("APPDATA");
				if (string7 != null) {
					file2 = new File(string7, "." + name + '/');
				} else {
					file2 = new File(string1, '.' + name + '/');
				}
				break;
			case MACOS:
				file2 = new File(string1, "Library/Application Support/" + name);
				break;
			default:
				file2 = new File(string1, name + '/');
		}

		if (!file2.exists() && !file2.mkdirs()) {
			throw new RuntimeException("The working directory could not be created: " + file2);
		} else {
			return file2;
		}
	}

	private static OperatingSystem getOperatingSystem() {
		String string = System.getProperty("os.name").toLowerCase();
		if (string.contains("win")) {
			return OperatingSystem.WINDOWS;
		} else if (string.contains("mac")) {
			return OperatingSystem.MACOS;
		} else if (string.contains("solaris")) {
			return OperatingSystem.SOLARIS;
		} else if (string.contains("sunos")) {
			return OperatingSystem.SOLARIS;
		} else if (string.contains("linux")) {
			return OperatingSystem.LINUX;
		} else {
			return string.contains("unix") ? OperatingSystem.LINUX : OperatingSystem.UNKNOWN;
		}
	}

	public WorldStorageSource getWorldStorageSource() {
		return this.worldStorageSource;
	}

	public void setScreen(Screen screen) {
		if (!(this.currentScreen instanceof FatalErrorScreen)) {
			if (this.currentScreen != null) {
				this.currentScreen.removed();
			}

			if (screen instanceof TitleScreen) {
				this.stats.m_08957619();
			}

			this.stats.save();
			if (screen == null && this.world == null) {
				screen = new TitleScreen();
			} else if (screen == null && this.player.health <= 0) {
				screen = new DeathScreen();
			}

			if (screen instanceof TitleScreen) {
				this.inGameHud.clearChat();
			}

			this.currentScreen = screen;
			if (screen != null) {
				this.unlockMouse();
				ScreenScaler screenScaler = new ScreenScaler(this.options, this.displayWidth, this.displayHeight);
				int i = screenScaler.getScaledWidth();
				int j = screenScaler.getScaledHeight();
				screen.init(this, i, j);
				this.skipGameRender = false;
			} else {
				this.lockMouse();
			}
		}
	}

	private void logGlError(String phase) {
		int i = GL11.glGetError();
		if (i != 0) {
			String string = GLU.gluErrorString(i);
			System.out.println("########## GL ERROR ##########");
			System.out.println("@ " + phase);
			System.out.println(i + ": " + string);
		}
	}

	public void stop() {
		try {
			this.stats.m_08957619();
			this.stats.save();
			if (this.applet != null) {
				this.applet.clearMemory();
			}

			try {
				if (this.resourceDownloadThread != null) {
					this.resourceDownloadThread.cancel();
				}
			} catch (Exception var9) {
			}

			System.out.println("Stopping!");

			try {
				this.setWorld(null);
			} catch (Throwable var8) {
			}

			try {
				GlAllocationUtils.clear();
			} catch (Throwable var7) {
			}

			this.soundManager.stop();
			org.lwjgl.input.Mouse.destroy();
			Keyboard.destroy();
		} finally {
			Display.destroy();
			if (!this.crashed) {
				System.exit(0);
			}
		}

		System.gc();
	}

	@Override
	public void run() {
		this.running = true;

		try {
			this.init();
		} catch (Exception exception) {
			exception.printStackTrace();
			this.gameCrashed(new CrashReport("Failed to start game", exception));
			return;
		}

		try {
			long l = System.currentTimeMillis();
			int i = 0;

			while (this.running) {
				try {
					if (this.applet != null && !this.applet.isActive()) {
						break;
					}

					Box.resetCacheCount();
					Vec3d.resetCacheCount();
					if (this.canvas == null && Display.isCloseRequested()) {
						this.scheduleStop();
					}

					if (this.paused && this.world != null) {
						float f = this.timer.partialTick;
						this.timer.advance();
						this.timer.partialTick = f;
					} else {
						this.timer.advance();
					}

					long m = System.nanoTime();

					for (int j = 0; j < this.timer.ticksThisFrame; j++) {
						this.ticksPlayed++;

						try {
							this.tick();
						} catch (SessionLockException sessionLockException12) {
							this.world = null;
							this.setWorld(null);
							this.setScreen(new WorldSaveConflictScreen());
						}
					}

					long n = System.nanoTime() - m;
					this.logGlError("Pre render");
					BlockRenderManager.fancyGraphics = this.options.fancyGraphics;
					this.soundManager.updateListenerPosition(this.player, this.timer.partialTick);
					GL11.glEnable(3553);
					if (this.world != null) {
						this.world.doLightingUpdates();
					}

					if (!Keyboard.isKeyDown(65)) {
						Display.update();
					}

					if (this.player != null && this.player.isInsideWall()) {
						this.options.thirdPerson = false;
					}

					if (!this.skipGameRender) {
						if (this.interactionManager != null) {
							this.interactionManager.update(this.timer.partialTick);
						}

						this.gameRenderer.onFrameUpdate(this.timer.partialTick);
					}

					if (!Display.isActive()) {
						if (this.fullscreen) {
							this.toggleFullscreen();
						}

						Thread.sleep(10L);
					}

					if (this.options.debugHud) {
						this.renderProfilerChart(n);
					} else {
						this.timeAfterLastTick = System.nanoTime();
					}

					this.toast.tick();
					Thread.yield();
					if (Keyboard.isKeyDown(65)) {
						Display.update();
					}

					this.handleScreenshotKey();
					if (this.canvas != null && !this.fullscreen && (this.canvas.getWidth() != this.displayWidth || this.canvas.getHeight() != this.displayHeight)) {
						this.displayWidth = this.canvas.getWidth();
						this.displayHeight = this.canvas.getHeight();
						if (this.displayWidth <= 0) {
							this.displayWidth = 1;
						}

						if (this.displayHeight <= 0) {
							this.displayHeight = 1;
						}

						this.resize(this.displayWidth, this.displayHeight);
					}

					this.logGlError("Post render");
					i++;

					for (this.paused = !this.isWorldRemote() && this.currentScreen != null && this.currentScreen.shouldPause(); System.currentTimeMillis() >= l + 1000L; i = 0) {
						this.debugText = i + " fps, " + ChunkBuilder.chunkUpdates + " chunk updates";
						ChunkBuilder.chunkUpdates = 0;
						l += 1000L;
					}
				} catch (SessionLockException sessionLockException8) {
					this.world = null;
					this.setWorld(null);
					this.setScreen(new WorldSaveConflictScreen());
				} catch (OutOfMemoryError outOfMemoryError) {
					this.cleanHeap();
					this.setScreen(new OutOfMemoryScreen());
					System.gc();
				}
			}
		} catch (ProgressRenderError progressRenderError) {
		} catch (Throwable throwable4) {
			this.cleanHeap();
			throwable4.printStackTrace();
			this.gameCrashed(new CrashReport("Unexpected error", throwable4));
		} finally {
			this.stop();
		}
	}

	public void cleanHeap() {
		try {
			MEMORY_RESERVED_FOR_CRASH = new byte[0];
			this.worldRenderer.releaseGlLists();
		} catch (Throwable var4) {
		}

		try {
			System.gc();
			Box.clearCache();
			Vec3d.clearCache();
		} catch (Throwable var3) {
		}

		try {
			System.gc();
			this.setWorld(null);
		} catch (Throwable var2) {
		}

		System.gc();
	}

	private void handleScreenshotKey() {
		if (Keyboard.isKeyDown(60)) {
			if (!this.screenshotKeyDown) {
				this.screenshotKeyDown = true;
				this.inGameHud.addChatMessage(Screenshot.take(runDirectoryCache, this.displayWidth, this.displayHeight));
			}
		} else {
			this.screenshotKeyDown = false;
		}
	}

	private void renderProfilerChart(long tickTime) {
		long l2 = 16666666L;
		if (this.timeAfterLastTick == -1L) {
			this.timeAfterLastTick = System.nanoTime();
		}

		long m3 = System.nanoTime();
		tickTimes[frameTimeIndex & frameTimes.length - 1] = tickTime;
		frameTimes[frameTimeIndex++ & frameTimes.length - 1] = m3 - this.timeAfterLastTick;
		this.timeAfterLastTick = m3;
		GL11.glClear(256);
		GL11.glMatrixMode(5889);
		GL11.glLoadIdentity();
		GL11.glOrtho(0.0, this.displayWidth, this.displayHeight, 0.0, 1000.0, 3000.0);
		GL11.glMatrixMode(5888);
		GL11.glLoadIdentity();
		GL11.glTranslatef(0.0F, 0.0F, -2000.0F);
		GL11.glLineWidth(1.0F);
		GL11.glDisable(3553);
		Tessellator tessellator = Tessellator.INSTANCE;
		tessellator.start(7);
		int i = (int)(l2 / 200000L);
		tessellator.color(536870912);
		tessellator.vertex(0.0, this.displayHeight - i, 0.0);
		tessellator.vertex(0.0, this.displayHeight, 0.0);
		tessellator.vertex(frameTimes.length, this.displayHeight, 0.0);
		tessellator.vertex(frameTimes.length, this.displayHeight - i, 0.0);
		tessellator.color(538968064);
		tessellator.vertex(0.0, this.displayHeight - i * 2, 0.0);
		tessellator.vertex(0.0, this.displayHeight - i, 0.0);
		tessellator.vertex(frameTimes.length, this.displayHeight - i, 0.0);
		tessellator.vertex(frameTimes.length, this.displayHeight - i * 2, 0.0);
		tessellator.draw();
		long n6 = 0L;

		for (int j = 0; j < frameTimes.length; j++) {
			n6 += frameTimes[j];
		}

		int var20 = (int)(n6 / 200000L / frameTimes.length);
		tessellator.start(7);
		tessellator.color(541065216);
		tessellator.vertex(0.0, this.displayHeight - var20, 0.0);
		tessellator.vertex(0.0, this.displayHeight, 0.0);
		tessellator.vertex(frameTimes.length, this.displayHeight, 0.0);
		tessellator.vertex(frameTimes.length, this.displayHeight - var20, 0.0);
		tessellator.draw();
		tessellator.start(1);

		for (int k = 0; k < frameTimes.length; k++) {
			int l9 = (k - frameTimeIndex & frameTimes.length - 1) * 255 / frameTimes.length;
			int m10 = l9 * l9 / 255;
			m10 = m10 * m10 / 255;
			int n11 = m10 * m10 / 255;
			n11 = n11 * n11 / 255;
			if (frameTimes[k] > l2) {
				tessellator.color(-16777216 + m10 * 65536);
			} else {
				tessellator.color(-16777216 + m10 * 256);
			}

			long o = frameTimes[k] / 200000L;
			long p = tickTimes[k] / 200000L;
			tessellator.vertex(k + 0.5F, (float)(this.displayHeight - o) + 0.5F, 0.0);
			tessellator.vertex(k + 0.5F, this.displayHeight + 0.5F, 0.0);
			tessellator.color(-16777216 + m10 * 65536 + m10 * 256 + m10 * 1);
			tessellator.vertex(k + 0.5F, (float)(this.displayHeight - o) + 0.5F, 0.0);
			tessellator.vertex(k + 0.5F, (float)(this.displayHeight - (o - p)) + 0.5F, 0.0);
		}

		tessellator.draw();
		GL11.glEnable(3553);
	}

	public void scheduleStop() {
		this.running = false;
	}

	public void lockMouse() {
		if (Display.isActive()) {
			if (!this.focused) {
				this.focused = true;
				this.mouse.lockCursor();
				this.setScreen(null);
				this.attackCooldown = 10000;
				this.lastClickTicks = this.ticksPlayed + 10000;
			}
		}
	}

	public void unlockMouse() {
		if (this.focused) {
			if (this.player != null) {
				this.player.releaseAllKeys();
			}

			this.focused = false;
			this.mouse.unlockCursor();
		}
	}

	public void pauseGame() {
		if (this.currentScreen == null) {
			this.setScreen(new GameMenuScreen());
		}
	}

	private void handleMouseDown(int button, boolean holdingAttack) {
		if (!this.interactionManager.noTick) {
			if (!holdingAttack) {
				this.attackCooldown = 0;
			}

			if (button != 0 || this.attackCooldown <= 0) {
				if (holdingAttack && this.crosshairTarget != null && this.crosshairTarget.type == HitResultType.BLOCK && button == 0) {
					int i = this.crosshairTarget.blockX;
					int j = this.crosshairTarget.blockY;
					int k = this.crosshairTarget.blockZ;
					this.interactionManager.processBlockBreakingAction(i, j, k, this.crosshairTarget.side);
					this.particleManager.addBlockBreakingParticles(i, j, k, this.crosshairTarget.side);
				} else {
					this.interactionManager.cancelBlockBreaking();
				}
			}
		}
	}

	private void handleMouseClick(int button) {
		if (button != 0 || this.attackCooldown <= 0) {
			if (button == 0) {
				this.player.swingHand();
			}

			int i = 1;
			if (this.crosshairTarget == null) {
				if (button == 0 && !(this.interactionManager instanceof TestInteractionManager)) {
					this.attackCooldown = 10;
				}
			} else if (this.crosshairTarget.type == HitResultType.ENTITY) {
				if (button == 0) {
					this.interactionManager.attackEntity(this.player, this.crosshairTarget.entity);
				}

				if (button == 1) {
					this.interactionManager.interactEntity(this.player, this.crosshairTarget.entity);
				}
			} else if (this.crosshairTarget.type == HitResultType.BLOCK) {
				int j = this.crosshairTarget.blockX;
				int k = this.crosshairTarget.blockY;
				int l = this.crosshairTarget.blockZ;
				int m = this.crosshairTarget.side;
				if (button == 0) {
					this.interactionManager.attackBlock(j, k, l, this.crosshairTarget.side);
				} else {
					ItemStack itemStack8 = this.player.inventory.getSelectedItem();
					int n = itemStack8 != null ? itemStack8.count : 0;
					if (this.interactionManager.interactBlock(this.player, this.world, itemStack8, j, k, l, m)) {
						i = 0;
						this.player.swingHand();
					}

					if (itemStack8 == null) {
						return;
					}

					if (itemStack8.count == 0) {
						this.player.inventory.main[this.player.inventory.selectedSlot] = null;
					} else if (itemStack8.count != n) {
						this.gameRenderer.heldItemRenderer.place();
					}
				}
			}

			if (i != 0 && button == 1) {
				ItemStack itemStack4 = this.player.inventory.getSelectedItem();
				if (itemStack4 != null && this.interactionManager.interactItem(this.player, this.world, itemStack4)) {
					this.gameRenderer.heldItemRenderer.use();
				}
			}
		}
	}

	public void toggleFullscreen() {
		try {
			this.fullscreen = !this.fullscreen;
			if (this.fullscreen) {
				Display.setDisplayMode(Display.getDesktopDisplayMode());
				this.displayWidth = Display.getDisplayMode().getWidth();
				this.displayHeight = Display.getDisplayMode().getHeight();
				if (this.displayWidth <= 0) {
					this.displayWidth = 1;
				}

				if (this.displayHeight <= 0) {
					this.displayHeight = 1;
				}
			} else {
				if (this.canvas != null) {
					this.displayWidth = this.canvas.getWidth();
					this.displayHeight = this.canvas.getHeight();
				} else {
					this.displayWidth = this.initWidth;
					this.displayHeight = this.initHeight;
				}

				if (this.displayWidth <= 0) {
					this.displayWidth = 1;
				}

				if (this.displayHeight <= 0) {
					this.displayHeight = 1;
				}
			}

			if (this.currentScreen != null) {
				this.resize(this.displayWidth, this.displayHeight);
			}

			Display.setFullscreen(this.fullscreen);
			Display.update();
		} catch (Exception exception) {
			exception.printStackTrace();
		}
	}

	private void resize(int width, int height) {
		if (width <= 0) {
			width = 1;
		}

		if (height <= 0) {
			height = 1;
		}

		this.displayWidth = width;
		this.displayHeight = height;
		if (this.currentScreen != null) {
			ScreenScaler screenScaler = new ScreenScaler(this.options, width, height);
			int i = screenScaler.getScaledWidth();
			int j = screenScaler.getScaledHeight();
			this.currentScreen.init(this, i, j);
		}
	}

	private void handlePickBlock() {
		if (this.crosshairTarget != null) {
			int i = this.world.getBlockId(this.crosshairTarget.blockX, this.crosshairTarget.blockY, this.crosshairTarget.blockZ);
			if (i == Block.GRASS_BLOCK.id) {
				i = Block.DIRT.id;
			}

			if (i == Block.DOUBLE_SLAB.id) {
				i = Block.SLAB.id;
			}

			if (i == Block.BEDROCK.id) {
				i = Block.STONE.id;
			}

			this.player.inventory.setHeldItem(i, this.interactionManager instanceof TestInteractionManager);
		}
	}

	private void startSessionCheck() {
		(new Thread() {
				@Override
				public void run() {
					try {
						HttpURLConnection httpURLConnection = (HttpURLConnection)new URL(
								"https://login.minecraft.net/session?name=" + Minecraft.this.session.username + "&session=" + Minecraft.this.session.sessionId
							)
							.openConnection();
						httpURLConnection.connect();
						if (httpURLConnection.getResponseCode() == 400) {
							Minecraft.failedSessionCheckTime = System.currentTimeMillis();
						}

						httpURLConnection.disconnect();
					} catch (Exception exception) {
						exception.printStackTrace();
					}
				}
			})
			.start();
	}

	public void tick() {
		if (this.ticksPlayed == 6000) {
			this.startSessionCheck();
		}

		this.stats.tick();
		this.inGameHud.tick();
		this.gameRenderer.updateTargetedEntity(1.0F);
		if (this.player != null) {
			ChunkSource chunkSource = this.world.getChunkSource();
			if (chunkSource instanceof LegacyChunkCache) {
				LegacyChunkCache legacyChunkCache = (LegacyChunkCache)chunkSource;
				int j = MathHelper.floor((int)this.player.x) >> 4;
				int l7 = MathHelper.floor((int)this.player.z) >> 4;
				legacyChunkCache.setSpawnPoint(j, l7);
			}
		}

		if (!this.paused && this.world != null) {
			this.interactionManager.tick();
		}

		GL11.glBindTexture(3553, this.textureManager.getTextureId("/terrain.png"));
		if (!this.paused) {
			this.textureManager.tick();
		}

		if (this.currentScreen == null && this.player != null) {
			if (this.player.health <= 0) {
				this.setScreen(null);
			} else if (this.player.isSleeping() && this.world != null && this.world.isRemote) {
				this.setScreen(new SleepingChatScreen());
			}
		} else if (this.currentScreen != null && this.currentScreen instanceof SleepingChatScreen && !this.player.isSleeping()) {
			this.setScreen(null);
		}

		if (this.currentScreen != null) {
			this.attackCooldown = 10000;
			this.lastClickTicks = this.ticksPlayed + 10000;
		}

		if (this.currentScreen != null) {
			this.currentScreen.tickInput();
			if (this.currentScreen != null) {
				this.currentScreen.particlesGui.tick();
				this.currentScreen.tick();
			}
		}

		if (this.currentScreen == null || this.currentScreen.passEvents) {
			while (org.lwjgl.input.Mouse.next()) {
				long l2 = System.currentTimeMillis() - this.lastTickTime;
				if (l2 <= 200L) {
					int k = org.lwjgl.input.Mouse.getEventDWheel();
					if (k != 0) {
						this.player.inventory.scrollInHotbar(k);
						if (this.options.discreteScroll) {
							if (k > 0) {
								k = 1;
							}

							if (k < 0) {
								k = -1;
							}

							this.options.totalDiscreteScroll += k * 0.25F;
						}
					}

					if (this.currentScreen == null) {
						if (!this.focused && org.lwjgl.input.Mouse.getEventButtonState()) {
							this.lockMouse();
						} else {
							if (org.lwjgl.input.Mouse.getEventButton() == 0 && org.lwjgl.input.Mouse.getEventButtonState()) {
								this.handleMouseClick(0);
								this.lastClickTicks = this.ticksPlayed;
							}

							if (org.lwjgl.input.Mouse.getEventButton() == 1 && org.lwjgl.input.Mouse.getEventButtonState()) {
								this.handleMouseClick(1);
								this.lastClickTicks = this.ticksPlayed;
							}

							if (org.lwjgl.input.Mouse.getEventButton() == 2 && org.lwjgl.input.Mouse.getEventButtonState()) {
								this.handlePickBlock();
							}
						}
					} else if (this.currentScreen != null) {
						this.currentScreen.onMouseEvent();
					}
				}
			}

			if (this.attackCooldown > 0) {
				this.attackCooldown--;
			}

			while (Keyboard.next()) {
				this.player.updateKey(Keyboard.getEventKey(), Keyboard.getEventKeyState());
				if (Keyboard.getEventKeyState()) {
					if (Keyboard.getEventKey() == 87) {
						this.toggleFullscreen();
					} else {
						if (this.currentScreen != null) {
							this.currentScreen.onKeyboardEvent();
						} else {
							if (Keyboard.getEventKey() == 1) {
								this.pauseGame();
							}

							if (Keyboard.getEventKey() == 31 && Keyboard.isKeyDown(61)) {
								this.forceResourceReload();
							}

							if (Keyboard.getEventKey() == 59) {
								this.options.hideHud = !this.options.hideHud;
							}

							if (Keyboard.getEventKey() == 61) {
								this.options.debugHud = !this.options.debugHud;
							}

							if (Keyboard.getEventKey() == 63) {
								this.options.thirdPerson = !this.options.thirdPerson;
							}

							if (Keyboard.getEventKey() == 66) {
								this.options.cinematicMode = !this.options.cinematicMode;
							}

							if (Keyboard.getEventKey() == this.options.inventoryKey.code) {
								this.setScreen(new InventoryScreen(this.player));
							}

							if (Keyboard.getEventKey() == this.options.dropKey.code) {
								this.player.dropSelectedItem();
							}

							if (this.isWorldRemote() && Keyboard.getEventKey() == this.options.chatKey.code) {
								this.setScreen(new ChatScreen());
							}
						}

						for (int i = 0; i < 9; i++) {
							if (Keyboard.getEventKey() == 2 + i) {
								this.player.inventory.selectedSlot = i;
							}
						}

						if (Keyboard.getEventKey() == this.options.fogKey.code) {
							this.options.setInt(Option.RENDER_DISTANCE, !Keyboard.isKeyDown(42) && !Keyboard.isKeyDown(54) ? 1 : -1);
						}
					}
				}
			}

			if (this.currentScreen == null) {
				if (org.lwjgl.input.Mouse.isButtonDown(0) && this.ticksPlayed - this.lastClickTicks >= this.timer.tps / 4.0F && this.focused) {
					this.handleMouseClick(0);
					this.lastClickTicks = this.ticksPlayed;
				}

				if (org.lwjgl.input.Mouse.isButtonDown(1) && this.ticksPlayed - this.lastClickTicks >= this.timer.tps / 4.0F && this.focused) {
					this.handleMouseClick(1);
					this.lastClickTicks = this.ticksPlayed;
				}
			}

			this.handleMouseDown(0, this.currentScreen == null && org.lwjgl.input.Mouse.isButtonDown(0) && this.focused);
		}

		if (this.world != null) {
			if (this.player != null) {
				this.joinPlayerCounter++;
				if (this.joinPlayerCounter == 30) {
					this.joinPlayerCounter = 0;
					this.world.loadChunksNearEntity(this.player);
				}
			}

			this.world.difficulty = this.options.difficulty;
			if (this.world.isRemote) {
				this.world.difficulty = 3;
			}

			if (!this.paused) {
				this.gameRenderer.updateCamera();
			}

			if (!this.paused) {
				this.worldRenderer.tick();
			}

			if (!this.paused) {
				if (this.world.lightningTicksLeft > 0) {
					this.world.lightningTicksLeft--;
				}

				this.world.tickEntities();
			}

			if (!this.paused || this.isWorldRemote()) {
				this.world.allowSpawning(this.options.difficulty > 0, true);
				this.world.tick();
			}

			if (!this.paused && this.world != null) {
				this.world.displayTick(MathHelper.floor(this.player.x), MathHelper.floor(this.player.y), MathHelper.floor(this.player.z));
			}

			if (!this.paused) {
				this.particleManager.removeDeadParticles();
			}
		}

		this.lastTickTime = System.currentTimeMillis();
	}

	private void forceResourceReload() {
		System.out.println("FORCING RELOAD!");
		this.soundManager = new SoundManager();
		this.soundManager.loadSounds(this.options);
		this.resourceDownloadThread.reload();
	}

	public boolean isWorldRemote() {
		return this.world != null && this.world.isRemote;
	}

	public void startGame(String worldName, String name, long seed) {
		this.setWorld(null);
		System.gc();
		if (this.worldStorageSource.needsConversion(worldName)) {
			this.convertAndSaveWorld(worldName, name);
		} else {
			WorldStorage worldStorage = this.worldStorageSource.get(worldName, false);
			Object object = null;
			object = new World(worldStorage, name, seed);
			if (((World)object).newWorld) {
				this.stats.increment(Stats.CREATE_WORLD, 1);
				this.stats.increment(Stats.START_GAME, 1);
				this.setWorld((World)object, "Generating level");
			} else {
				this.stats.increment(Stats.LOAD_WORLD, 1);
				this.stats.increment(Stats.START_GAME, 1);
				this.setWorld((World)object, "Loading level");
			}
		}
	}

	public void changeDimension() {
		System.out.println("Toggling dimension!!");
		if (this.player.dimensionId == -1) {
			this.player.dimensionId = 0;
		} else {
			this.player.dimensionId = -1;
		}

		this.world.remove(this.player);
		this.player.dead = false;
		double d = this.player.x;
		double e = this.player.z;
		double f = 8.0;
		if (this.player.dimensionId == -1) {
			d /= f;
			e /= f;
			this.player.setPositionAndAnglesKeepPrevAngles(d, this.player.y, e, this.player.yaw, this.player.pitch);
			if (this.player.isAlive()) {
				this.world.updateEntity(this.player, false);
			}

			Object object4 = null;
			object4 = new World(this.world, Dimension.fromId(-1));
			this.setWorld((World)object4, "Entering the Nether", this.player);
		} else {
			d *= f;
			e *= f;
			this.player.setPositionAndAnglesKeepPrevAngles(d, this.player.y, e, this.player.yaw, this.player.pitch);
			if (this.player.isAlive()) {
				this.world.updateEntity(this.player, false);
			}

			Object object6 = null;
			object6 = new World(this.world, Dimension.fromId(0));
			this.setWorld((World)object6, "Leaving the Nether", this.player);
		}

		this.player.world = this.world;
		if (this.player.isAlive()) {
			this.player.setPositionAndAnglesKeepPrevAngles(d, this.player.y, e, this.player.yaw, this.player.pitch);
			this.world.updateEntity(this.player, false);
			new PortalForcer().moveToPortal(this.world, this.player);
		}
	}

	public void setWorld(World world) {
		this.setWorld(world, "");
	}

	public void setWorld(World world, String message) {
		this.setWorld(world, message, null);
	}

	public void setWorld(World world, String message, PlayerEntity player) {
		this.stats.m_08957619();
		this.stats.save();
		this.camera = null;
		this.progressRenderer.progressStart(message);
		this.progressRenderer.progressStage("");
		this.soundManager.playStreaming(null, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
		if (this.world != null) {
			this.world.savingProgress(this.progressRenderer);
		}

		this.world = world;
		if (world != null) {
			this.interactionManager.setWorld(world);
			if (!this.isWorldRemote()) {
				if (player == null) {
					this.player = world.getPlayerForProxy(ClientPlayerEntity.class);
				}
			} else if (this.player != null) {
				this.player.teleportTop();
				if (world != null) {
					world.spawnEntity(this.player);
				}
			}

			if (!world.isRemote) {
				this.prepareWorld(message);
			}

			if (this.player == null) {
				this.player = (ClientPlayerEntity)this.interactionManager.createPlayer(world);
				this.player.teleportTop();
				this.interactionManager.preparePlayer(this.player);
			}

			this.player.input = new KeyboardInput(this.options);
			if (this.worldRenderer != null) {
				this.worldRenderer.setWorld(world);
			}

			if (this.particleManager != null) {
				this.particleManager.setWorld(world);
			}

			this.interactionManager.preparePlayerRespawn(this.player);
			if (player != null) {
				world.saveWorldData();
			}

			ChunkSource chunkSource = world.getChunkSource();
			if (chunkSource instanceof LegacyChunkCache) {
				LegacyChunkCache legacyChunkCache = (LegacyChunkCache)chunkSource;
				int i = MathHelper.floor((int)this.player.x) >> 4;
				int j = MathHelper.floor((int)this.player.z) >> 4;
				legacyChunkCache.setSpawnPoint(i, j);
			}

			world.addPlayer(this.player);
			if (world.newWorld) {
				world.savingProgress(this.progressRenderer);
			}

			this.camera = this.player;
		} else {
			this.player = null;
		}

		System.gc();
		this.lastTickTime = 0L;
	}

	private void convertAndSaveWorld(String worldName, String name) {
		this.progressRenderer.progressStart("Converting World to " + this.worldStorageSource.getName());
		this.progressRenderer.progressStage("This may take a while :)");
		this.worldStorageSource.convert(worldName, this.progressRenderer);
		this.startGame(worldName, name, 0L);
	}

	private void prepareWorld(String worldName) {
		this.progressRenderer.progressStart(worldName);
		this.progressRenderer.progressStage("Building terrain");
		int i = 128;
		int j = 0;
		int k = i * 2 / 16 + 1;
		k *= k;
		ChunkSource chunkSource = this.world.getChunkSource();
		Vec3i vec3i = this.world.getSpawnPos();
		if (this.player != null) {
			vec3i.x = (int)this.player.x;
			vec3i.z = (int)this.player.z;
		}

		if (chunkSource instanceof LegacyChunkCache) {
			LegacyChunkCache legacyChunkCache = (LegacyChunkCache)chunkSource;
			legacyChunkCache.setSpawnPoint(vec3i.x >> 4, vec3i.z >> 4);
		}

		for (int l = -i; l <= i; l += 16) {
			for (int m = -i; m <= i; m += 16) {
				this.progressRenderer.progressStagePercentage(j++ * 100 / k);
				this.world.getBlockId(vec3i.x + l, 64, vec3i.z + m);

				while (this.world.doLightingUpdates()) {
				}
			}
		}

		this.progressRenderer.progressStage("Simulating world for a bit");
		int var10 = 2000;
		this.world.tickChunks();
	}

	public void loadResource(String path, File file) {
		int i = path.indexOf("/");
		String string = path.substring(0, i);
		path = path.substring(i + 1);
		if (string.equalsIgnoreCase("sound")) {
			this.soundManager.loadSound(path, file);
		} else if (string.equalsIgnoreCase("newsound")) {
			this.soundManager.loadSound(path, file);
		} else if (string.equalsIgnoreCase("streaming")) {
			this.soundManager.loadStreaming(path, file);
		} else if (string.equalsIgnoreCase("music")) {
			this.soundManager.loadMusic(path, file);
		} else if (string.equalsIgnoreCase("newmusic")) {
			this.soundManager.loadMusic(path, file);
		}
	}

	public OpenGlCapabilities getOpenGlCapabilities() {
		return this.openGlCapabilities;
	}

	public String getRenderChunkDebugInfo() {
		return this.worldRenderer.getChunkDebugInfo();
	}

	public String getRenderEntityDebugInfo() {
		return this.worldRenderer.getEntityDebugInfo();
	}

	public String getChunkSourceDebugInfo() {
		return this.world.getDebugInfo();
	}

	public String getWorldDebugInfo() {
		return "P: " + this.particleManager.toString() + ". T: " + this.world.getEntityCount();
	}

	public void respawnPlayer(boolean worldSpawn, int dimension) {
		if (!this.world.isRemote && !this.world.dimension.hasWorldSpawn()) {
			this.changeDimension();
		}

		Object object3 = null;
		Object object5 = null;
		int i = 1;
		if (this.player != null && !worldSpawn) {
			object3 = this.player.getSpawnPos();
			if (object3 != null) {
				object5 = PlayerEntity.findRespawnPosition(this.world, (Vec3i)object3);
				if (object5 == null) {
					this.player.sendMessage("tile.bed.notValid");
				}
			}
		}

		if (object5 == null) {
			object5 = this.world.getSpawnPos();
			i = 0;
		}

		ChunkSource chunkSource = this.world.getChunkSource();
		if (chunkSource instanceof LegacyChunkCache) {
			LegacyChunkCache legacyChunkCache = (LegacyChunkCache)chunkSource;
			legacyChunkCache.setSpawnPoint(((Vec3i)object5).x >> 4, ((Vec3i)object5).z >> 4);
		}

		this.world.updateSpawnPosition();
		this.world.updateEntityLists();
		int j = 0;
		if (this.player != null) {
			j = this.player.id;
			this.world.remove(this.player);
		}

		this.camera = null;
		this.player = (ClientPlayerEntity)this.interactionManager.createPlayer(this.world);
		this.player.dimensionId = dimension;
		this.camera = this.player;
		this.player.teleportTop();
		if (i != 0) {
			this.player.setSpawnPos((Vec3i)object3);
			this.player.setPositionAndAnglesKeepPrevAngles(((Vec3i)object5).x + 0.5F, ((Vec3i)object5).y + 0.1F, ((Vec3i)object5).z + 0.5F, 0.0F, 0.0F);
		}

		this.interactionManager.preparePlayer(this.player);
		this.world.addPlayer(this.player);
		this.player.input = new KeyboardInput(this.options);
		this.player.id = j;
		this.player.spawn();
		this.interactionManager.preparePlayerRespawn(this.player);
		this.prepareWorld("Respawning");
		if (this.currentScreen instanceof DeathScreen) {
			this.setScreen(null);
		}
	}

	public static void start(String username, String sessionId) {
		startAndConnect(username, sessionId, null);
	}

	public static void startAndConnect(String username, String sessionId, String server) {
		int i = 0;
		String string = username;
		final Frame frame = new Frame("Minecraft");
		Canvas canvas = new Canvas();
		frame.setLayout(new BorderLayout());
		frame.add(canvas, "Center");
		canvas.setPreferredSize(new java.awt.Dimension(854, 480));
		frame.pack();
		frame.setLocationRelativeTo(null);
		final Minecraft minecraft7 = new Minecraft(frame, canvas, null, 854, 480, (boolean)i) {
			@Override
			public void handleCrash(CrashReport crashReport) {
				frame.removeAll();
				frame.add(new CrashReportPanel(crashReport), "Center");
				frame.validate();
			}
		};
		final Thread thread = new Thread(minecraft7, "Minecraft main thread");
		thread.setPriority(10);
		minecraft7.hostAddress = "www.minecraft.net";
		if (string != null && sessionId != null) {
			minecraft7.session = new Session(string, sessionId);
		} else {
			minecraft7.session = new Session("Player" + System.currentTimeMillis() % 1000L, "");
		}

		if (server != null) {
			String[] strings = server.split(":");
			minecraft7.setStartupServer(strings[0], Integer.parseInt(strings[1]));
		}

		frame.setVisible(true);
		frame.addWindowListener(new WindowAdapter() {
			@Override
			public void windowClosing(WindowEvent windowEvent) {
				minecraft7.scheduleStop();

				try {
					thread.join();
				} catch (InterruptedException interruptedException) {
					interruptedException.printStackTrace();
				}

				System.exit(0);
			}
		});
		thread.start();
	}

	public ClientNetworkHandler getNetworkHandler() {
		return this.player instanceof MultiplayerClientPlayerEntity ? ((MultiplayerClientPlayerEntity)this.player).networkHandler : null;
	}

	public static void main(String[] args) {
		Object object1 = null;
		Object object3 = null;
		object1 = "Player" + System.currentTimeMillis() % 1000L;
		if (args.length > 0) {
			object1 = args[0];
		}

		object3 = "-";
		if (args.length > 1) {
			object3 = args[1];
		}

		start((String)object1, (String)object3);
	}

	public static boolean isDisplayGui() {
		return INSTANCE == null || !INSTANCE.options.hideHud;
	}

	public static boolean isFancyGraphicsEnabled() {
		return INSTANCE != null && INSTANCE.options.fancyGraphics;
	}

	public static boolean isAmbientOcclusionEnabled() {
		return INSTANCE != null && INSTANCE.options.ao;
	}

	public static boolean isDebugProfilerEnabled() {
		return INSTANCE != null && INSTANCE.options.debugHud;
	}

	public boolean isCommand(String message) {
		if (message.startsWith("/")) {
		}

		return false;
	}
}
