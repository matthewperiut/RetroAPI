package net.minecraft.block;

import com.periut.retroapi.register.block.RetroBlockAccess;
import java.util.ArrayList;
import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.entity.SignBlockEntity;
import net.minecraft.block.material.Material;
import net.minecraft.client.resource.language.I18n;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.LeavesBlockItem;
import net.minecraft.item.LogBlockItem;
import net.minecraft.item.PistonBlockItem;
import net.minecraft.item.SaplingBlockItem;
import net.minecraft.item.SlabBlockItem;
import net.minecraft.item.WoolBlockItem;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.stat.Stats;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.ornithemc.osl.blocks.impl.block.BlockExtensionImpl;

/**
 * <p>Interface {@link com.periut.retroapi.register.block.RetroBlockAccess} injected by mod retroapi</p>
 */
public class Block implements BlockExtensionImpl, net.ornithemc.osl.blockstates.impl.block.BlockExtensionImpl, RetroBlockAccess {
	public static final BlockSoundGroup DEFAULT_SOUND_GROUP = new BlockSoundGroup("stone", 1.0F, 1.0F);
	public static final BlockSoundGroup WOOD_SOUND_GROUP = new BlockSoundGroup("wood", 1.0F, 1.0F);
	public static final BlockSoundGroup GRAVEL_SOUND_GROUP = new BlockSoundGroup("gravel", 1.0F, 1.0F);
	public static final BlockSoundGroup DIRT_SOUND_GROUP = new BlockSoundGroup("grass", 1.0F, 1.0F);
	public static final BlockSoundGroup STONE_SOUND_GROUP = new BlockSoundGroup("stone", 1.0F, 1.0F);
	public static final BlockSoundGroup METAL_SOUND_GROUP = new BlockSoundGroup("stone", 1.0F, 1.5F);
	public static final BlockSoundGroup GLASS_SOUND_GROUP = new GlassSoundGroup("stone", 1.0F, 1.0F);
	public static final BlockSoundGroup WOOL_SOUND_GROUP = new BlockSoundGroup("cloth", 1.0F, 1.0F);
	public static final BlockSoundGroup SAND_SOUND_GROUP = new SandSoundGroup("sand", 1.0F, 1.0F);
	public static Block[] BLOCKS = new Block[256];
	public static boolean[] BLOCKS_RANDOM_TICK = new boolean[256];
	public static boolean[] BLOCKS_OPAQUE = new boolean[256];
	public static boolean[] BLOCKS_WITH_ENTITY = new boolean[256];
	public static int[] BLOCKS_LIGHT_OPACITY = new int[256];
	public static boolean[] BLOCKS_ALLOW_VISION = new boolean[256];
	public static int[] BLOCKS_LIGHT_LUMINANCE = new int[256];
	public static boolean[] BLOCKS_IGNORE_META_UPDATE = new boolean[256];
	public static final Block STONE = new StoneBlock(1, 1).setHardness(1.5F).setResistance(10.0F).setSoundGroup(STONE_SOUND_GROUP).setTranslationKey("stone");
	public static final GrassBlock GRASS_BLOCK = (GrassBlock)new GrassBlock(2).setHardness(0.6F).setSoundGroup(DIRT_SOUND_GROUP).setTranslationKey("grass");
	public static final Block DIRT = new DirtBlock(3, 2).setHardness(0.5F).setSoundGroup(GRAVEL_SOUND_GROUP).setTranslationKey("dirt");
	public static final Block COBBLESTONE = new Block(4, 16, Material.STONE)
		.setHardness(2.0F)
		.setResistance(10.0F)
		.setSoundGroup(STONE_SOUND_GROUP)
		.setTranslationKey("stonebrick");
	public static final Block PLANKS = new Block(5, 4, Material.WOOD)
		.setHardness(2.0F)
		.setResistance(5.0F)
		.setSoundGroup(WOOD_SOUND_GROUP)
		.setTranslationKey("wood")
		.ignoreMetaUpdates();
	public static final Block SAPLING = new SaplingBlock(6, 15).setHardness(0.0F).setSoundGroup(DIRT_SOUND_GROUP).setTranslationKey("sapling").ignoreMetaUpdates();
	public static final Block BEDROCK = new Block(7, 17, Material.STONE)
		.setUnbreakable()
		.setResistance(6000000.0F)
		.setSoundGroup(STONE_SOUND_GROUP)
		.setTranslationKey("bedrock")
		.disableTrackingStatistics();
	public static final Block FLOWING_WATER = new FlowingLiquidBlock(8, Material.WATER)
		.setHardness(100.0F)
		.setOpacity(3)
		.setTranslationKey("water")
		.disableTrackingStatistics()
		.ignoreMetaUpdates();
	public static final Block WATER = new StillLiquidBlock(9, Material.WATER)
		.setHardness(100.0F)
		.setOpacity(3)
		.setTranslationKey("water")
		.disableTrackingStatistics()
		.ignoreMetaUpdates();
	public static final Block FLOWING_LAVA = new FlowingLiquidBlock(10, Material.LAVA)
		.setHardness(0.0F)
		.setLuminance(1.0F)
		.setOpacity(255)
		.setTranslationKey("lava")
		.disableTrackingStatistics()
		.ignoreMetaUpdates();
	public static final Block LAVA = new StillLiquidBlock(11, Material.LAVA)
		.setHardness(100.0F)
		.setLuminance(1.0F)
		.setOpacity(255)
		.setTranslationKey("lava")
		.disableTrackingStatistics()
		.ignoreMetaUpdates();
	public static final Block SAND = new SandBlock(12, 18).setHardness(0.5F).setSoundGroup(SAND_SOUND_GROUP).setTranslationKey("sand");
	public static final Block GRAVEL = new GravelBlock(13, 19).setHardness(0.6F).setSoundGroup(GRAVEL_SOUND_GROUP).setTranslationKey("gravel");
	public static final Block GOLD_ORE = new OreBlock(14, 32).setHardness(3.0F).setResistance(5.0F).setSoundGroup(STONE_SOUND_GROUP).setTranslationKey("oreGold");
	public static final Block IRON_ORE = new OreBlock(15, 33).setHardness(3.0F).setResistance(5.0F).setSoundGroup(STONE_SOUND_GROUP).setTranslationKey("oreIron");
	public static final Block COAL_ORE = new OreBlock(16, 34).setHardness(3.0F).setResistance(5.0F).setSoundGroup(STONE_SOUND_GROUP).setTranslationKey("oreCoal");
	public static final Block LOG = new LogBlock(17).setHardness(2.0F).setSoundGroup(WOOD_SOUND_GROUP).setTranslationKey("log").ignoreMetaUpdates();
	public static final LeavesBlock LEAVES = (LeavesBlock)new LeavesBlock(18, 52)
		.setHardness(0.2F)
		.setOpacity(1)
		.setSoundGroup(DIRT_SOUND_GROUP)
		.setTranslationKey("leaves")
		.disableTrackingStatistics()
		.ignoreMetaUpdates();
	public static final Block SPONGE = new SpongeBlock(19).setHardness(0.6F).setSoundGroup(DIRT_SOUND_GROUP).setTranslationKey("sponge");
	public static final Block GLASS = new GlassBlock(20, 49, Material.GLASS, false).setHardness(0.3F).setSoundGroup(GLASS_SOUND_GROUP).setTranslationKey("glass");
	public static final Block LAPIS_ORE = new OreBlock(21, 160)
		.setHardness(3.0F)
		.setResistance(5.0F)
		.setSoundGroup(STONE_SOUND_GROUP)
		.setTranslationKey("oreLapis");
	public static final Block LAPIS_BLOCK = new Block(22, 144, Material.STONE)
		.setHardness(3.0F)
		.setResistance(5.0F)
		.setSoundGroup(STONE_SOUND_GROUP)
		.setTranslationKey("blockLapis");
	public static final Block DISPENSER = new DispenserBlock(23)
		.setHardness(3.5F)
		.setSoundGroup(STONE_SOUND_GROUP)
		.setTranslationKey("dispenser")
		.ignoreMetaUpdates();
	public static final Block SANDSTONE = new SandstoneBlock(24).setSoundGroup(STONE_SOUND_GROUP).setHardness(0.8F).setTranslationKey("sandStone");
	public static final Block NOTE_BLOCK = new NoteBlock(25).setHardness(0.8F).setTranslationKey("musicBlock").ignoreMetaUpdates();
	public static final Block BED = new BedBlock(26).setHardness(0.2F).setTranslationKey("bed").disableTrackingStatistics().ignoreMetaUpdates();
	public static final Block POWERED_RAIL = new RailBlock(27, 179, true)
		.setHardness(0.7F)
		.setSoundGroup(METAL_SOUND_GROUP)
		.setTranslationKey("goldenRail")
		.ignoreMetaUpdates();
	public static final Block DETECTOR_RAIL = new DetectorRailBlock(28, 195)
		.setHardness(0.7F)
		.setSoundGroup(METAL_SOUND_GROUP)
		.setTranslationKey("detectorRail")
		.ignoreMetaUpdates();
	public static final Block STICKY_PISTON = new PistonBlock(29, 106, true).setTranslationKey("pistonStickyBase").ignoreMetaUpdates();
	public static final Block COBWEB = new CobwebBlock(30, 11).setOpacity(1).setHardness(4.0F).setTranslationKey("web");
	public static final TallPlantBlock GRASS = (TallPlantBlock)new TallPlantBlock(31, 39)
		.setHardness(0.0F)
		.setSoundGroup(DIRT_SOUND_GROUP)
		.setTranslationKey("tallgrass");
	public static final DeadBushBlock DEAD_BUSH = (DeadBushBlock)new DeadBushBlock(32, 55)
		.setHardness(0.0F)
		.setSoundGroup(DIRT_SOUND_GROUP)
		.setTranslationKey("deadbush");
	public static final Block PISTON = new PistonBlock(33, 107, false).setTranslationKey("pistonBase").ignoreMetaUpdates();
	public static final PistonHeadBlock PISTON_HEAD = (PistonHeadBlock)new PistonHeadBlock(34, 107).ignoreMetaUpdates();
	public static final Block WOOL = new WoolBlock().setHardness(0.8F).setSoundGroup(WOOL_SOUND_GROUP).setTranslationKey("cloth").ignoreMetaUpdates();
	public static final PistonExtensionBlock MOVING_PISTON = new PistonExtensionBlock(36);
	public static final PlantBlock DANDELION = (PlantBlock)new PlantBlock(37, 13).setHardness(0.0F).setSoundGroup(DIRT_SOUND_GROUP).setTranslationKey("flower");
	public static final PlantBlock ROSE = (PlantBlock)new PlantBlock(38, 12).setHardness(0.0F).setSoundGroup(DIRT_SOUND_GROUP).setTranslationKey("rose");
	public static final PlantBlock BROWN_MUSHROOM = (PlantBlock)new MushroomPlantBlock(39, 29)
		.setHardness(0.0F)
		.setSoundGroup(DIRT_SOUND_GROUP)
		.setLuminance(0.125F)
		.setTranslationKey("mushroom");
	public static final PlantBlock RED_MUSHROOM = (PlantBlock)new MushroomPlantBlock(40, 28)
		.setHardness(0.0F)
		.setSoundGroup(DIRT_SOUND_GROUP)
		.setTranslationKey("mushroom");
	public static final Block GOLD_BLOCK = new OreStorageBlock(41, 23)
		.setHardness(3.0F)
		.setResistance(10.0F)
		.setSoundGroup(METAL_SOUND_GROUP)
		.setTranslationKey("blockGold");
	public static final Block IRON_BLOCK = new OreStorageBlock(42, 22)
		.setHardness(5.0F)
		.setResistance(10.0F)
		.setSoundGroup(METAL_SOUND_GROUP)
		.setTranslationKey("blockIron");
	public static final Block DOUBLE_SLAB = new SlabBlock(43, true)
		.setHardness(2.0F)
		.setResistance(10.0F)
		.setSoundGroup(STONE_SOUND_GROUP)
		.setTranslationKey("stoneSlab");
	public static final Block SLAB = new SlabBlock(44, false)
		.setHardness(2.0F)
		.setResistance(10.0F)
		.setSoundGroup(STONE_SOUND_GROUP)
		.setTranslationKey("stoneSlab");
	public static final Block BRICKS = new Block(45, 7, Material.STONE)
		.setHardness(2.0F)
		.setResistance(10.0F)
		.setSoundGroup(STONE_SOUND_GROUP)
		.setTranslationKey("brick");
	public static final Block TNT = new TntBlock(46, 8).setHardness(0.0F).setSoundGroup(DIRT_SOUND_GROUP).setTranslationKey("tnt");
	public static final Block BOOKSHELF = new BookshelfBlock(47, 35).setHardness(1.5F).setSoundGroup(WOOD_SOUND_GROUP).setTranslationKey("bookshelf");
	public static final Block MOSSY_COBBLESTONE = new Block(48, 36, Material.STONE)
		.setHardness(2.0F)
		.setResistance(10.0F)
		.setSoundGroup(STONE_SOUND_GROUP)
		.setTranslationKey("stoneMoss");
	public static final Block OBSIDIAN = new ObsidianBlock(49, 37)
		.setHardness(10.0F)
		.setResistance(2000.0F)
		.setSoundGroup(STONE_SOUND_GROUP)
		.setTranslationKey("obsidian");
	public static final Block TORCH = new TorchBlock(50, 80)
		.setHardness(0.0F)
		.setLuminance(0.9375F)
		.setSoundGroup(WOOD_SOUND_GROUP)
		.setTranslationKey("torch")
		.ignoreMetaUpdates();
	public static final FireBlock FIRE = (FireBlock)new FireBlock(51, 31)
		.setHardness(0.0F)
		.setLuminance(1.0F)
		.setSoundGroup(WOOD_SOUND_GROUP)
		.setTranslationKey("fire")
		.disableTrackingStatistics()
		.ignoreMetaUpdates();
	public static final Block SPAWNER = new SpawnerBlock(52, 65)
		.setHardness(5.0F)
		.setSoundGroup(METAL_SOUND_GROUP)
		.setTranslationKey("mobSpawner")
		.disableTrackingStatistics();
	public static final Block WOODEN_STAIRS = new StairsBlock(53, PLANKS).setTranslationKey("stairsWood").ignoreMetaUpdates();
	public static final Block CHEST = new ChestBlock(54).setHardness(2.5F).setSoundGroup(WOOD_SOUND_GROUP).setTranslationKey("chest").ignoreMetaUpdates();
	public static final Block REDSTONE_WIRE = new RedstoneWireBlock(55, 164)
		.setHardness(0.0F)
		.setSoundGroup(DEFAULT_SOUND_GROUP)
		.setTranslationKey("redstoneDust")
		.disableTrackingStatistics()
		.ignoreMetaUpdates();
	public static final Block DIAMOND_ORE = new OreBlock(56, 50)
		.setHardness(3.0F)
		.setResistance(5.0F)
		.setSoundGroup(STONE_SOUND_GROUP)
		.setTranslationKey("oreDiamond");
	public static final Block DIAMOND_BLOCK = new OreStorageBlock(57, 24)
		.setHardness(5.0F)
		.setResistance(10.0F)
		.setSoundGroup(METAL_SOUND_GROUP)
		.setTranslationKey("blockDiamond");
	public static final Block CRAFTING_TABLE = new WorkbenchBlock(58).setHardness(2.5F).setSoundGroup(WOOD_SOUND_GROUP).setTranslationKey("workbench");
	public static final Block WHEAT = new CropBlock(59, 88)
		.setHardness(0.0F)
		.setSoundGroup(DIRT_SOUND_GROUP)
		.setTranslationKey("crops")
		.disableTrackingStatistics()
		.ignoreMetaUpdates();
	public static final Block FARMLAND = new FarmlandBlock(60).setHardness(0.6F).setSoundGroup(GRAVEL_SOUND_GROUP).setTranslationKey("farmland");
	public static final Block FURNACE = new FurnaceBlock(61, false)
		.setHardness(3.5F)
		.setSoundGroup(STONE_SOUND_GROUP)
		.setTranslationKey("furnace")
		.ignoreMetaUpdates();
	public static final Block LIT_FURNACE = new FurnaceBlock(62, true)
		.setHardness(3.5F)
		.setSoundGroup(STONE_SOUND_GROUP)
		.setLuminance(0.875F)
		.setTranslationKey("furnace")
		.ignoreMetaUpdates();
	public static final Block SIGN = new SignBlock(63, SignBlockEntity.class, true)
		.setHardness(1.0F)
		.setSoundGroup(WOOD_SOUND_GROUP)
		.setTranslationKey("sign")
		.disableTrackingStatistics()
		.ignoreMetaUpdates();
	public static final Block DOOR = new DoorBlock(64, Material.WOOD)
		.setHardness(3.0F)
		.setSoundGroup(WOOD_SOUND_GROUP)
		.setTranslationKey("doorWood")
		.disableTrackingStatistics()
		.ignoreMetaUpdates();
	public static final Block LADDER = new LadderBlock(65, 83).setHardness(0.4F).setSoundGroup(WOOD_SOUND_GROUP).setTranslationKey("ladder").ignoreMetaUpdates();
	public static final Block RAIL = new RailBlock(66, 128, false)
		.setHardness(0.7F)
		.setSoundGroup(METAL_SOUND_GROUP)
		.setTranslationKey("rail")
		.ignoreMetaUpdates();
	public static final Block COBBLESTONE_STAIRS = new StairsBlock(67, COBBLESTONE).setTranslationKey("stairsStone").ignoreMetaUpdates();
	public static final Block WALL_SIGN = new SignBlock(68, SignBlockEntity.class, false)
		.setHardness(1.0F)
		.setSoundGroup(WOOD_SOUND_GROUP)
		.setTranslationKey("sign")
		.disableTrackingStatistics()
		.ignoreMetaUpdates();
	public static final Block LEVER = new LeverBlock(69, 96).setHardness(0.5F).setSoundGroup(WOOD_SOUND_GROUP).setTranslationKey("lever").ignoreMetaUpdates();
	public static final Block STONE_PRESSURE_PLATE;
	public static final Block IRON_DOOR = new DoorBlock(71, Material.METAL)
		.setHardness(5.0F)
		.setSoundGroup(METAL_SOUND_GROUP)
		.setTranslationKey("doorIron")
		.disableTrackingStatistics()
		.ignoreMetaUpdates();
	public static final Block WOODEN_PRESSURE_PLATE;
	public static final Block REDSTONE_ORE = new RedstoneOreBlock(73, 51, false)
		.setHardness(3.0F)
		.setResistance(5.0F)
		.setSoundGroup(STONE_SOUND_GROUP)
		.setTranslationKey("oreRedstone")
		.ignoreMetaUpdates();
	public static final Block LIT_REDSTONE_ORE = new RedstoneOreBlock(74, 51, true)
		.setLuminance(0.625F)
		.setHardness(3.0F)
		.setResistance(5.0F)
		.setSoundGroup(STONE_SOUND_GROUP)
		.setTranslationKey("oreRedstone")
		.ignoreMetaUpdates();
	public static final Block REDSTONE_TORCH = new RedstoneTorchBlock(75, 115, false)
		.setHardness(0.0F)
		.setSoundGroup(WOOD_SOUND_GROUP)
		.setTranslationKey("notGate")
		.ignoreMetaUpdates();
	public static final Block LIT_REDSTONE_TORCH = new RedstoneTorchBlock(76, 99, true)
		.setHardness(0.0F)
		.setLuminance(0.5F)
		.setSoundGroup(WOOD_SOUND_GROUP)
		.setTranslationKey("notGate")
		.ignoreMetaUpdates();
	public static final Block BUTTON;
	public static final Block SNOW = new SnowyBlock(78, 66).setHardness(0.1F).setSoundGroup(WOOL_SOUND_GROUP).setTranslationKey("snow");
	public static final Block ICE = new IceBlock(79, 67).setHardness(0.5F).setOpacity(3).setSoundGroup(GLASS_SOUND_GROUP).setTranslationKey("ice");
	public static final Block SNOW_BLOCK = new SnowBlock(80, 66).setHardness(0.2F).setSoundGroup(WOOL_SOUND_GROUP).setTranslationKey("snow");
	public static final Block CACTUS = new CactusBlock(81, 70).setHardness(0.4F).setSoundGroup(WOOL_SOUND_GROUP).setTranslationKey("cactus");
	public static final Block CLAY = new ClayBlock(82, 72).setHardness(0.6F).setSoundGroup(GRAVEL_SOUND_GROUP).setTranslationKey("clay");
	public static final Block SUGAR_CANE = new SugarCaneBlock(83, 73)
		.setHardness(0.0F)
		.setSoundGroup(DIRT_SOUND_GROUP)
		.setTranslationKey("reeds")
		.disableTrackingStatistics();
	public static final Block JUKEBOX = new JukeboxBlock(84, 74)
		.setHardness(2.0F)
		.setResistance(10.0F)
		.setSoundGroup(STONE_SOUND_GROUP)
		.setTranslationKey("jukebox")
		.ignoreMetaUpdates();
	public static final Block FENCE = new FenceBlock(85, 4)
		.setHardness(2.0F)
		.setResistance(5.0F)
		.setSoundGroup(WOOD_SOUND_GROUP)
		.setTranslationKey("fence")
		.ignoreMetaUpdates();
	public static final Block PUMPKIN = new PumpkinBlock(86, 102, false)
		.setHardness(1.0F)
		.setSoundGroup(WOOD_SOUND_GROUP)
		.setTranslationKey("pumpkin")
		.ignoreMetaUpdates();
	public static final Block NETHERRACK = new NetherrackBlock(87, 103).setHardness(0.4F).setSoundGroup(STONE_SOUND_GROUP).setTranslationKey("hellrock");
	public static final Block SOUL_SAND = new SoulSandBlock(88, 104).setHardness(0.5F).setSoundGroup(SAND_SOUND_GROUP).setTranslationKey("hellsand");
	public static final Block GLOWSTONE = new GlowstoneBlock(89, 105, Material.STONE)
		.setHardness(0.3F)
		.setSoundGroup(GLASS_SOUND_GROUP)
		.setLuminance(1.0F)
		.setTranslationKey("lightgem");
	public static final NetherPortalBlock NETHER_PORTAL = (NetherPortalBlock)new NetherPortalBlock(90, 14)
		.setHardness(-1.0F)
		.setSoundGroup(GLASS_SOUND_GROUP)
		.setLuminance(0.75F)
		.setTranslationKey("portal");
	public static final Block JACK_O_LANTERN = new PumpkinBlock(91, 102, true)
		.setHardness(1.0F)
		.setSoundGroup(WOOD_SOUND_GROUP)
		.setLuminance(1.0F)
		.setTranslationKey("litpumpkin")
		.ignoreMetaUpdates();
	public static final Block CAKE = new CakeBlock(92, 121)
		.setHardness(0.5F)
		.setSoundGroup(WOOL_SOUND_GROUP)
		.setTranslationKey("cake")
		.disableTrackingStatistics()
		.ignoreMetaUpdates();
	public static final Block REPEATER = new RepeaterBlock(93, false)
		.setHardness(0.0F)
		.setSoundGroup(WOOD_SOUND_GROUP)
		.setTranslationKey("diode")
		.disableTrackingStatistics()
		.ignoreMetaUpdates();
	public static final Block POWERED_REPEATER = new RepeaterBlock(94, true)
		.setHardness(0.0F)
		.setLuminance(0.625F)
		.setSoundGroup(WOOD_SOUND_GROUP)
		.setTranslationKey("diode")
		.disableTrackingStatistics()
		.ignoreMetaUpdates();
	public static final Block LOCKED_CHEST = new LockedChestBlock(95)
		.setHardness(0.0F)
		.setLuminance(1.0F)
		.setSoundGroup(WOOD_SOUND_GROUP)
		.setTranslationKey("lockedchest")
		.setTickRandomly(true)
		.ignoreMetaUpdates();
	public static final Block TRAPDOOR = new TrapdoorBlock(96, Material.WOOD)
		.setHardness(3.0F)
		.setSoundGroup(WOOD_SOUND_GROUP)
		.setTranslationKey("trapdoor")
		.disableTrackingStatistics()
		.ignoreMetaUpdates();
	public int textureId;
	public int id;
	protected float hardness;
	protected float resistance;
	protected boolean constructed = true;
	protected boolean shouldTrackStatistics = true;
	public double minX;
	public double minY;
	public double minZ;
	public double maxX;
	public double maxY;
	public double maxZ;
	public BlockSoundGroup soundGroup = DEFAULT_SOUND_GROUP;
	public float particleFallSpeedModifier = 1.0F;
	public final Material material;
	public float slipperiness = 0.6F;
	public String translationKey;

	public Block(int id, Material material) {
		if (BLOCKS[id] != null) {
			throw new IllegalArgumentException("Slot " + id + " is already occupied by " + BLOCKS[id] + " when adding " + this);
		}

		this.material = material;
		BLOCKS[id] = this;
		this.id = id;
		this.setBoundingBox(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
		BLOCKS_OPAQUE[id] = this.isOpaque();
		BLOCKS_LIGHT_OPACITY[id] = this.isOpaque() ? 255 : 0;
		BLOCKS_ALLOW_VISION[id] = !material.blocksVision();
		BLOCKS_WITH_ENTITY[id] = false;
	}

	public Block ignoreMetaUpdates() {
		BLOCKS_IGNORE_META_UPDATE[this.id] = true;
		return this;
	}

	protected void init() {
	}

	protected Block(int id, int textureId, Material material) {
		this(id, material);
		this.textureId = textureId;
	}

	public Block setSoundGroup(BlockSoundGroup soundGroup) {
		this.soundGroup = soundGroup;
		return this;
	}

	public Block setOpacity(int opacity) {
		BLOCKS_LIGHT_OPACITY[this.id] = opacity;
		return this;
	}

	public Block setLuminance(float fractionalValue) {
		BLOCKS_LIGHT_LUMINANCE[this.id] = (int)(15.0F * fractionalValue);
		return this;
	}

	public Block setResistance(float resistance) {
		this.resistance = resistance * 3.0F;
		return this;
	}

	public boolean isFullCube() {
		return true;
	}

	@Environment(EnvType.CLIENT)
	public int getRenderType() {
		return 0;
	}

	public Block setHardness(float hardness) {
		this.hardness = hardness;
		if (this.resistance < hardness * 5.0F) {
			this.resistance = hardness * 5.0F;
		}

		return this;
	}

	public Block setUnbreakable() {
		this.setHardness(-1.0F);
		return this;
	}

	public float getHardness() {
		return this.hardness;
	}

	public Block setTickRandomly(boolean tickRandomly) {
		BLOCKS_RANDOM_TICK[this.id] = (boolean)tickRandomly;
		return this;
	}

	public void setBoundingBox(float minX, float minY, float minZ, float maxX, float maxY, float maxZ) {
		this.minX = minX;
		this.minY = minY;
		this.minZ = minZ;
		this.maxX = maxX;
		this.maxY = maxY;
		this.maxZ = maxZ;
	}

	@Environment(EnvType.CLIENT)
	public float getLuminance(BlockView blockView, int x, int y, int z) {
		return blockView.getNaturalBrightness(x, y, z, BLOCKS_LIGHT_LUMINANCE[this.id]);
	}

	@Environment(EnvType.CLIENT)
	public boolean isSideVisible(BlockView blockView, int x, int y, int z, int side) {
		if (side == 0 && this.minY > 0.0) {
			return true;
		} else if (side == 1 && this.maxY < 1.0) {
			return true;
		} else if (side == 2 && this.minZ > 0.0) {
			return true;
		} else if (side == 3 && this.maxZ < 1.0) {
			return true;
		} else if (side == 4 && this.minX > 0.0) {
			return true;
		} else {
			return side == 5 && this.maxX < 1.0 ? true : !blockView.isOpaque(x, y, z);
		}
	}

	public boolean isSolidFace(BlockView blockView, int x, int y, int z, int face) {
		return blockView.getMaterial(x, y, z).isSolid();
	}

	@Environment(EnvType.CLIENT)
	public int getTextureId(BlockView blockView, int x, int y, int z, int side) {
		return this.getTexture(side, blockView.getBlockMeta(x, y, z));
	}

	public int getTexture(int side, int meta) {
		return this.getTexture(side);
	}

	public int getTexture(int side) {
		return this.textureId;
	}

	@Environment(EnvType.CLIENT)
	public Box getBoundingBox(World world, int x, int y, int z) {
		return Box.createCached(x + this.minX, y + this.minY, z + this.minZ, x + this.maxX, y + this.maxY, z + this.maxZ);
	}

	public void addIntersectingBoundingBox(World world, int x, int y, int z, Box box, ArrayList<Box> boxes) {
		Box box7 = this.getCollisionShape(world, x, y, z);
		if (box7 != null && box.intersects(box7)) {
			boxes.add(box7);
		}
	}

	public Box getCollisionShape(World world, int x, int y, int z) {
		return Box.createCached(x + this.minX, y + this.minY, z + this.minZ, x + this.maxX, y + this.maxY, z + this.maxZ);
	}

	public boolean isOpaque() {
		return true;
	}

	public boolean hasCollision(int meta, boolean allowLiquids) {
		return this.hasCollision();
	}

	public boolean hasCollision() {
		return true;
	}

	public void onTick(World world, int x, int y, int z, Random random) {
	}

	@Environment(EnvType.CLIENT)
	public void randomDisplayTick(World world, int x, int y, int z, Random random) {
	}

	public void onMetadataChange(World world, int x, int y, int z, int meta) {
	}

	public void neighborUpdate(World world, int x, int y, int z, int id) {
	}

	public int getTickRate() {
		return 10;
	}

	public void onPlaced(World world, int x, int y, int z) {
	}

	public void onBreak(World world, int x, int y, int z) {
	}

	public int getDroppedItemCount(Random random) {
		return 1;
	}

	public int getDroppedItemId(int blockMeta, Random random) {
		return this.id;
	}

	public float getHardness(PlayerEntity player) {
		if (this.hardness < 0.0F) {
			return 0.0F;
		} else {
			return !player.canHarvest(this) ? 1.0F / this.hardness / 100.0F : player.getBlockBreakingSpeed(this) / this.hardness / 30.0F;
		}
	}

	public final void dropStacks(World world, int x, int y, int z, int meta) {
		this.dropStacks(world, x, y, z, meta, 1.0F);
	}

	public void dropStacks(World world, int x, int y, int z, int meta, float luck) {
		if (!world.isRemote) {
			int i = this.getDroppedItemCount(world.random);

			for (int j = 0; j < i; j++) {
				if (!(world.random.nextFloat() > luck)) {
					int k = this.getDroppedItemId(meta, world.random);
					if (k > 0) {
						this.dropStack(world, x, y, z, new ItemStack(k, 1, this.getDroppedItemMeta(meta)));
					}
				}
			}
		}
	}

	protected void dropStack(World world, int x, int y, int z, ItemStack itemStack) {
		if (!world.isRemote) {
			float f6 = 0.7F;
			double d = world.random.nextFloat() * f6 + (1.0F - f6) * 0.5;
			double e = world.random.nextFloat() * f6 + (1.0F - f6) * 0.5;
			double f9 = world.random.nextFloat() * f6 + (1.0F - f6) * 0.5;
			ItemEntity itemEntity = new ItemEntity(world, x + d, y + e, z + f9, itemStack);
			itemEntity.pickupDelay = 10;
			world.spawnEntity(itemEntity);
		}
	}

	protected int getDroppedItemMeta(int blockMeta) {
		return 0;
	}

	public float getBlastResistance(Entity entity) {
		return this.resistance / 5.0F;
	}

	public HitResult raycast(World world, int x, int y, int z, Vec3d startPos, Vec3d endPos) {
		this.updateBoundingBox(world, x, y, z);
		startPos = startPos.add(-x, -y, -z);
		endPos = endPos.add(-x, -y, -z);
		Vec3d vec3d7 = startPos.interpolateByX(endPos, this.minX);
		Vec3d vec3d8 = startPos.interpolateByX(endPos, this.maxX);
		Vec3d vec3d9 = startPos.interpolateByY(endPos, this.minY);
		Vec3d vec3d10 = startPos.interpolateByY(endPos, this.maxY);
		Vec3d vec3d11 = startPos.interpolateByZ(endPos, this.minZ);
		Vec3d vec3d12 = startPos.interpolateByZ(endPos, this.maxZ);
		if (!this.containsInYZPlane(vec3d7)) {
			vec3d7 = null;
		}

		if (!this.containsInYZPlane(vec3d8)) {
			vec3d8 = null;
		}

		if (!this.containsInXZPlane(vec3d9)) {
			vec3d9 = null;
		}

		if (!this.containsInXZPlane(vec3d10)) {
			vec3d10 = null;
		}

		if (!this.containsInXYPlane(vec3d11)) {
			vec3d11 = null;
		}

		if (!this.containsInXYPlane(vec3d12)) {
			vec3d12 = null;
		}

		Object object = null;
		if (vec3d7 != null && (object == null || startPos.distanceTo(vec3d7) < startPos.distanceTo((Vec3d)object))) {
			object = vec3d7;
		}

		if (vec3d8 != null && (object == null || startPos.distanceTo(vec3d8) < startPos.distanceTo((Vec3d)object))) {
			object = vec3d8;
		}

		if (vec3d9 != null && (object == null || startPos.distanceTo(vec3d9) < startPos.distanceTo((Vec3d)object))) {
			object = vec3d9;
		}

		if (vec3d10 != null && (object == null || startPos.distanceTo(vec3d10) < startPos.distanceTo((Vec3d)object))) {
			object = vec3d10;
		}

		if (vec3d11 != null && (object == null || startPos.distanceTo(vec3d11) < startPos.distanceTo((Vec3d)object))) {
			object = vec3d11;
		}

		if (vec3d12 != null && (object == null || startPos.distanceTo(vec3d12) < startPos.distanceTo((Vec3d)object))) {
			object = vec3d12;
		}

		if (object == null) {
			return null;
		}

		int i = -1;
		if (object == vec3d7) {
			i = 4;
		}

		if (object == vec3d8) {
			i = 5;
		}

		if (object == vec3d9) {
			i = 0;
		}

		if (object == vec3d10) {
			i = 1;
		}

		if (object == vec3d11) {
			i = 2;
		}

		if (object == vec3d12) {
			i = 3;
		}

		return new HitResult(x, y, z, i, ((Vec3d)object).add(x, y, z));
	}

	private boolean containsInYZPlane(Vec3d pos) {
		return pos == null ? false : pos.y >= this.minY && pos.y <= this.maxY && pos.z >= this.minZ && pos.z <= this.maxZ;
	}

	private boolean containsInXZPlane(Vec3d pos) {
		return pos == null ? false : pos.x >= this.minX && pos.x <= this.maxX && pos.z >= this.minZ && pos.z <= this.maxZ;
	}

	private boolean containsInXYPlane(Vec3d pos) {
		return pos == null ? false : pos.x >= this.minX && pos.x <= this.maxX && pos.y >= this.minY && pos.y <= this.maxY;
	}

	public void onDestroyedByExplosion(World world, int x, int y, int z) {
	}

	@Environment(EnvType.CLIENT)
	public int getRenderLayer() {
		return 0;
	}

	public boolean canPlaceAt(World world, int x, int y, int z, int side) {
		return this.canPlaceAt(world, x, y, z);
	}

	public boolean canPlaceAt(World world, int x, int y, int z) {
		int i = world.getBlockId(x, y, z);
		return i == 0 || BLOCKS[i].material.isReplaceable();
	}

	public boolean onUse(World world, int x, int y, int z, PlayerEntity player) {
		return false;
	}

	public void onSteppedOn(World world, int x, int y, int z, Entity entity) {
	}

	public void onPlaced(World world, int x, int y, int z, int direction) {
	}

	public void onBlockBreakStart(World world, int x, int y, int z, PlayerEntity player) {
	}

	public void applyVelocity(World world, int x, int y, int z, Entity entity, Vec3d velocity) {
	}

	public void updateBoundingBox(BlockView blockView, int x, int y, int z) {
	}

	@Environment(EnvType.CLIENT)
	public int getColor(int meta) {
		return 16777215;
	}

	@Environment(EnvType.CLIENT)
	public int getColorMultiplier(BlockView blockView, int x, int y, int z) {
		return 16777215;
	}

	public boolean isPoweringSide(BlockView blockView, int x, int y, int z, int side) {
		return false;
	}

	public boolean canEmitRedstonePower() {
		return false;
	}

	public void onEntityCollision(World world, int x, int y, int z, Entity entity) {
	}

	public boolean isStrongPoweringSide(World world, int x, int y, int z, int side) {
		return false;
	}

	@Environment(EnvType.CLIENT)
	public void setupRenderBoundingBox() {
	}

	public void afterBreak(World world, PlayerEntity playerEntity, int x, int y, int z, int meta) {
		playerEntity.increaseStat(Stats.MINE_BLOCK[this.id], 1);
		this.dropStacks(world, x, y, z, meta);
	}

	public boolean canGrow(World world, int x, int y, int z) {
		return true;
	}

	public void onPlaced(World world, int x, int y, int z, LivingEntity placer) {
	}

	public Block setTranslationKey(String name) {
		this.translationKey = "tile." + name;
		return this;
	}

	public String getTranslatedName() {
		return I18n.getTranslation(this.getTranslationKey() + ".name");
	}

	public String getTranslationKey() {
		return this.translationKey;
	}

	public void onBlockAction(World world, int x, int y, int z, int data1, int data2) {
	}

	public boolean isTrackingStatistics() {
		return this.shouldTrackStatistics;
	}

	public Block disableTrackingStatistics() {
		this.shouldTrackStatistics = false;
		return this;
	}

	public int getPistonBehavior() {
		return this.material.getPistonBehavior();
	}

	static {
		STONE_PRESSURE_PLATE = new PressurePlateBlock(70, STONE.textureId, PressurePlateActivationRule.MOBS, Material.STONE)
			.setHardness(0.5F)
			.setSoundGroup(STONE_SOUND_GROUP)
			.setTranslationKey("pressurePlate")
			.ignoreMetaUpdates();
		WOODEN_PRESSURE_PLATE = new PressurePlateBlock(72, PLANKS.textureId, PressurePlateActivationRule.EVERYTHING, Material.WOOD)
			.setHardness(0.5F)
			.setSoundGroup(WOOD_SOUND_GROUP)
			.setTranslationKey("pressurePlate")
			.ignoreMetaUpdates();
		BUTTON = new ButtonBlock(77, STONE.textureId).setHardness(0.5F).setSoundGroup(STONE_SOUND_GROUP).setTranslationKey("button").ignoreMetaUpdates();
		Item.ITEMS[WOOL.id] = new WoolBlockItem(WOOL.id - 256).setTranslationKey("cloth");
		Item.ITEMS[LOG.id] = new LogBlockItem(LOG.id - 256).setTranslationKey("log");
		Item.ITEMS[SLAB.id] = new SlabBlockItem(SLAB.id - 256).setTranslationKey("stoneSlab");
		Item.ITEMS[SAPLING.id] = new SaplingBlockItem(SAPLING.id - 256).setTranslationKey("sapling");
		Item.ITEMS[LEAVES.id] = new LeavesBlockItem(LEAVES.id - 256).setTranslationKey("leaves");
		Item.ITEMS[PISTON.id] = new PistonBlockItem(PISTON.id - 256);
		Item.ITEMS[STICKY_PISTON.id] = new PistonBlockItem(STICKY_PISTON.id - 256);

		for (int i = 0; i < 256; i++) {
			if (BLOCKS[i] != null && Item.ITEMS[i] == null) {
				Item.ITEMS[i] = new BlockItem(i - 256);
				BLOCKS[i].init();
			}
		}

		BLOCKS_ALLOW_VISION[0] = true;
		Stats.initializeItemStats();
	}
}
