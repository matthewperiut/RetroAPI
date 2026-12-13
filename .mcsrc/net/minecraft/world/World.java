package net.minecraft.world;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.TreeSet;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.block.LiquidBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.material.Material;
import net.minecraft.client.gui.screen.LoadingDisplay;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.ai.pathing.Path;
import net.minecraft.entity.ai.pathing.PathNodeNavigator;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.source.BiomeSource;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkCache;
import net.minecraft.world.chunk.ChunkSource;
import net.minecraft.world.chunk.LegacyChunkCache;
import net.minecraft.world.chunk.light.LightUpdate;
import net.minecraft.world.chunk.storage.ChunkStorage;
import net.minecraft.world.dimension.Dimension;
import net.minecraft.world.event.listener.GameEventListener;
import net.minecraft.world.explosion.Explosion;
import net.minecraft.world.storage.PersistentStateManager;
import net.minecraft.world.storage.WorldStorage;
import net.ornithemc.osl.blockstates.impl.world.WorldExtensionImpl;

public class World implements BlockView, WorldExtensionImpl, net.ornithemc.osl.crashreports.impl.world.WorldExtensionImpl {
	public boolean instantBlockUpdateEnabled = false;
	private List<LightUpdate> lightingQueue = new ArrayList<>();
	public List<Entity> entities = new ArrayList<>();
	private List<Entity> entitiesToUnload = new ArrayList<>();
	private TreeSet<BlockEvent> scheduledUpdates = new TreeSet<>();
	private Set<BlockEvent> scheduledUpdateSet = new HashSet<>();
	public List<BlockEntity> blockEntities = new ArrayList<>();
	private List<BlockEntity> blockEntityUpdateQueue = new ArrayList<>();
	public List<PlayerEntity> players = new ArrayList<>();
	public List<Entity> globalEntities = new ArrayList<>();
	private long worldTimeMask = 16777215L;
	public int ambientDarkness = 0;
	protected int lcgBlockSeed = new Random().nextInt();
	protected final int lcgBlockSeedIncrement = 1013904223;
	protected float rainGradientPrev;
	protected float rainGradient;
	protected float thunderGradientPrev;
	protected float thunderGradient;
	protected int ticksSinceLightning = 0;
	public int lightningTicksLeft = 0;
	public boolean pauseTicking = false;
	private long timeLoaded = System.currentTimeMillis();
	protected int saveInterval = 40;
	public int difficulty;
	public Random random = new Random();
	public boolean newWorld = false;
	public final Dimension dimension;
	protected List<GameEventListener> eventListeners = new ArrayList<>();
	protected ChunkSource chunkSource;
	protected final WorldStorage storage;
	protected WorldProperties properties;
	public boolean eventProcessingEnabled;
	private boolean allPlayersSleeping;
	public PersistentStateManager persistentStateManager;
	private ArrayList<Box> tempCollisionBoxes = new ArrayList<>();
	private boolean processingDeferred;
	private int lightingUpdateCount = 0;
	private boolean allowMonsterSpawning = true;
	private boolean allowMobSpawning = true;
	static int lightingQueueCount = 0;
	private Set<ChunkPos> activeChunks = new HashSet<>();
	private int ambientSoundCounter = this.random.nextInt(12000);
	private List<Entity> tempEntityList = new ArrayList<>();
	public boolean isRemote = false;

	@Override
	public BiomeSource getBiomeSource() {
		return this.dimension.biomeSource;
	}

	@Environment(EnvType.CLIENT)
	public World(WorldStorage storage, String name, Dimension dimension, long seed) {
		this.storage = storage;
		this.properties = new WorldProperties(seed, name);
		this.dimension = dimension;
		this.persistentStateManager = new PersistentStateManager(storage);
		dimension.setWorld(this);
		this.chunkSource = this.createChunkCache();
		this.updateSkyBrightness();
		this.prepareWeather();
	}

	@Environment(EnvType.CLIENT)
	public World(World world, Dimension dimension) {
		this.timeLoaded = world.timeLoaded;
		this.storage = world.storage;
		this.properties = new WorldProperties(world.properties);
		this.persistentStateManager = new PersistentStateManager(this.storage);
		this.dimension = dimension;
		dimension.setWorld(this);
		this.chunkSource = this.createChunkCache();
		this.updateSkyBrightness();
		this.prepareWeather();
	}

	@Environment(EnvType.CLIENT)
	public World(WorldStorage storage, String name, long seed) {
		this(storage, name, seed, null);
	}

	public World(WorldStorage storage, String name, long seed, Dimension dimension) {
		this.storage = storage;
		this.persistentStateManager = new PersistentStateManager(storage);
		this.properties = storage.loadProperties();
		this.newWorld = this.properties == null;
		if (dimension != null) {
			this.dimension = dimension;
		} else if (this.properties != null && this.properties.getDimensionId() == -1) {
			this.dimension = Dimension.fromId(-1);
		} else {
			this.dimension = Dimension.fromId(0);
		}

		int i = 0;
		if (this.properties == null) {
			this.properties = new WorldProperties(seed, name);
			i = 1;
		} else {
			this.properties.setName(name);
		}

		this.dimension.setWorld(this);
		this.chunkSource = this.createChunkCache();
		if (i != 0) {
			this.initializeSpawnPoint();
		}

		this.updateSkyBrightness();
		this.prepareWeather();
	}

	protected ChunkSource createChunkCache() {
		ChunkStorage chunkStorage = this.storage.getChunkStorage(this.dimension);
		return new ChunkCache(this, chunkStorage, this.dimension.createChunkGenerator());
	}

	protected void initializeSpawnPoint() {
		this.eventProcessingEnabled = true;
		int i = 0;
		int j = 64;

		int k;
		for (k = 0; !this.dimension.isValidSpawnPoint(i, k); k += this.random.nextInt(64) - this.random.nextInt(64)) {
			i += this.random.nextInt(64) - this.random.nextInt(64);
		}

		this.properties.setSpawn(i, j, k);
		this.eventProcessingEnabled = false;
	}

	@Environment(EnvType.CLIENT)
	public void updateSpawnPosition() {
		if (this.properties.getSpawnY() <= 0) {
			this.properties.setSpawnY(64);
		}

		int i = this.properties.getSpawnX();

		int j;
		for (j = this.properties.getSpawnZ(); this.getSpawnBlockId(i, j) == 0; j += this.random.nextInt(8) - this.random.nextInt(8)) {
			i += this.random.nextInt(8) - this.random.nextInt(8);
		}

		this.properties.setSpawnX(i);
		this.properties.setSpawnZ(j);
	}

	public int getSpawnBlockId(int x, int z) {
		int i = 63;

		while (!this.isAir(x, i + 1, z)) {
			i++;
		}

		return this.getBlockId(x, i, z);
	}

	@Environment(EnvType.CLIENT)
	public void saveWorldData() {
	}

	@Environment(EnvType.CLIENT)
	public void addPlayer(PlayerEntity player) {
		try {
			NbtCompound nbtCompound = this.properties.getPlayerNbt();
			if (nbtCompound != null) {
				player.read(nbtCompound);
				this.properties.setPlayerNbt(null);
			}

			if (this.chunkSource instanceof LegacyChunkCache) {
				LegacyChunkCache legacyChunkCache = (LegacyChunkCache)this.chunkSource;
				int i = MathHelper.floor((int)player.x) >> 4;
				int j = MathHelper.floor((int)player.z) >> 4;
				legacyChunkCache.setSpawnPoint(i, j);
			}

			this.spawnEntity(player);
		} catch (Exception exception) {
			exception.printStackTrace();
		}
	}

	public void saveWithLoadingDisplay(boolean saveEntities, LoadingDisplay loadingDisplay) {
		if (this.chunkSource.canSave()) {
			if (loadingDisplay != null) {
				loadingDisplay.progressStartNoAbort("Saving level");
			}

			this.save();
			if (loadingDisplay != null) {
				loadingDisplay.progressStage("Saving chunks");
			}

			this.chunkSource.save((boolean)saveEntities, loadingDisplay);
		}
	}

	private void save() {
		this.checkSessionLock();
		this.storage.save(this.properties, this.players);
		this.persistentStateManager.save();
	}

	@Environment(EnvType.CLIENT)
	public boolean attemptSaving(int i) {
		if (!this.chunkSource.canSave()) {
			return true;
		}

		if (i == 0) {
			this.save();
		}

		return this.chunkSource.save(false, null);
	}

	@Override
	public int getBlockId(int x, int y, int z) {
		if (x < -32000000 || z < -32000000 || x >= 32000000 || z > 32000000) {
			return 0;
		} else if (y < 0) {
			return 0;
		} else {
			return y >= 128 ? 0 : this.getChunk(x >> 4, z >> 4).getBlockId(x & 15, y, z & 15);
		}
	}

	public boolean isAir(int x, int y, int z) {
		return this.getBlockId(x, y, z) == 0;
	}

	public boolean isPosLoaded(int x, int y, int z) {
		return y >= 0 && y < 128 ? this.hasChunk(x >> 4, z >> 4) : false;
	}

	public boolean isRegionLoaded(int x, int y, int z, int range) {
		return this.isRegionLoaded(x - range, y - range, z - range, x + range, y + range, z + range);
	}

	public boolean isRegionLoaded(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
		if (maxY >= 0 && minY < 128) {
			minX >>= 4;
			minY >>= 4;
			minZ >>= 4;
			maxX >>= 4;
			maxY >>= 4;
			maxZ >>= 4;

			for (int i = minX; i <= maxX; i++) {
				for (int j = minZ; j <= maxZ; j++) {
					if (!this.hasChunk(i, j)) {
						return false;
					}
				}
			}

			return true;
		} else {
			return false;
		}
	}

	private boolean hasChunk(int x, int z) {
		return this.chunkSource.isChunkLoaded(x, z);
	}

	public Chunk getChunkFromPos(int x, int z) {
		return this.getChunk(x >> 4, z >> 4);
	}

	public Chunk getChunk(int chunkX, int chunkZ) {
		return this.chunkSource.getChunk(chunkX, chunkZ);
	}

	public boolean setBlockWithoutNotifyingNeighbors(int x, int y, int z, int blockId, int meta) {
		if (x < -32000000 || z < -32000000 || x >= 32000000 || z > 32000000) {
			return false;
		}

		if (y < 0) {
			return false;
		}

		if (y >= 128) {
			return false;
		}

		Chunk chunk = this.getChunk(x >> 4, z >> 4);
		return chunk.setBlock(x & 15, y, z & 15, blockId, meta);
	}

	public boolean setBlockWithoutNotifyingNeighbors(int x, int y, int z, int blockId) {
		if (x < -32000000 || z < -32000000 || x >= 32000000 || z > 32000000) {
			return false;
		}

		if (y < 0) {
			return false;
		}

		if (y >= 128) {
			return false;
		}

		Chunk chunk = this.getChunk(x >> 4, z >> 4);
		return chunk.setBlock(x & 15, y, z & 15, blockId);
	}

	@Override
	public Material getMaterial(int x, int y, int z) {
		int i = this.getBlockId(x, y, z);
		return i == 0 ? Material.AIR : Block.BLOCKS[i].material;
	}

	@Override
	public int getBlockMeta(int x, int y, int z) {
		if (x < -32000000 || z < -32000000 || x >= 32000000 || z > 32000000) {
			return 0;
		}

		if (y < 0) {
			return 0;
		}

		if (y >= 128) {
			return 0;
		}

		Chunk chunk = this.getChunk(x >> 4, z >> 4);
		x &= 15;
		z &= 15;
		return chunk.getBlockMeta(x, y, z);
	}

	public void setBlockMeta(int x, int y, int z, int meta) {
		if (this.setBlockMetaWithoutNotifyingNeighbors(x, y, z, meta)) {
			int i = this.getBlockId(x, y, z);
			if (Block.BLOCKS_IGNORE_META_UPDATE[i & 0xFF]) {
				this.blockUpdate(x, y, z, i);
			} else {
				this.notifyNeighbors(x, y, z, i);
			}
		}
	}

	public boolean setBlockMetaWithoutNotifyingNeighbors(int x, int y, int z, int meta) {
		if (x < -32000000 || z < -32000000 || x >= 32000000 || z > 32000000) {
			return false;
		}

		if (y < 0) {
			return false;
		}

		if (y >= 128) {
			return false;
		}

		Chunk chunk = this.getChunk(x >> 4, z >> 4);
		x &= 15;
		z &= 15;
		chunk.setBlockMeta(x, y, z, meta);
		return true;
	}

	public boolean setBlock(int x, int y, int z, int blockId) {
		if (this.setBlockWithoutNotifyingNeighbors(x, y, z, blockId)) {
			this.blockUpdate(x, y, z, blockId);
			return true;
		} else {
			return false;
		}
	}

	public boolean setBlock(int x, int y, int z, int blockId, int meta) {
		if (this.setBlockWithoutNotifyingNeighbors(x, y, z, blockId, meta)) {
			this.blockUpdate(x, y, z, blockId);
			return true;
		} else {
			return false;
		}
	}

	public void blockUpdateEvent(int x, int y, int z) {
		for (int i = 0; i < this.eventListeners.size(); i++) {
			this.eventListeners.get(i).blockUpdate(x, y, z);
		}
	}

	protected void blockUpdate(int x, int y, int z, int blockId) {
		this.blockUpdateEvent(x, y, z);
		this.notifyNeighbors(x, y, z, blockId);
	}

	public void setBlocksDirty(int x, int z, int minY, int maxY) {
		if (minY > maxY) {
			int i = maxY;
			maxY = minY;
			minY = i;
		}

		this.setBlocksDirty(x, minY, z, x, maxY, z);
	}

	public void setBlockDirty(int x, int y, int z) {
		for (int i = 0; i < this.eventListeners.size(); i++) {
			this.eventListeners.get(i).setBlocksDirty(x, y, z, x, y, z);
		}
	}

	public void setBlocksDirty(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
		for (int i = 0; i < this.eventListeners.size(); i++) {
			this.eventListeners.get(i).setBlocksDirty(minX, minY, minZ, maxX, maxY, maxZ);
		}
	}

	public void notifyNeighbors(int x, int y, int z, int blockId) {
		this.neighborUpdate(x - 1, y, z, blockId);
		this.neighborUpdate(x + 1, y, z, blockId);
		this.neighborUpdate(x, y - 1, z, blockId);
		this.neighborUpdate(x, y + 1, z, blockId);
		this.neighborUpdate(x, y, z - 1, blockId);
		this.neighborUpdate(x, y, z + 1, blockId);
	}

	private void neighborUpdate(int x, int y, int z, int blockId) {
		if (!this.pauseTicking && !this.isRemote) {
			Block block = Block.BLOCKS[this.getBlockId(x, y, z)];
			if (block != null) {
				block.neighborUpdate(this, x, y, z, blockId);
			}
		}
	}

	public boolean hasSkyLight(int x, int y, int z) {
		return this.getChunk(x >> 4, z >> 4).isAboveMaxHeight(x & 15, y, z & 15);
	}

	public int getBrightness(int x, int y, int z) {
		if (y < 0) {
			return 0;
		}

		if (y >= 128) {
			y = 127;
		}

		return this.getChunk(x >> 4, z >> 4).getLight(x & 15, y, z & 15, 0);
	}

	public int getLightLevel(int x, int y, int z) {
		return this.getLightLevel(x, y, z, true);
	}

	public int getLightLevel(int x, int y, int z, boolean bl) {
		if (x >= -32000000 && z >= -32000000 && x < 32000000 && z <= 32000000) {
			if (bl) {
				int i = this.getBlockId(x, y, z);
				if (i == Block.SLAB.id || i == Block.FARMLAND.id || i == Block.COBBLESTONE_STAIRS.id || i == Block.WOODEN_STAIRS.id) {
					int j = this.getLightLevel(x, y + 1, z, false);
					int k = this.getLightLevel(x + 1, y, z, false);
					int l = this.getLightLevel(x - 1, y, z, false);
					int m = this.getLightLevel(x, y, z + 1, false);
					int n = this.getLightLevel(x, y, z - 1, false);
					if (k > j) {
						j = k;
					}

					if (l > j) {
						j = l;
					}

					if (m > j) {
						j = m;
					}

					if (n > j) {
						j = n;
					}

					return j;
				}
			}

			if (y < 0) {
				return 0;
			}

			if (y >= 128) {
				y = 127;
			}

			Chunk chunk = this.getChunk(x >> 4, z >> 4);
			x &= 15;
			z &= 15;
			return chunk.getLight(x, y, z, this.ambientDarkness);
		} else {
			return 15;
		}
	}

	public boolean isTopY(int x, int y, int z) {
		if (x < -32000000 || z < -32000000 || x >= 32000000 || z > 32000000) {
			return false;
		}

		if (y < 0) {
			return false;
		}

		if (y >= 128) {
			return true;
		}

		if (!this.hasChunk(x >> 4, z >> 4)) {
			return false;
		}

		Chunk chunk = this.getChunk(x >> 4, z >> 4);
		x &= 15;
		z &= 15;
		return chunk.isAboveMaxHeight(x, y, z);
	}

	public int getTopY(int x, int z) {
		if (x >= -32000000 && z >= -32000000 && x < 32000000 && z <= 32000000) {
			if (!this.hasChunk(x >> 4, z >> 4)) {
				return 0;
			}

			Chunk chunk = this.getChunk(x >> 4, z >> 4);
			return chunk.getHeight(x & 15, z & 15);
		} else {
			return 0;
		}
	}

	public void updateLight(LightType lightType, int x, int y, int z, int i) {
		if (!this.dimension.hasCeiling || lightType != LightType.SKY) {
			if (this.isPosLoaded(x, y, z)) {
				if (lightType == LightType.SKY) {
					if (this.isTopY(x, y, z)) {
						i = 15;
					}
				} else if (lightType == LightType.BLOCK) {
					int i6 = this.getBlockId(x, y, z);
					if (Block.BLOCKS_LIGHT_LUMINANCE[i6] > i) {
						i = Block.BLOCKS_LIGHT_LUMINANCE[i6];
					}
				}

				if (this.getBrightness(lightType, x, y, z) != i) {
					this.queueLightUpdate(lightType, x, y, z, x, y, z);
				}
			}
		}
	}

	public int getBrightness(LightType type, int x, int y, int z) {
		if (y < 0) {
			y = 0;
		}

		if (y >= 128) {
			y = 127;
		}

		if (y >= 0 && y < 128 && x >= -32000000 && z >= -32000000 && x < 32000000 && z <= 32000000) {
			int i = x >> 4;
			int j = z >> 4;
			if (!this.hasChunk(i, j)) {
				return 0;
			}

			Chunk chunk = this.getChunk(i, j);
			return chunk.getLight(type, x & 15, y, z & 15);
		} else {
			return type.lightValue;
		}
	}

	public void setLight(LightType lightType, int x, int y, int z, int value) {
		if (x >= -32000000 && z >= -32000000 && x < 32000000 && z <= 32000000) {
			if (y >= 0) {
				if (y < 128) {
					if (this.hasChunk(x >> 4, z >> 4)) {
						Chunk chunk = this.getChunk(x >> 4, z >> 4);
						chunk.setLight(lightType, x & 15, y, z & 15, value);

						for (int i = 0; i < this.eventListeners.size(); i++) {
							this.eventListeners.get(i).blockUpdate(x, y, z);
						}
					}
				}
			}
		}
	}

	@Environment(EnvType.CLIENT)
	@Override
	public float getNaturalBrightness(int x, int y, int z, int blockLight) {
		int i = this.getLightLevel(x, y, z);
		if (i < blockLight) {
			i = blockLight;
		}

		return this.dimension.lightLevelToLuminance[i];
	}

	@Override
	public float getLuminance(int x, int y, int z) {
		return this.dimension.lightLevelToLuminance[this.getLightLevel(x, y, z)];
	}

	public boolean canMonsterSpawn() {
		return this.ambientDarkness < 4;
	}

	public HitResult raycast(Vec3d start, Vec3d end) {
		return this.raycast(start, end, false, false);
	}

	public HitResult raycast(Vec3d start, Vec3d end, boolean bl) {
		return this.raycast(start, end, (boolean)bl, false);
	}

	public HitResult raycast(Vec3d start, Vec3d end, boolean bl, boolean bl2) {
		if (Double.isNaN(start.x) || Double.isNaN(start.y) || Double.isNaN(start.z)) {
			return null;
		}

		if (!Double.isNaN(end.x) && !Double.isNaN(end.y) && !Double.isNaN(end.z)) {
			int i5 = MathHelper.floor(end.x);
			int j6 = MathHelper.floor(end.y);
			int k7 = MathHelper.floor(end.z);
			int l8 = MathHelper.floor(start.x);
			int m = MathHelper.floor(start.y);
			int n = MathHelper.floor(start.z);
			int o = this.getBlockId(l8, m, n);
			int p = this.getBlockMeta(l8, m, n);
			Block block13 = Block.BLOCKS[o];
			if ((!bl2 || block13 == null || block13.getCollisionShape(this, l8, m, n) != null) && o > 0 && block13.hasCollision(p, (boolean)bl)) {
				HitResult hitResult15 = block13.raycast(this, l8, m, n, start, end);
				if (hitResult15 != null) {
					return hitResult15;
				}
			}

			o = 200;

			while (o-- >= 0) {
				if (Double.isNaN(start.x) || Double.isNaN(start.y) || Double.isNaN(start.z)) {
					return null;
				}

				if (l8 == i5 && m == j6 && n == k7) {
					return null;
				}

				int var40 = true;
				int q = 1;
				int r = 1;
				double d = 999.0;
				double e = 999.0;
				double f = 999.0;
				if (i5 > l8) {
					d = l8 + 1.0;
				} else if (i5 < l8) {
					d = l8 + 0.0;
				} else {
					var40 = false;
				}

				if (j6 > m) {
					e = m + 1.0;
				} else if (j6 < m) {
					e = m + 0.0;
				} else {
					q = 0;
				}

				if (k7 > n) {
					f = n + 1.0;
				} else if (k7 < n) {
					f = n + 0.0;
				} else {
					r = 0;
				}

				double g = 999.0;
				double h = 999.0;
				double i22 = 999.0;
				double j23 = end.x - start.x;
				double k24 = end.y - start.y;
				double l25 = end.z - start.z;
				if (var40) {
					g = (d - start.x) / j23;
				}

				if (q != 0) {
					h = (e - start.y) / k24;
				}

				if (r != 0) {
					i22 = (f - start.z) / l25;
				}

				int s = 0;
				byte var43;
				if (g < h && g < i22) {
					if (i5 > l8) {
						var43 = 4;
					} else {
						var43 = 5;
					}

					start.x = d;
					start.y += k24 * g;
					start.z += l25 * g;
				} else if (h < i22) {
					if (j6 > m) {
						var43 = 0;
					} else {
						var43 = 1;
					}

					start.x += j23 * h;
					start.y = e;
					start.z += l25 * h;
				} else {
					if (k7 > n) {
						var43 = 2;
					} else {
						var43 = 3;
					}

					start.x += j23 * i22;
					start.y += k24 * i22;
					start.z = f;
				}

				Vec3d vec3d = Vec3d.createCached(start.x, start.y, start.z);
				l8 = (int)(vec3d.x = MathHelper.floor(start.x));
				if (var43 == 5) {
					l8--;
					vec3d.x++;
				}

				m = (int)(vec3d.y = MathHelper.floor(start.y));
				if (var43 == 1) {
					m--;
					vec3d.y++;
				}

				n = (int)(vec3d.z = MathHelper.floor(start.z));
				if (var43 == 3) {
					n--;
					vec3d.z++;
				}

				int t = this.getBlockId(l8, m, n);
				int u = this.getBlockMeta(l8, m, n);
				Block block30 = Block.BLOCKS[t];
				if ((!bl2 || block30 == null || block30.getCollisionShape(this, l8, m, n) != null) && t > 0 && block30.hasCollision(u, (boolean)bl)) {
					HitResult hitResult31 = block30.raycast(this, l8, m, n, start, end);
					if (hitResult31 != null) {
						return hitResult31;
					}
				}
			}

			return null;
		} else {
			return null;
		}
	}

	public void playSound(Entity source, String sound, float volume, float pitch) {
		for (int i = 0; i < this.eventListeners.size(); i++) {
			this.eventListeners.get(i).playSound(sound, source.x, source.y - source.standingEyeHeight, source.z, volume, pitch);
		}
	}

	public void playSound(double x, double y, double z, String sound, float volume, float pitch) {
		for (int i = 0; i < this.eventListeners.size(); i++) {
			this.eventListeners.get(i).playSound(sound, x, y, z, volume, pitch);
		}
	}

	public void playStreaming(String music, int x, int y, int z) {
		for (int i = 0; i < this.eventListeners.size(); i++) {
			this.eventListeners.get(i).playStreaming(music, x, y, z);
		}
	}

	public void addParticle(String particle, double x, double y, double z, double velocityX, double velocityY, double velocityZ) {
		for (int i = 0; i < this.eventListeners.size(); i++) {
			this.eventListeners.get(i).addParticle(particle, x, y, z, velocityX, velocityY, velocityZ);
		}
	}

	public boolean spawnGlobalEntity(Entity entity) {
		this.globalEntities.add(entity);
		return true;
	}

	public boolean spawnEntity(Entity entity) {
		int i = MathHelper.floor(entity.x / 16.0);
		int j = MathHelper.floor(entity.z / 16.0);
		int k = 0;
		if (entity instanceof PlayerEntity) {
			k = 1;
		}

		if (k == 0 && !this.hasChunk(i, j)) {
			return false;
		}

		if (entity instanceof PlayerEntity) {
			PlayerEntity playerEntity = (PlayerEntity)entity;
			this.players.add(playerEntity);
			this.updateSleepingPlayers();
		}

		this.getChunk(i, j).addEntity(entity);
		this.entities.add(entity);
		this.notifyEntityAdded(entity);
		return true;
	}

	protected void notifyEntityAdded(Entity entity) {
		for (int i = 0; i < this.eventListeners.size(); i++) {
			this.eventListeners.get(i).notifyEntityAdded(entity);
		}
	}

	protected void notifyEntityRemoved(Entity entity) {
		for (int i = 0; i < this.eventListeners.size(); i++) {
			this.eventListeners.get(i).notifyEntityRemoved(entity);
		}
	}

	public void remove(Entity entity) {
		if (entity.passenger != null) {
			entity.passenger.setVehicle(null);
		}

		if (entity.vehicle != null) {
			entity.setVehicle(null);
		}

		entity.markDead();
		if (entity instanceof PlayerEntity) {
			this.players.remove((PlayerEntity)entity);
			this.updateSleepingPlayers();
		}
	}

	@Environment(EnvType.SERVER)
	public void serverRemove(Entity entity) {
		entity.markDead();
		if (entity instanceof PlayerEntity) {
			this.players.remove((PlayerEntity)entity);
			this.updateSleepingPlayers();
		}

		int i = entity.chunkX;
		int j = entity.chunkZ;
		if (entity.isPersistent && this.hasChunk(i, j)) {
			this.getChunk(i, j).removeEntity(entity);
		}

		this.entities.remove(entity);
		this.notifyEntityRemoved(entity);
	}

	public void addEventListener(GameEventListener eventListener) {
		this.eventListeners.add(eventListener);
	}

	@Environment(EnvType.CLIENT)
	public void removeEventListener(GameEventListener eventListener) {
		this.eventListeners.remove(eventListener);
	}

	public List<Box> getEntityCollisions(Entity entity, Box box) {
		this.tempCollisionBoxes.clear();
		int i = MathHelper.floor(box.minX);
		int j = MathHelper.floor(box.maxX + 1.0);
		int k = MathHelper.floor(box.minY);
		int l = MathHelper.floor(box.maxY + 1.0);
		int m = MathHelper.floor(box.minZ);
		int n = MathHelper.floor(box.maxZ + 1.0);

		for (int o = i; o < j; o++) {
			for (int p = m; p < n; p++) {
				if (this.isPosLoaded(o, 64, p)) {
					for (int q = k - 1; q < l; q++) {
						Block block = Block.BLOCKS[this.getBlockId(o, q, p)];
						if (block != null) {
							block.addIntersectingBoundingBox(this, o, q, p, box, this.tempCollisionBoxes);
						}
					}
				}
			}
		}

		double d = 0.25;
		List list = this.getEntities(entity, box.expand(d, d, d));

		for (int r = 0; r < list.size(); r++) {
			Box box16 = ((Entity)list.get(r)).getBoundingBox();
			if (box16 != null && box16.intersects(box)) {
				this.tempCollisionBoxes.add(box16);
			}

			box16 = entity.getCollisionAgainstShape((Entity)list.get(r));
			if (box16 != null && box16.intersects(box)) {
				this.tempCollisionBoxes.add(box16);
			}
		}

		return this.tempCollisionBoxes;
	}

	public int getAmbientDarkness(float partialTicks) {
		float f = this.getTime(partialTicks);
		float g = 1.0F - (MathHelper.cos(f * (float) Math.PI * 2.0F) * 2.0F + 0.5F);
		if (g < 0.0F) {
			g = 0.0F;
		}

		if (g > 1.0F) {
			g = 1.0F;
		}

		g = 1.0F - g;
		g = (float)(g * (1.0 - this.getRainGradient(partialTicks) * 5.0F / 16.0));
		g = (float)(g * (1.0 - this.getThunderGradient(partialTicks) * 5.0F / 16.0));
		g = 1.0F - g;
		return (int)(g * 11.0F);
	}

	@Environment(EnvType.CLIENT)
	public Vec3d getSkyColor(Entity entity, float partialTicks) {
		float f = this.getTime(partialTicks);
		float g = MathHelper.cos(f * (float) Math.PI * 2.0F) * 2.0F + 0.5F;
		if (g < 0.0F) {
			g = 0.0F;
		}

		if (g > 1.0F) {
			g = 1.0F;
		}

		int i5 = MathHelper.floor(entity.x);
		int j6 = MathHelper.floor(entity.z);
		float h = (float)this.getBiomeSource().getTemperature(i5, j6);
		int k8 = this.getBiomeSource().getBiome(i5, j6).getSkyColor(h);
		float i9 = (k8 >> 16 & 0xFF) / 255.0F;
		float j10 = (k8 >> 8 & 0xFF) / 255.0F;
		float k11 = (k8 & 0xFF) / 255.0F;
		i9 *= g;
		j10 *= g;
		k11 *= g;
		float l = this.getRainGradient(partialTicks);
		if (l > 0.0F) {
			float m = (i9 * 0.3F + j10 * 0.59F + k11 * 0.11F) * 0.6F;
			float o = 1.0F - l * 0.75F;
			i9 = i9 * o + m * (1.0F - o);
			j10 = j10 * o + m * (1.0F - o);
			k11 = k11 * o + m * (1.0F - o);
		}

		float n = this.getThunderGradient(partialTicks);
		if (n > 0.0F) {
			float p = (i9 * 0.3F + j10 * 0.59F + k11 * 0.11F) * 0.2F;
			float r = 1.0F - n * 0.75F;
			i9 = i9 * r + p * (1.0F - r);
			j10 = j10 * r + p * (1.0F - r);
			k11 = k11 * r + p * (1.0F - r);
		}

		if (this.lightningTicksLeft > 0) {
			float q = this.lightningTicksLeft - partialTicks;
			if (q > 1.0F) {
				q = 1.0F;
			}

			q *= 0.45F;
			i9 = i9 * (1.0F - q) + 0.8F * q;
			j10 = j10 * (1.0F - q) + 0.8F * q;
			k11 = k11 * (1.0F - q) + 1.0F * q;
		}

		return Vec3d.createCached(i9, j10, k11);
	}

	public float getTime(float partialTicks) {
		return this.dimension.getTimeOfDay(this.properties.getTime(), partialTicks);
	}

	@Environment(EnvType.CLIENT)
	public Vec3d getCloudColor(float partialTicks) {
		float f = this.getTime(partialTicks);
		float g = MathHelper.cos(f * (float) Math.PI * 2.0F) * 2.0F + 0.5F;
		if (g < 0.0F) {
			g = 0.0F;
		}

		if (g > 1.0F) {
			g = 1.0F;
		}

		float h = (float)(this.worldTimeMask >> 16 & 255L) / 255.0F;
		float i = (float)(this.worldTimeMask >> 8 & 255L) / 255.0F;
		float j = (float)(this.worldTimeMask & 255L) / 255.0F;
		float k = this.getRainGradient(partialTicks);
		if (k > 0.0F) {
			float l = (h * 0.3F + i * 0.59F + j * 0.11F) * 0.6F;
			float n = 1.0F - k * 0.95F;
			h = h * n + l * (1.0F - n);
			i = i * n + l * (1.0F - n);
			j = j * n + l * (1.0F - n);
		}

		h *= g * 0.9F + 0.1F;
		i *= g * 0.9F + 0.1F;
		j *= g * 0.85F + 0.15F;
		float m = this.getThunderGradient(partialTicks);
		if (m > 0.0F) {
			float o = (h * 0.3F + i * 0.59F + j * 0.11F) * 0.2F;
			float p = 1.0F - m * 0.95F;
			h = h * p + o * (1.0F - p);
			i = i * p + o * (1.0F - p);
			j = j * p + o * (1.0F - p);
		}

		return Vec3d.createCached(h, i, j);
	}

	@Environment(EnvType.CLIENT)
	public Vec3d getFogColor(float partialTicks) {
		float f = this.getTime(partialTicks);
		return this.dimension.getFogColor(f, partialTicks);
	}

	public int getTopSolidBlockY(int x, int z) {
		Chunk chunk = this.getChunkFromPos(x, z);
		int i = 127;
		x &= 15;
		z &= 15;

		while (i > 0) {
			int j = chunk.getBlockId(x, i, z);
			Material material = j == 0 ? Material.AIR : Block.BLOCKS[j].material;
			if (material.blocksMovement() || material.isFluid()) {
				return i + 1;
			}

			i--;
		}

		return -1;
	}

	@Environment(EnvType.CLIENT)
	public float calculateSkyLightIntensity(float partialTicks) {
		float f = this.getTime(partialTicks);
		float g = 1.0F - (MathHelper.cos(f * (float) Math.PI * 2.0F) * 2.0F + 0.75F);
		if (g < 0.0F) {
			g = 0.0F;
		}

		if (g > 1.0F) {
			g = 1.0F;
		}

		return g * g * 0.5F;
	}

	@Environment(EnvType.SERVER)
	public int getSpawnPositionValidityY(int x, int z) {
		Chunk chunk = this.getChunkFromPos(x, z);
		int i = 127;
		x &= 15;
		z &= 15;

		while (i > 0) {
			int j = chunk.getBlockId(x, i, z);
			if (j != 0 && Block.BLOCKS[j].material.blocksMovement()) {
				return i + 1;
			}

			i--;
		}

		return -1;
	}

	public void scheduleBlockUpdate(int x, int y, int z, int id, int tickRate) {
		BlockEvent blockEvent = new BlockEvent(x, y, z, id);
		int i = 8;
		if (this.instantBlockUpdateEnabled) {
			if (this.isRegionLoaded(blockEvent.x - i, blockEvent.y - i, blockEvent.z - i, blockEvent.x + i, blockEvent.y + i, blockEvent.z + i)) {
				int j = this.getBlockId(blockEvent.x, blockEvent.y, blockEvent.z);
				if (j == blockEvent.blockId && j > 0) {
					Block.BLOCKS[j].onTick(this, blockEvent.x, blockEvent.y, blockEvent.z, this.random);
				}
			}
		} else {
			if (this.isRegionLoaded(x - i, y - i, z - i, x + i, y + i, z + i)) {
				if (id > 0) {
					blockEvent.get(tickRate + this.properties.getTime());
				}

				if (!this.scheduledUpdateSet.contains(blockEvent)) {
					this.scheduledUpdateSet.add(blockEvent);
					this.scheduledUpdates.add(blockEvent);
				}
			}
		}
	}

	public void tickEntities() {
		for (int i = 0; i < this.globalEntities.size(); i++) {
			Entity entity3 = this.globalEntities.get(i);
			entity3.tick();
			if (entity3.dead) {
				this.globalEntities.remove(i--);
			}
		}

		this.entities.removeAll(this.entitiesToUnload);

		for (int var5 = 0; var5 < this.entitiesToUnload.size(); var5++) {
			Entity entity4 = this.entitiesToUnload.get(var5);
			int j = entity4.chunkX;
			int l = entity4.chunkZ;
			if (entity4.isPersistent && this.hasChunk(j, l)) {
				this.getChunk(j, l).removeEntity(entity4);
			}
		}

		for (int var6 = 0; var6 < this.entitiesToUnload.size(); var6++) {
			this.notifyEntityRemoved(this.entitiesToUnload.get(var6));
		}

		this.entitiesToUnload.clear();

		for (int var7 = 0; var7 < this.entities.size(); var7++) {
			Entity entity5 = this.entities.get(var7);
			if (entity5.vehicle != null) {
				if (!entity5.vehicle.dead && entity5.vehicle.passenger == entity5) {
					continue;
				}

				entity5.vehicle.passenger = null;
				entity5.vehicle = null;
			}

			if (!entity5.dead) {
				this.updateEntity(entity5);
			}

			if (entity5.dead) {
				int k = entity5.chunkX;
				int m = entity5.chunkZ;
				if (entity5.isPersistent && this.hasChunk(k, m)) {
					this.getChunk(k, m).removeEntity(entity5);
				}

				this.entities.remove(var7--);
				this.notifyEntityRemoved(entity5);
			}
		}

		this.processingDeferred = true;
		Iterator iterator2 = this.blockEntities.iterator();

		while (iterator2.hasNext()) {
			BlockEntity blockEntity6 = (BlockEntity)iterator2.next();
			if (!blockEntity6.isRemoved()) {
				blockEntity6.tick();
			}

			if (blockEntity6.isRemoved()) {
				iterator2.remove();
				Chunk chunk10 = this.getChunk(blockEntity6.x >> 4, blockEntity6.z >> 4);
				if (chunk10 != null) {
					chunk10.removeBlockEntityAt(blockEntity6.x & 15, blockEntity6.y, blockEntity6.z & 15);
				}
			}
		}

		this.processingDeferred = false;
		if (!this.blockEntityUpdateQueue.isEmpty()) {
			for (BlockEntity blockEntity11 : this.blockEntityUpdateQueue) {
				if (!blockEntity11.isRemoved()) {
					if (!this.blockEntities.contains(blockEntity11)) {
						this.blockEntities.add(blockEntity11);
					}

					Chunk chunk14 = this.getChunk(blockEntity11.x >> 4, blockEntity11.z >> 4);
					if (chunk14 != null) {
						chunk14.setBlockEntity(blockEntity11.x & 15, blockEntity11.y, blockEntity11.z & 15, blockEntity11);
					}

					this.blockUpdateEvent(blockEntity11.x, blockEntity11.y, blockEntity11.z);
				}
			}

			this.blockEntityUpdateQueue.clear();
		}
	}

	public void processBlockUpdates(Collection<BlockEntity> blockUpdates) {
		if (this.processingDeferred) {
			this.blockEntityUpdateQueue.addAll(blockUpdates);
		} else {
			this.blockEntities.addAll(blockUpdates);
		}
	}

	public void updateEntity(Entity entity) {
		this.updateEntity(entity, true);
	}

	public void updateEntity(Entity entity, boolean requireLoaded) {
		int i = MathHelper.floor(entity.x);
		int j = MathHelper.floor(entity.z);
		int k = 32;
		if (!requireLoaded || this.isRegionLoaded(i - k, 0, j - k, i + k, 128, j + k)) {
			entity.lastTickX = entity.x;
			entity.lastTickY = entity.y;
			entity.lastTickZ = entity.z;
			entity.prevYaw = entity.yaw;
			entity.prevPitch = entity.pitch;
			if (requireLoaded && entity.isPersistent) {
				if (entity.vehicle != null) {
					entity.tickRiding();
				} else {
					entity.tick();
				}
			}

			if (Double.isNaN(entity.x) || Double.isInfinite(entity.x)) {
				entity.x = entity.lastTickX;
			}

			if (Double.isNaN(entity.y) || Double.isInfinite(entity.y)) {
				entity.y = entity.lastTickY;
			}

			if (Double.isNaN(entity.z) || Double.isInfinite(entity.z)) {
				entity.z = entity.lastTickZ;
			}

			if (Double.isNaN(entity.pitch) || Double.isInfinite(entity.pitch)) {
				entity.pitch = entity.prevPitch;
			}

			if (Double.isNaN(entity.yaw) || Double.isInfinite(entity.yaw)) {
				entity.yaw = entity.prevYaw;
			}

			int l = MathHelper.floor(entity.x / 16.0);
			int m = MathHelper.floor(entity.y / 16.0);
			int n = MathHelper.floor(entity.z / 16.0);
			if (!entity.isPersistent || entity.chunkX != l || entity.chunkSlice != m || entity.chunkZ != n) {
				if (entity.isPersistent && this.hasChunk(entity.chunkX, entity.chunkZ)) {
					this.getChunk(entity.chunkX, entity.chunkZ).removeEntity(entity, entity.chunkSlice);
				}

				if (this.hasChunk(l, n)) {
					entity.isPersistent = true;
					this.getChunk(l, n).addEntity(entity);
				} else {
					entity.isPersistent = false;
				}
			}

			if (requireLoaded && entity.isPersistent && entity.passenger != null) {
				if (!entity.passenger.dead && entity.passenger.vehicle == entity) {
					this.updateEntity(entity.passenger);
				} else {
					entity.passenger.vehicle = null;
					entity.passenger = null;
				}
			}
		}
	}

	public boolean canSpawnEntity(Box box) {
		List list = this.getEntities(null, box);

		for (int i = 0; i < list.size(); i++) {
			Entity entity = (Entity)list.get(i);
			if (!entity.dead && entity.blocksSameBlockSpawning) {
				return false;
			}
		}

		return true;
	}

	@Environment(EnvType.SERVER)
	public boolean isAnyBlockInBox(Box box) {
		int i = MathHelper.floor(box.minX);
		int j = MathHelper.floor(box.maxX + 1.0);
		int k = MathHelper.floor(box.minY);
		int l = MathHelper.floor(box.maxY + 1.0);
		int m = MathHelper.floor(box.minZ);
		int n = MathHelper.floor(box.maxZ + 1.0);
		if (box.minX < 0.0) {
			i--;
		}

		if (box.minY < 0.0) {
			k--;
		}

		if (box.minZ < 0.0) {
			m--;
		}

		for (int o = i; o < j; o++) {
			for (int p = k; p < l; p++) {
				for (int q = m; q < n; q++) {
					Block block = Block.BLOCKS[this.getBlockId(o, p, q)];
					if (block != null) {
						return true;
					}
				}
			}
		}

		return false;
	}

	public boolean isBoxSubmergedInFluid(Box box) {
		int i = MathHelper.floor(box.minX);
		int j = MathHelper.floor(box.maxX + 1.0);
		int k = MathHelper.floor(box.minY);
		int l = MathHelper.floor(box.maxY + 1.0);
		int m = MathHelper.floor(box.minZ);
		int n = MathHelper.floor(box.maxZ + 1.0);
		if (box.minX < 0.0) {
			i--;
		}

		if (box.minY < 0.0) {
			k--;
		}

		if (box.minZ < 0.0) {
			m--;
		}

		for (int o = i; o < j; o++) {
			for (int p = k; p < l; p++) {
				for (int q = m; q < n; q++) {
					Block block = Block.BLOCKS[this.getBlockId(o, p, q)];
					if (block != null && block.material.isFluid()) {
						return true;
					}
				}
			}
		}

		return false;
	}

	public boolean isFireOrLavaInBox(Box box) {
		int i = MathHelper.floor(box.minX);
		int j = MathHelper.floor(box.maxX + 1.0);
		int k = MathHelper.floor(box.minY);
		int l = MathHelper.floor(box.maxY + 1.0);
		int m = MathHelper.floor(box.minZ);
		int n = MathHelper.floor(box.maxZ + 1.0);
		if (this.isRegionLoaded(i, k, m, j, l, n)) {
			for (int o = i; o < j; o++) {
				for (int p = k; p < l; p++) {
					for (int q = m; q < n; q++) {
						int r = this.getBlockId(o, p, q);
						if (r == Block.FIRE.id || r == Block.FLOWING_LAVA.id || r == Block.LAVA.id) {
							return true;
						}
					}
				}
			}
		}

		return false;
	}

	public boolean updateMovementInFluid(Box entityBoundingBox, Material fluidMaterial, Entity entity) {
		int i = MathHelper.floor(entityBoundingBox.minX);
		int j = MathHelper.floor(entityBoundingBox.maxX + 1.0);
		int k = MathHelper.floor(entityBoundingBox.minY);
		int l = MathHelper.floor(entityBoundingBox.maxY + 1.0);
		int m = MathHelper.floor(entityBoundingBox.minZ);
		int n = MathHelper.floor(entityBoundingBox.maxZ + 1.0);
		if (!this.isRegionLoaded(i, k, m, j, l, n)) {
			return false;
		}

		int o = 0;
		Vec3d vec3d = Vec3d.createCached(0.0, 0.0, 0.0);

		for (int p = i; p < j; p++) {
			for (int q = k; q < l; q++) {
				for (int r = m; r < n; r++) {
					Block block = Block.BLOCKS[this.getBlockId(p, q, r)];
					if (block != null && block.material == fluidMaterial) {
						double e = q + 1 - LiquidBlock.getFluidHeightFromMeta(this.getBlockMeta(p, q, r));
						if (l >= e) {
							o = 1;
							block.applyVelocity(this, p, q, r, entity, vec3d);
						}
					}
				}
			}
		}

		if (vec3d.length() > 0.0) {
			vec3d = vec3d.normalize();
			double d = 0.014;
			entity.velocityX = entity.velocityX + vec3d.x * d;
			entity.velocityY = entity.velocityY + vec3d.y * d;
			entity.velocityZ = entity.velocityZ + vec3d.z * d;
		}

		return (boolean)o;
	}

	public boolean isMaterialInBox(Box boundingBox, Material material) {
		int i = MathHelper.floor(boundingBox.minX);
		int j = MathHelper.floor(boundingBox.maxX + 1.0);
		int k = MathHelper.floor(boundingBox.minY);
		int l = MathHelper.floor(boundingBox.maxY + 1.0);
		int m = MathHelper.floor(boundingBox.minZ);
		int n = MathHelper.floor(boundingBox.maxZ + 1.0);

		for (int o = i; o < j; o++) {
			for (int p = k; p < l; p++) {
				for (int q = m; q < n; q++) {
					Block block = Block.BLOCKS[this.getBlockId(o, p, q)];
					if (block != null && block.material == material) {
						return true;
					}
				}
			}
		}

		return false;
	}

	public boolean isFluidInBox(Box boundingBox, Material fluid) {
		int i = MathHelper.floor(boundingBox.minX);
		int j = MathHelper.floor(boundingBox.maxX + 1.0);
		int k = MathHelper.floor(boundingBox.minY);
		int l = MathHelper.floor(boundingBox.maxY + 1.0);
		int m = MathHelper.floor(boundingBox.minZ);
		int n = MathHelper.floor(boundingBox.maxZ + 1.0);

		for (int o = i; o < j; o++) {
			for (int p = k; p < l; p++) {
				for (int q = m; q < n; q++) {
					Block block = Block.BLOCKS[this.getBlockId(o, p, q)];
					if (block != null && block.material == fluid) {
						int r = this.getBlockMeta(o, p, q);
						double d = p + 1;
						if (r < 8) {
							d = p + 1 - r / 8.0;
						}

						if (d >= boundingBox.minY) {
							return true;
						}
					}
				}
			}
		}

		return false;
	}

	public Explosion createExplosion(Entity source, double x, double y, double z, float power) {
		return this.createExplosion(source, x, y, z, power, false);
	}

	public Explosion createExplosion(Entity source, double x, double y, double z, float power, boolean fire) {
		Explosion explosion = new Explosion(this, source, x, y, z, power);
		explosion.fire = (boolean)fire;
		explosion.explode();
		explosion.playExplosionSound(true);
		return explosion;
	}

	public float getVisibilityRatio(Vec3d vec, Box box) {
		double d = 1.0 / ((box.maxX - box.minX) * 2.0 + 1.0);
		double e = 1.0 / ((box.maxY - box.minY) * 2.0 + 1.0);
		double f5 = 1.0 / ((box.maxZ - box.minZ) * 2.0 + 1.0);
		int i6 = 0;
		int j = 0;

		for (float f8 = 0.0F; f8 <= 1.0F; f8 = (float)(f8 + d)) {
			for (float g9 = 0.0F; g9 <= 1.0F; g9 = (float)(g9 + e)) {
				for (float h10 = 0.0F; h10 <= 1.0F; h10 = (float)(h10 + f5)) {
					double g11 = box.minX + (box.maxX - box.minX) * f8;
					double h12 = box.minY + (box.maxY - box.minY) * g9;
					double i13 = box.minZ + (box.maxZ - box.minZ) * h10;
					if (this.raycast(Vec3d.createCached(g11, h12, i13), vec) == null) {
						i6++;
					}

					j++;
				}
			}
		}

		return (float)i6 / j;
	}

	public void extinguishFire(PlayerEntity player, int x, int y, int z, int direction) {
		if (direction == 0) {
			y--;
		}

		if (direction == 1) {
			y++;
		}

		if (direction == 2) {
			z--;
		}

		if (direction == 3) {
			z++;
		}

		if (direction == 4) {
			x--;
		}

		if (direction == 5) {
			x++;
		}

		if (this.getBlockId(x, y, z) == Block.FIRE.id) {
			this.worldEvent(player, 1004, x, y, z, 0);
			this.setBlock(x, y, z, 0);
		}
	}

	@Environment(EnvType.CLIENT)
	public <T extends Entity> T getPlayerForProxy(Class<? extends T> playerClass) {
		return null;
	}

	@Environment(EnvType.CLIENT)
	public String getEntityCount() {
		return "All: " + this.entities.size();
	}

	@Environment(EnvType.CLIENT)
	public String getDebugInfo() {
		return this.chunkSource.getDebugInfo();
	}

	@Override
	public BlockEntity getBlockEntity(int x, int y, int z) {
		Chunk chunk = this.getChunk(x >> 4, z >> 4);
		return chunk != null ? chunk.getBlockEntity(x & 15, y, z & 15) : null;
	}

	public void setBlockEntity(int x, int y, int z, BlockEntity blockEntity) {
		if (!blockEntity.isRemoved()) {
			if (this.processingDeferred) {
				blockEntity.x = x;
				blockEntity.y = y;
				blockEntity.z = z;
				this.blockEntityUpdateQueue.add(blockEntity);
			} else {
				this.blockEntities.add(blockEntity);
				Chunk chunk = this.getChunk(x >> 4, z >> 4);
				if (chunk != null) {
					chunk.setBlockEntity(x & 15, y, z & 15, blockEntity);
				}
			}
		}
	}

	public void removeBlockEntity(int x, int y, int z) {
		BlockEntity blockEntity = this.getBlockEntity(x, y, z);
		if (blockEntity != null && this.processingDeferred) {
			blockEntity.markRemoved();
		} else {
			if (blockEntity != null) {
				this.blockEntities.remove(blockEntity);
			}

			Chunk chunk = this.getChunk(x >> 4, z >> 4);
			if (chunk != null) {
				chunk.removeBlockEntityAt(x & 15, y, z & 15);
			}
		}
	}

	@Override
	public boolean isOpaque(int x, int y, int z) {
		Block block = Block.BLOCKS[this.getBlockId(x, y, z)];
		return block == null ? false : block.isOpaque();
	}

	@Override
	public boolean shouldSuffocate(int x, int y, int z) {
		Block block = Block.BLOCKS[this.getBlockId(x, y, z)];
		return block == null ? false : block.material.suffocates() && block.isFullCube();
	}

	@Environment(EnvType.CLIENT)
	public void savingProgress(LoadingDisplay display) {
		this.saveWithLoadingDisplay(true, display);
	}

	public boolean doLightingUpdates() {
		if (this.lightingUpdateCount >= 50) {
			return false;
		}

		this.lightingUpdateCount++;

		try {
			int i = 500;

			while (this.lightingQueue.size() > 0) {
				if (--i <= 0) {
					return true;
				}

				this.lightingQueue.remove(this.lightingQueue.size() - 1).updateLight(this);
			}

			return false;
		} finally {
			this.lightingUpdateCount--;
		}
	}

	public void queueLightUpdate(LightType type, int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
		this.queueLightUpdate(type, minX, minY, minZ, maxX, maxY, maxZ, true);
	}

	public void queueLightUpdate(LightType type, int minX, int minY, int minZ, int maxX, int maxY, int maxZ, boolean bl) {
		if (!this.dimension.hasCeiling || type != LightType.SKY) {
			lightingQueueCount++;

			try {
				if (lightingQueueCount != 50) {
					int i = (maxX + minX) / 2;
					int k = (maxZ + minZ) / 2;
					if (this.isPosLoaded(i, 64, k)) {
						if (!this.getChunkFromPos(i, k).isEmpty()) {
							int m = this.lightingQueue.size();
							if (bl) {
								int o = 5;
								if (o > m) {
									o = m;
								}

								for (int r = 0; r < o; r++) {
									LightUpdate lightUpdate = this.lightingQueue.get(this.lightingQueue.size() - r - 1);
									if (lightUpdate.lightType == type && lightUpdate.expand(minX, minY, minZ, maxX, maxY, maxZ)) {
										return;
									}
								}
							}

							this.lightingQueue.add(new LightUpdate(type, minX, minY, minZ, maxX, maxY, maxZ));
							int p = 1000000;
							if (this.lightingQueue.size() > 1000000) {
								System.out.println("More than " + p + " updates, aborting lighting updates");
								this.lightingQueue.clear();
							}
						}
					}
				}
			} finally {
				lightingQueueCount--;
			}
		}
	}

	public void updateSkyBrightness() {
		int i = this.getAmbientDarkness(1.0F);
		if (i != this.ambientDarkness) {
			this.ambientDarkness = i;
		}
	}

	public void allowSpawning(boolean allowMonsterSpawning, boolean allowMobSpawning) {
		this.allowMonsterSpawning = (boolean)allowMonsterSpawning;
		this.allowMobSpawning = (boolean)allowMobSpawning;
	}

	public void tick() {
		this.updateWeatherCycles();
		if (this.canSkipNight()) {
			int i = 0;
			if (this.allowMonsterSpawning && this.difficulty >= 1) {
				i = NaturalSpawner.spawnMonstersAndWakePlayers(this, this.players);
			}

			if (i == 0) {
				long l = this.properties.getTime() + 24000L;
				this.properties.setTime(l - l % 24000L);
				this.afterSkipNight();
			}
		}

		NaturalSpawner.tick(this, this.allowMonsterSpawning, this.allowMobSpawning);
		this.chunkSource.tick();
		int j = this.getAmbientDarkness(1.0F);
		if (j != this.ambientDarkness) {
			this.ambientDarkness = j;

			for (int k = 0; k < this.eventListeners.size(); k++) {
				this.eventListeners.get(k).notifyAmbientDarknessChanged();
			}
		}

		long m = this.properties.getTime() + 1L;
		if (m % this.saveInterval == 0L) {
			this.saveWithLoadingDisplay(false, null);
		}

		this.properties.setTime(m);
		this.processScheduledTicks(false);
		this.manageChunkUpdatesAndEvents();
	}

	private void prepareWeather() {
		if (this.properties.getRaining()) {
			this.rainGradient = 1.0F;
			if (this.properties.getThundering()) {
				this.thunderGradient = 1.0F;
			}
		}
	}

	protected void updateWeatherCycles() {
		if (!this.dimension.hasCeiling) {
			if (this.ticksSinceLightning > 0) {
				this.ticksSinceLightning--;
			}

			int i = this.properties.getThunderTime();
			if (i <= 0) {
				if (this.properties.getThundering()) {
					this.properties.setThunderTime(this.random.nextInt(12000) + 3600);
				} else {
					this.properties.setThunderTime(this.random.nextInt(168000) + 12000);
				}
			} else {
				this.properties.setThunderTime(--i);
				if (i <= 0) {
					this.properties.setThundering(!this.properties.getThundering());
				}
			}

			int j = this.properties.getRainTime();
			if (j <= 0) {
				if (this.properties.getRaining()) {
					this.properties.setRainTime(this.random.nextInt(12000) + 12000);
				} else {
					this.properties.setRainTime(this.random.nextInt(168000) + 12000);
				}
			} else {
				this.properties.setRainTime(--j);
				if (j <= 0) {
					this.properties.setRaining(!this.properties.getRaining());
				}
			}

			this.rainGradientPrev = this.rainGradient;
			if (this.properties.getRaining()) {
				this.rainGradient = (float)(this.rainGradient + 0.01);
			} else {
				this.rainGradient = (float)(this.rainGradient - 0.01);
			}

			if (this.rainGradient < 0.0F) {
				this.rainGradient = 0.0F;
			}

			if (this.rainGradient > 1.0F) {
				this.rainGradient = 1.0F;
			}

			this.thunderGradientPrev = this.thunderGradient;
			if (this.properties.getThundering()) {
				this.thunderGradient = (float)(this.thunderGradient + 0.01);
			} else {
				this.thunderGradient = (float)(this.thunderGradient - 0.01);
			}

			if (this.thunderGradient < 0.0F) {
				this.thunderGradient = 0.0F;
			}

			if (this.thunderGradient > 1.0F) {
				this.thunderGradient = 1.0F;
			}
		}
	}

	private void clearWeather() {
		this.properties.setRainTime(0);
		this.properties.setRaining(false);
		this.properties.setThunderTime(0);
		this.properties.setThundering(false);
	}

	protected void manageChunkUpdatesAndEvents() {
		this.activeChunks.clear();

		for (int i = 0; i < this.players.size(); i++) {
			PlayerEntity playerEntity3 = this.players.get(i);
			int j = MathHelper.floor(playerEntity3.x / 16.0);
			int l = MathHelper.floor(playerEntity3.z / 16.0);
			int n = 9;

			for (int o = -n; o <= n; o++) {
				for (int t = -n; t <= n; t++) {
					this.activeChunks.add(new ChunkPos(o + j, t + l));
				}
			}
		}

		if (this.ambientSoundCounter > 0) {
			this.ambientSoundCounter--;
		}

		for (ChunkPos chunkPos : this.activeChunks) {
			int k = chunkPos.x * 16;
			int m = chunkPos.z * 16;
			Chunk chunk = this.getChunk(chunkPos.x, chunkPos.z);
			if (this.ambientSoundCounter == 0) {
				this.lcgBlockSeed = this.lcgBlockSeed * 3 + 1013904223;
				int p = this.lcgBlockSeed >> 2;
				int u = p & 15;
				int y = p >> 8 & 15;
				int c = p >> 16 & 127;
				int g = chunk.getBlockId(u, c, y);
				u += k;
				y += m;
				if (g == 0 && this.getBrightness(u, c, y) <= this.random.nextInt(8) && this.getBrightness(LightType.SKY, u, c, y) <= 0) {
					PlayerEntity playerEntity32 = this.getClosestPlayer(u + 0.5, c + 0.5, y + 0.5, 8.0);
					if (playerEntity32 != null && playerEntity32.getSquaredDistance(u + 0.5, c + 0.5, y + 0.5) > 4.0) {
						this.playSound(u + 0.5, c + 0.5, y + 0.5, "ambient.cave.cave", 0.7F, 0.8F + this.random.nextFloat() * 0.2F);
						this.ambientSoundCounter = this.random.nextInt(12000) + 6000;
					}
				}
			}

			if (this.random.nextInt(100000) == 0 && this.isRaining() && this.isThundering()) {
				this.lcgBlockSeed = this.lcgBlockSeed * 3 + 1013904223;
				int q = this.lcgBlockSeed >> 2;
				int v = k + (q & 15);
				int z = m + (q >> 8 & 15);
				int d = this.getTopSolidBlockY(v, z);
				if (this.isRaining(v, d, z)) {
					this.spawnGlobalEntity(new LightningEntity(this, v, d, z));
					this.ticksSinceLightning = 2;
				}
			}

			if (this.random.nextInt(16) == 0) {
				this.lcgBlockSeed = this.lcgBlockSeed * 3 + 1013904223;
				int r = this.lcgBlockSeed >> 2;
				int w = r & 15;
				int a = r >> 8 & 15;
				int e = this.getTopSolidBlockY(w + k, a + m);
				if (this.getBiomeSource().getBiome(w + k, a + m).canSnow() && e >= 0 && e < 128 && chunk.getLight(LightType.BLOCK, w, e, a) < 10) {
					int h = chunk.getBlockId(w, e - 1, a);
					int ij = chunk.getBlockId(w, e, a);
					if (this.isRaining()
						&& ij == 0
						&& Block.SNOW.canPlaceAt(this, w + k, e, a + m)
						&& h != 0
						&& h != Block.ICE.id
						&& Block.BLOCKS[h].material.blocksMovement()) {
						this.setBlock(w + k, e, a + m, Block.SNOW.id);
					}

					if (h == Block.WATER.id && chunk.getBlockMeta(w, e - 1, a) == 0) {
						this.setBlock(w + k, e - 1, a + m, Block.ICE.id);
					}
				}
			}

			for (int s = 0; s < 80; s++) {
				this.lcgBlockSeed = this.lcgBlockSeed * 3 + 1013904223;
				int x = this.lcgBlockSeed >> 2;
				int b = x & 15;
				int f = x >> 8 & 15;
				int ii = x >> 16 & 127;
				int ik = chunk.blocks[b << 11 | f << 7 | ii] & 255;
				if (Block.BLOCKS_RANDOM_TICK[ik]) {
					Block.BLOCKS[ik].onTick(this, b + k, ii, f + m, this.random);
				}
			}
		}
	}

	public boolean processScheduledTicks(boolean flush) {
		int i = this.scheduledUpdates.size();
		if (i != this.scheduledUpdateSet.size()) {
			throw new IllegalStateException("TickNextTick list out of synch");
		}

		if (i > 1000) {
			i = 1000;
		}

		for (int j = 0; j < i; j++) {
			BlockEvent blockEvent = this.scheduledUpdates.first();
			if (!flush && blockEvent.ticks > this.properties.getTime()) {
				break;
			}

			this.scheduledUpdates.remove(blockEvent);
			this.scheduledUpdateSet.remove(blockEvent);
			int k = 8;
			if (this.isRegionLoaded(blockEvent.x - k, blockEvent.y - k, blockEvent.z - k, blockEvent.x + k, blockEvent.y + k, blockEvent.z + k)) {
				int l = this.getBlockId(blockEvent.x, blockEvent.y, blockEvent.z);
				if (l == blockEvent.blockId && l > 0) {
					Block.BLOCKS[l].onTick(this, blockEvent.x, blockEvent.y, blockEvent.z, this.random);
				}
			}
		}

		return this.scheduledUpdates.size() != 0;
	}

	@Environment(EnvType.CLIENT)
	public void displayTick(int x, int y, int z) {
		int i = 16;
		Random random = new Random();

		for (int j = 0; j < 1000; j++) {
			int k = x + this.random.nextInt(i) - this.random.nextInt(i);
			int l = y + this.random.nextInt(i) - this.random.nextInt(i);
			int m = z + this.random.nextInt(i) - this.random.nextInt(i);
			int n = this.getBlockId(k, l, m);
			if (n > 0) {
				Block.BLOCKS[n].randomDisplayTick(this, k, l, m, random);
			}
		}
	}

	public List<Entity> getEntities(Entity entity, Box box) {
		this.tempEntityList.clear();
		int i = MathHelper.floor((box.minX - 2.0) / 16.0);
		int j = MathHelper.floor((box.maxX + 2.0) / 16.0);
		int k = MathHelper.floor((box.minZ - 2.0) / 16.0);
		int l = MathHelper.floor((box.maxZ + 2.0) / 16.0);

		for (int m = i; m <= j; m++) {
			for (int n = k; n <= l; n++) {
				if (this.hasChunk(m, n)) {
					this.getChunk(m, n).collectOtherEntities(entity, box, this.tempEntityList);
				}
			}
		}

		return this.tempEntityList;
	}

	public <T extends Entity> List<T> collectEntitiesByClass(Class<? extends T> entityClass, Box box) {
		int i = MathHelper.floor((box.minX - 2.0) / 16.0);
		int j = MathHelper.floor((box.maxX + 2.0) / 16.0);
		int k = MathHelper.floor((box.minZ - 2.0) / 16.0);
		int l = MathHelper.floor((box.maxZ + 2.0) / 16.0);
		ArrayList arrayList = new ArrayList();

		for (int m = i; m <= j; m++) {
			for (int n = k; n <= l; n++) {
				if (this.hasChunk(m, n)) {
					this.getChunk(m, n).collectEntitiesByClass(entityClass, box, arrayList);
				}
			}
		}

		return arrayList;
	}

	@Environment(EnvType.CLIENT)
	public List<Entity> getEntities() {
		return this.entities;
	}

	public void updateBlockEntity(int x, int y, int z, BlockEntity blockEntity) {
		if (this.isPosLoaded(x, y, z)) {
			this.getChunkFromPos(x, z).markDirty();
		}

		for (int i = 0; i < this.eventListeners.size(); i++) {
			this.eventListeners.get(i).updateBlockEntity(x, y, z, blockEntity);
		}
	}

	public int countEntities(Class<?> entityClass) {
		int i = 0;

		for (int j = 0; j < this.entities.size(); j++) {
			Entity entity = this.entities.get(j);
			if (entityClass.isAssignableFrom(entity.getClass())) {
				i++;
			}
		}

		return i;
	}

	public void addEntities(List<Entity> entities) {
		this.entities.addAll(entities);

		for (int i = 0; i < entities.size(); i++) {
			this.notifyEntityAdded((Entity)entities.get(i));
		}
	}

	public void unloadEntities(List<Entity> entities) {
		this.entitiesToUnload.addAll(entities);
	}

	@Environment(EnvType.CLIENT)
	public void tickChunks() {
		while (this.chunkSource.tick()) {
		}
	}

	public boolean canPlace(int blockId, int x, int y, int z, boolean fallingBlock, int side) {
		int i = this.getBlockId(x, y, z);
		Block block8 = Block.BLOCKS[i];
		Block block9 = Block.BLOCKS[blockId];
		Box box = block9.getCollisionShape(this, x, y, z);
		if (fallingBlock) {
			box = null;
		}

		if (box != null && !this.canSpawnEntity(box)) {
			return false;
		}

		if (block8 == Block.FLOWING_WATER
			|| block8 == Block.WATER
			|| block8 == Block.FLOWING_LAVA
			|| block8 == Block.LAVA
			|| block8 == Block.FIRE
			|| block8 == Block.SNOW) {
			block8 = null;
		}

		return blockId > 0 && block8 == null && block9.canPlaceAt(this, x, y, z, side);
	}

	public Path findPath(Entity entity, Entity target, float range) {
		int i = MathHelper.floor(entity.x);
		int j = MathHelper.floor(entity.y);
		int k = MathHelper.floor(entity.z);
		int l = (int)(range + 16.0F);
		int m = i - l;
		int n = j - l;
		int o = k - l;
		int p = i + l;
		int q = j + l;
		int r = k + l;
		WorldRegion worldRegion = new WorldRegion(this, m, n, o, p, q, r);
		return new PathNodeNavigator(worldRegion).findPath(entity, target, range);
	}

	public Path findPath(Entity entity, int x, int y, int z, float range) {
		int i = MathHelper.floor(entity.x);
		int j = MathHelper.floor(entity.y);
		int k = MathHelper.floor(entity.z);
		int l = (int)(range + 8.0F);
		int m = i - l;
		int n = j - l;
		int o = k - l;
		int p = i + l;
		int q = j + l;
		int r = k + l;
		WorldRegion worldRegion = new WorldRegion(this, m, n, o, p, q, r);
		return new PathNodeNavigator(worldRegion).findPath(entity, x, y, z, range);
	}

	public boolean isStrongPoweringSide(int x, int y, int z, int side) {
		int i = this.getBlockId(x, y, z);
		return i == 0 ? false : Block.BLOCKS[i].isStrongPoweringSide(this, x, y, z, side);
	}

	public boolean isStrongPowered(int x, int y, int z) {
		if (this.isStrongPoweringSide(x, y - 1, z, 0)) {
			return true;
		} else if (this.isStrongPoweringSide(x, y + 1, z, 1)) {
			return true;
		} else if (this.isStrongPoweringSide(x, y, z - 1, 2)) {
			return true;
		} else if (this.isStrongPoweringSide(x, y, z + 1, 3)) {
			return true;
		} else {
			return this.isStrongPoweringSide(x - 1, y, z, 4) ? true : this.isStrongPoweringSide(x + 1, y, z, 5);
		}
	}

	public boolean isPoweringSide(int x, int y, int z, int side) {
		if (this.shouldSuffocate(x, y, z)) {
			return this.isStrongPowered(x, y, z);
		}

		int i = this.getBlockId(x, y, z);
		return i == 0 ? false : Block.BLOCKS[i].isPoweringSide(this, x, y, z, side);
	}

	public boolean isPowered(int x, int y, int z) {
		if (this.isPoweringSide(x, y - 1, z, 0)) {
			return true;
		} else if (this.isPoweringSide(x, y + 1, z, 1)) {
			return true;
		} else if (this.isPoweringSide(x, y, z - 1, 2)) {
			return true;
		} else if (this.isPoweringSide(x, y, z + 1, 3)) {
			return true;
		} else {
			return this.isPoweringSide(x - 1, y, z, 4) ? true : this.isPoweringSide(x + 1, y, z, 5);
		}
	}

	public PlayerEntity getClosestPlayer(Entity entity, double range) {
		return this.getClosestPlayer(entity.x, entity.y, entity.z, range);
	}

	public PlayerEntity getClosestPlayer(double x, double y, double z, double range) {
		double d = -1.0;
		Object object = null;

		for (int i = 0; i < this.players.size(); i++) {
			PlayerEntity playerEntity9 = this.players.get(i);
			double e = playerEntity9.getSquaredDistance(x, y, z);
			if ((range < 0.0 || e < range * range) && (d == -1.0 || e < d)) {
				d = e;
				object = playerEntity9;
			}
		}

		return (PlayerEntity)object;
	}

	public PlayerEntity getPlayer(String name) {
		for (int i = 0; i < this.players.size(); i++) {
			if (name.equals(this.players.get(i).name)) {
				return this.players.get(i);
			}
		}

		return null;
	}

	@Environment(EnvType.CLIENT)
	public void handleChunkDataUpdate(int x, int y, int z, int sizeX, int sizeY, int sizeZ, byte[] chunkData) {
		int i = x >> 4;
		int j = z >> 4;
		int k = x + sizeX - 1 >> 4;
		int l = z + sizeZ - 1 >> 4;
		int m = 0;
		int n = y;
		int o = y + sizeY;
		if (n < 0) {
			n = 0;
		}

		if (o > 128) {
			o = 128;
		}

		for (int p = i; p <= k; p++) {
			int q = x - p * 16;
			int r = x + sizeX - p * 16;
			if (q < 0) {
				q = 0;
			}

			if (r > 16) {
				r = 16;
			}

			for (int s = j; s <= l; s++) {
				int t = z - s * 16;
				int u = z + sizeZ - s * 16;
				if (t < 0) {
					t = 0;
				}

				if (u > 16) {
					u = 16;
				}

				m = this.getChunk(p, s).loadFromPacket(chunkData, q, n, t, r, o, u, m);
				this.setBlocksDirty(p * 16 + q, n, s * 16 + t, p * 16 + r, o, s * 16 + u);
			}
		}
	}

	@Environment(EnvType.CLIENT)
	public void disconnect() {
	}

	@Environment(EnvType.SERVER)
	public byte[] getChunkData(int x, int y, int z, int sizeX, int sizeY, int sizeZ) {
		byte[] bs = new byte[sizeX * sizeY * sizeZ * 5 / 2];
		int i = x >> 4;
		int j = z >> 4;
		int k = x + sizeX - 1 >> 4;
		int l = z + sizeZ - 1 >> 4;
		int m = 0;
		int n = y;
		int o = y + sizeY;
		if (n < 0) {
			n = 0;
		}

		if (o > 128) {
			o = 128;
		}

		for (int p = i; p <= k; p++) {
			int q = x - p * 16;
			int r = x + sizeX - p * 16;
			if (q < 0) {
				q = 0;
			}

			if (r > 16) {
				r = 16;
			}

			for (int s = j; s <= l; s++) {
				int t = z - s * 16;
				int u = z + sizeZ - s * 16;
				if (t < 0) {
					t = 0;
				}

				if (u > 16) {
					u = 16;
				}

				m = this.getChunk(p, s).toPacket(bs, q, n, t, r, o, u, m);
			}
		}

		return bs;
	}

	public void checkSessionLock() {
		this.storage.checkSessionLock();
	}

	public void setTime(long time) {
		this.properties.setTime(time);
	}

	@Environment(EnvType.SERVER)
	public void synchronizeTimeAndUpdates(long time) {
		long l = time - this.properties.getTime();

		for (BlockEvent blockEvent : this.scheduledUpdateSet) {
			blockEvent.ticks += l;
		}

		this.setTime(time);
	}

	public long getSeed() {
		return this.properties.getSeed();
	}

	public long getTime() {
		return this.properties.getTime();
	}

	public Vec3i getSpawnPos() {
		return new Vec3i(this.properties.getSpawnX(), this.properties.getSpawnY(), this.properties.getSpawnZ());
	}

	@Environment(EnvType.CLIENT)
	public void setSpawnPos(Vec3i pos) {
		this.properties.setSpawn(pos.x, pos.y, pos.z);
	}

	@Environment(EnvType.CLIENT)
	public void loadChunksNearEntity(Entity entity) {
		int i = MathHelper.floor(entity.x / 16.0);
		int j = MathHelper.floor(entity.z / 16.0);
		int k = 2;

		for (int l = i - k; l <= i + k; l++) {
			for (int m = j - k; m <= j + k; m++) {
				this.getChunk(l, m);
			}
		}

		if (!this.entities.contains(entity)) {
			this.entities.add(entity);
		}
	}

	public boolean canInteract(PlayerEntity player, int x, int y, int z) {
		return true;
	}

	public void broadcastEntityEvent(Entity entity, byte event) {
	}

	@Environment(EnvType.CLIENT)
	public void updateEntityLists() {
		this.entities.removeAll(this.entitiesToUnload);

		for (int i = 0; i < this.entitiesToUnload.size(); i++) {
			Entity entity2 = this.entitiesToUnload.get(i);
			int j = entity2.chunkX;
			int l = entity2.chunkZ;
			if (entity2.isPersistent && this.hasChunk(j, l)) {
				this.getChunk(j, l).removeEntity(entity2);
			}
		}

		for (int var5 = 0; var5 < this.entitiesToUnload.size(); var5++) {
			this.notifyEntityRemoved(this.entitiesToUnload.get(var5));
		}

		this.entitiesToUnload.clear();

		for (int var6 = 0; var6 < this.entities.size(); var6++) {
			Entity entity3 = this.entities.get(var6);
			if (entity3.vehicle != null) {
				if (!entity3.vehicle.dead && entity3.vehicle.passenger == entity3) {
					continue;
				}

				entity3.vehicle.passenger = null;
				entity3.vehicle = null;
			}

			if (entity3.dead) {
				int k = entity3.chunkX;
				int m = entity3.chunkZ;
				if (entity3.isPersistent && this.hasChunk(k, m)) {
					this.getChunk(k, m).removeEntity(entity3);
				}

				this.entities.remove(var6--);
				this.notifyEntityRemoved(entity3);
			}
		}
	}

	public ChunkSource getChunkSource() {
		return this.chunkSource;
	}

	public void playNoteBlockActionAt(int x, int y, int z, int soundType, int pitch) {
		int i = this.getBlockId(x, y, z);
		if (i > 0) {
			Block.BLOCKS[i].onBlockAction(this, x, y, z, soundType, pitch);
		}
	}

	@Environment(EnvType.SERVER)
	public WorldStorage getWorldStorage() {
		return this.storage;
	}

	public WorldProperties getProperties() {
		return this.properties;
	}

	public void updateSleepingPlayers() {
		this.allPlayersSleeping = !this.players.isEmpty();

		for (PlayerEntity playerEntity : this.players) {
			if (!playerEntity.isSleeping()) {
				this.allPlayersSleeping = false;
				break;
			}
		}
	}

	protected void afterSkipNight() {
		this.allPlayersSleeping = false;

		for (PlayerEntity playerEntity : this.players) {
			if (playerEntity.isSleeping()) {
				playerEntity.wakeUp(false, false, true);
			}
		}

		this.clearWeather();
	}

	public boolean canSkipNight() {
		if (this.allPlayersSleeping && !this.isRemote) {
			for (PlayerEntity playerEntity : this.players) {
				if (!playerEntity.isFullyAsleep()) {
					return false;
				}
			}

			return true;
		} else {
			return false;
		}
	}

	public float getThunderGradient(float delta) {
		return (this.thunderGradientPrev + (this.thunderGradient - this.thunderGradientPrev) * delta) * this.getRainGradient(delta);
	}

	public float getRainGradient(float delta) {
		return this.rainGradientPrev + (this.rainGradient - this.rainGradientPrev) * delta;
	}

	@Environment(EnvType.CLIENT)
	public void setRainGradient(float rainGradient) {
		this.rainGradientPrev = rainGradient;
		this.rainGradient = rainGradient;
	}

	public boolean isThundering() {
		return this.getThunderGradient(1.0F) > 0.9;
	}

	public boolean isRaining() {
		return this.getRainGradient(1.0F) > 0.2;
	}

	public boolean isRaining(int x, int y, int z) {
		if (!this.isRaining()) {
			return false;
		}

		if (!this.hasSkyLight(x, y, z)) {
			return false;
		}

		if (this.getTopSolidBlockY(x, z) > y) {
			return false;
		}

		Biome biome = this.getBiomeSource().getBiome(x, z);
		return biome.canSnow() ? false : biome.canRain();
	}

	public void setState(String id, PersistentState state) {
		this.persistentStateManager.set(id, state);
	}

	public <T extends PersistentState> T getOrCreateState(Class<T> stateClass, String id) {
		return this.persistentStateManager.getOrCreate(stateClass, id);
	}

	public int getIdCount(String id) {
		return this.persistentStateManager.getIdCount(id);
	}

	public void worldEvent(int event, int x, int y, int z, int data) {
		this.worldEvent(null, event, x, y, z, data);
	}

	public void worldEvent(PlayerEntity player, int event, int x, int y, int z, int data) {
		for (int i = 0; i < this.eventListeners.size(); i++) {
			this.eventListeners.get(i).worldEvent(player, event, x, y, z, data);
		}
	}
}
