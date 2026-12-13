package com.periut.retrotweaks.config;

import com.periut.retroapi.config.Cat;
import com.periut.retroapi.config.ConfigTree;
import com.periut.retroapi.config.Opt;
import com.periut.retroapi.config.Scope;
import com.periut.retrotweaks.compat.Mods;

/**
 * Every RetroTweaks setting.
 *
 * <p>Options are grouped by what they affect rather than by which merged mod they arrived from;
 * where two mods implemented the same behaviour they collapse into a single option (the source mods
 * are named in each class comment).
 *
 * <p>{@link Opt#source()} names a mod that provides the same feature. When that mod is installed the
 * option is forced off and greyed out rather than fighting it - see {@link ConfigTree.Option#push()}.
 *
 * <p>Read these from anywhere as plain fields, e.g. {@code Config.BLOCKS.fenceShapeFixes}.
 */
public final class Config {

	private Config() {}

	public static final Graphics GRAPHICS = new Graphics();
	public static final System SYSTEM = new System();
	public static final Interface INTERFACE = new Interface();
	public static final Hud HUD = new Hud();
	public static final Inventory INVENTORY = new Inventory();
	public static final Gameplay GAMEPLAY = new Gameplay();
	public static final Equipment EQUIPMENT = new Equipment();
	public static final Blocks BLOCKS = new Blocks();
	public static final Mobs MOBS = new Mobs();
	public static final World WORLD = new World();
	public static final Recipes RECIPES = new Recipes();
	public static final Bugfixes BUGFIXES = new Bugfixes();
	public static final Scoring SCORING = new Scoring();
	public static final FishingAndFood FISHING = new FishingAndFood();
	public static final Sounds SOUNDS = new Sounds();
	public static final Particles PARTICLES = new Particles();
	public static final Textures TEXTURES = new Textures();
	public static final Multiplayer MULTIPLAYER = new Multiplayer();
	public static final Networking NETWORKING = new Networking();

	/** The object the config tree, the JSON file and the screen are all reflected out of. */
	public static final class Root {
		@Cat(name = "Graphics", desc = "Render scale, resample filter and video settings", scope = Scope.CLIENT) public final Graphics graphics = GRAPHICS;
		@Cat(name = "Textures", desc = "Connected textures and which textures blocks and items use", scope = Scope.CLIENT) public final Textures textures = TEXTURES;
		@Cat(name = "System", desc = "Startup, saving and input", scope = Scope.CLIENT) public final System system = SYSTEM;
		@Cat(name = "Interface", desc = "Menus, options screens and title screen", scope = Scope.CLIENT) public final Interface ui = INTERFACE;
		@Cat(name = "HUD", desc = "In-game overlay and debug screen", scope = Scope.CLIENT) public final Hud hud = HUD;
		@Cat(name = "Inventory", desc = "Container clicking, dragging and shortcuts", scope = Scope.CLIENT) public final Inventory inventory = INVENTORY;
		@Cat(name = "Gameplay", desc = "Player interaction and old-version behaviour") public final Gameplay gameplay = GAMEPLAY;
		@Cat(name = "Blocks", desc = "Placement, tools and block behaviour") public final Blocks blocks = BLOCKS;
		@Cat(name = "Mobs & Entities", desc = "Mob behaviour, drops and vehicles") public final Mobs mobs = MOBS;
		@Cat(name = "World", desc = "Explosions, fire, flora and generation") public final World world = WORLD;
		@Cat(name = "Recipes", desc = "Crafting, smelting and fuels") public final Recipes recipes = RECIPES;
		@Cat(name = "Bugfixes", desc = "Vanilla bugs, off only if you want them back") public final Bugfixes bugfixes = BUGFIXES;
		@Cat(name = "Scoring", desc = "Extended score tracking and display", scope = Scope.CLIENT) public final Scoring scoring = SCORING;
		// FISHINFOODTWEAKS DISABLED - re-enable by uncommenting this line (and the other sites: grep -rn "FISHINFOODTWEAKS DISABLED").
		// Config.FISHING stays declared, so every Config.FISHING.* read still compiles and reads its
		// default; only the screen entry and the JSON section disappear.
		// @Cat(name = "Fishing & Food", desc = "Fish sizes, types and food tooltips") public final FishingAndFood fishing = FISHING;
		@Cat(name = "Sounds", desc = "Extra sound effects", scope = Scope.CLIENT) public final Sounds sounds = SOUNDS;
		@Cat(name = "Particles", desc = "Particle lighting, collision and types", scope = Scope.CLIENT) public final Particles particles = PARTICLES;
		@Cat(name = "Multiplayer", desc = "Networking, skins and resources", scope = Scope.CLIENT) public final Multiplayer multiplayer = MULTIPLAYER;
		@Cat(name = "Networking", desc = "RetroNetwork: packets, prediction, chunks, sync and tracking") public final Networking networking = NETWORKING;
	}

	public static final Root ROOT = new Root();

	// ================================================================ Graphics

	/**
	 * Render scale, resample filter, RGSS/Mipmaps and the video-settings toggles. First category in
	 * the tree so render tuning is the first thing a player finds.
	 *
	 * <p>Render scale, the filter cycle, RGSS and Mipmaps are deliberately NOT {@code @Opt} fields:
	 * they are RetroDragon's own live {@code RetroSettings} state (see
	 * {@link com.periut.retrotweaks.compat.ApiBridge}), reset by RetroDragon every run, not a
	 * JSON-backed RetroTweaks value. {@link com.periut.retrotweaks.client.gui.ConfigScreen} builds
	 * those rows itself ("Graphics tab extras"), and omits them when RetroDragon is absent or too old.
	 *
	 * <p>The numeric video settings (fog density, cloud height, brightness, FOV, render distance, FPS
	 * limit, GUI scale) and the clouds toggle also get a row there, bound through
	 * {@code Minecraft.options}' own {@code getFloat}/{@code setFloat}/{@code getString} so the row and
	 * its vanilla-screen counterpart always show and store the same value. Each row greys out with its
	 * {@link VideoSettings} override flag rather than staying live and writing a value
	 * {@code ModOptions.enabled} then ignores.
	 */
	public static final class Graphics {
		@Cat(name = "Video Settings", desc = "Extra sliders in the video options screen")
		public final VideoSettings video = new VideoSettings();

		@Opt(name = "Light Entities Outside World Height", desc = "Entities and particles above y127 or below y0 are lit from the nearest in-world block instead of drawing black")
		public Boolean lightOutsideWorldHeight = true;
	}

	// ================================================================ System

	/** From UniTweaks (General). */
	public static final class System {
		@Opt(name = "Pause On Lost Focus", desc = "Pause singleplayer when the window loses focus", source = Mods.UNITWEAKS)
		public Boolean pauseOnLostFocus = true;

		@Opt(name = "Autosave Interval", desc = "Seconds between world saves", min = 1, max = 3600, source = Mods.UNITWEAKS)
		public Integer autosaveInterval = 30;

		@Opt(name = "Raw Input", desc = "Bypass OS mouse acceleration", source = Mods.UNITWEAKS)
		public Boolean rawInput = false;

		@Opt(name = "Disable Controller Init", desc = "LWJGL controller setup only causes trouble", restart = true, source = Mods.UNITWEAKS)
		public Boolean disableControllerInit = true;

		@Opt(name = "Disabled Dimensions", desc = "Dimension ids the server will not load", source = Mods.UNITWEAKS)
		public Integer[] disabledDimensions = new Integer[]{2};

		@Opt(name = "Background Saving", desc = "Chunk compression and disk writes run on a save thread; explicit saves still wait for the disk")
		public Boolean backgroundSaving = true;

		@Opt(name = "Spread Autosave", desc = "The periodic save does its chunks a few per tick instead of all in one")
		public Boolean spreadAutosave = true;

		@Opt(name = "Fast Login", desc = "Server: a joining player's login packets are handled as they arrive, not at the next tick")
		public Boolean fastLogin = true;

		@Opt(name = "Threaded World Gen", desc = "Builds new terrain ahead on other threads")
		public Boolean threadedWorldGen = true;

		@Opt(name = "World Gen Threads", desc = "Terrain threads for Threaded World Gen", min = 1, max = 4, restart = true)
		public Integer worldGenThreads = 2;

		@Opt(name = "Threaded Lighting", desc = "Lights the world while the main thread idles")
		public Boolean threadedLighting = true;

		@Opt(name = "Lighting Budget", desc = "Main-thread light time per frame or tick, ms", min = 1, max = 20)
		public Integer lightingBudget = 2;

		@Opt(name = "Chunk Load-Ahead", desc = "Loads chunks before you reach them, a few a tick")
		public Boolean chunkLoadAhead = true;

		@Opt(name = "Chunk Budget", desc = "Load-ahead time per tick, ms", min = 1, max = 20)
		public Integer chunkBudget = 3;

		@Opt(name = "Offset World Tick", desc = "Block and chunk ticks run a frame after entities")
		public Boolean offsetWorldTick = true;

		@Opt(name = "Max Ticks Per Frame", desc = "Slows the game instead of stuttering; 10 = vanilla", min = 1, max = 10)
		public Integer maxTicksPerFrame = 2;

		@Opt(name = "Unload Far Chunks", desc = "Singleplayer frees chunks well beyond the view distance, as a server does")
		public Boolean unloadFarChunks = true;

		@Opt(name = "Skip Unchanged Light", desc = "No relight when a block is swapped for one that lets the same light through")
		public Boolean skipUnchangedLight = true;

		@Opt(name = "No Join Catch-Up", desc = "The time spent loading into a world is not made up with extra ticks right after")
		public Boolean noJoinCatchUp = true;

		@Opt(name = "Skip Join GC", desc = "Joining a world skips vanilla's full garbage collection (50-275 ms in the join tick)")
		public Boolean skipJoinGc = true;

		@Opt(name = "Hitch Log", desc = "Logs what every frame over 25 ms was spent on")
		public Boolean hitchLog = false;

		@Opt(name = "Server Chunk Queue", desc = "Server: players' chunks load nearest first, on a time budget, between ticks")
		public Boolean serverChunkQueue = true;

		@Opt(name = "Server Tick Log", desc = "Server: logs tick times and chunk work every 10 s")
		public Boolean serverTickLog = false;

		@Opt(name = "Quiet Liquid Settling", desc = "Server: flowing lava or water turning still is not sent to players; nothing they see changes")
		public Boolean quietLiquidSettling = true;

		@Opt(name = "Random Tick Sections", desc = "Random ticks skip 16-block layers with nothing that ticks; same rates, a third of a busy server tick saved")
		public Boolean randomTickSections = true;
	}

	// ================================================================ Interface

	/** From UniTweaks (User Interface), MojangFix and BetaTweaks. Video Settings live in {@link Graphics#video}. */
	public static final class Interface {
		@Cat(name = "Version Text", desc = "The version string drawn in the corner")
		public final VersionText versionText = new VersionText();

		@Opt(name = "Show Quit Button", desc = "Adds a quit button to the title screen", source = Mods.UNITWEAKS)
		public Boolean showQuitButton = true;

		@Opt(name = "Improved Controls Menu", desc = "Scrollable, wider keybind list", source = Mods.UNITWEAKS)
		public Boolean improvedControlsMenu = true;

		@Opt(name = "Hide Achievement Toast", desc = "Stops the achievement popup appearing", source = Mods.UNITWEAKS)
		public Boolean hideAchievementToast = false;

		@Opt(name = "Achievements Done Returns To Menu", desc = "Instead of unpausing the game", source = Mods.UNITWEAKS)
		public Boolean achievementBackToMenu = true;

		// Off by default: a front-facing camera is a new mode b1.7.3 never had, not a fix, and it sits
		// in the middle of the vanilla F5 cycle where it would surprise someone who never asked for it.
		@Opt(name = "Front View Third Person", desc = "Adds a front view to F5; Hide HUD also hides the crosshair in third person", source = Mods.UNITWEAKS)
		public Enums.FrontView frontViewThirdPerson = Enums.FrontView.DISABLED;
	}

	/**
	 * From UniTweaks (Video Settings).
	 *
	 * <p>Each of these gates whether RetroTweaks controls the named value AT ALL ({@code
	 * ModOptions.enabled}), not whether a control for it is drawn; the Graphics tab greys its row out
	 * with the same flag.
	 *
	 * <p>Renaming a field changes its JSON key in {@code retrotweaks.json}: the old key is read as
	 * absent and the option silently resets to its default. There is no automatic migration.
	 */
	public static final class VideoSettings {
		@Opt(name = "Brightness Override", desc = "Lets RetroTweaks control screen brightness beyond vanilla's own toggle", source = Mods.UNITWEAKS)
		public Boolean brightnessOverride = true;

		@Opt(name = "Cloud Height Override", desc = "Lets RetroTweaks draw clouds at a custom height", source = Mods.UNITWEAKS)
		public Boolean cloudHeightOverride = true;

		@Opt(name = "Clouds Toggle", desc = "Lets RetroTweaks turn clouds off entirely", source = Mods.UNITWEAKS)
		public Boolean cloudsToggle = true;

		@Opt(name = "Fog Density Override", desc = "Lets RetroTweaks control how far fog reaches", source = Mods.UNITWEAKS)
		public Boolean fogDensityOverride = true;

		@Opt(name = "FOV Override", desc = "Lets RetroTweaks add an FOV offset, and a Zoom key", source = Mods.UNITWEAKS)
		public Boolean fovOverride = true;

		@Opt(name = "GUI Scale Override", desc = "Lets RetroTweaks reach a GUI scale vanilla's four fixed steps cannot", source = Mods.UNITWEAKS)
		public Boolean guiScaleOverride = true;

		// RetroDragon is deliberately not a source here: it only owns the numeric fps caps, while the
		// VSync stop (a driver swap interval) keeps working under it. Naming it as a source would
		// grey the whole control out and make VSync unreachable.
		@Opt(name = "FPS Limit Override", desc = "Caps the frame rate finer than vanilla's three steps, on either backend",
			source = Mods.UNITWEAKS)
		public Boolean fpsLimitOverride = true;

		@Opt(name = "Render Distance Override", desc = "Lets RetroTweaks raise render distance past vanilla's four steps", source = Mods.UNITWEAKS)
		public Boolean renderDistanceOverride = true;

		@Opt(name = "Vanilla Far Fog Values", desc = "Keeps b1.7.3 fog when render distance is raised", source = Mods.UNITWEAKS)
		public Boolean vanillaFarValues = false;
	}

	/** From UniTweaks (Version Text). Default flipped to off - see the README. */
	public static final class VersionText {
		@Opt(name = "Show Version Text Ingame", source = Mods.UNITWEAKS)
		public Boolean showVersionTextIngame = false;

		@Opt(name = "Unlicensed Copy", desc = "Appends the vanilla unlicensed-copy notice", source = Mods.UNITWEAKS)
		public Boolean unlicensedCopy = false;

		@Opt(name = "Enable Custom Version Text", source = Mods.UNITWEAKS)
		public Boolean enableCustomVersionText = false;

		@Opt(name = "Custom Version Text", source = Mods.UNITWEAKS)
		public String customVersionText = "Minecraft Beta 1.7.3 (RetroTweaks)";
	}

	// ================================================================ HUD

	/** From HudTweaks, UniTweaksTelsAddons (debug overlay) and MojangFix (debug screen). */
	public static final class Hud {
		@Cat(name = "HUD Positions", desc = "Move the hotbar, bars and messages")
		public final HudPositions positions = new HudPositions();

		@Cat(name = "Debug Overlay", desc = "Extra lines on the F3 screen")
		public final DebugOverlay debug = new DebugOverlay();

		// 100 = vanilla, 10 = 1s (the mixin doubles this to ticks), so max = 600 is a full minute.
		@Opt(name = "Chat Message Fade Time", desc = "100 = vanilla, 10 = one second", min = 0, max = 600)
		public Integer chatFadeTime = 100;

		@Opt(name = "Disable Crosshair")
		public Boolean disableCrosshair = false;

		@Opt(name = "Disable Vignette")
		public Boolean disableVignette = false;

		@Opt(name = "Draw Xbox X And Y Buttons", desc = "Console-style prompts on the hotbar")
		public Boolean drawXboxXAndYButtons = false;

		@Opt(name = "Hotbar Block Rendering Fix", desc = "Stops held blocks drawing over messages")
		public Boolean enableHotbarBlockRenderingFix = true;

		@Opt(name = "Hotbar Item Selection Tooltips", desc = "Names the item as you scroll the hotbar")
		public Boolean enableHotbarItemSelectionTooltips = false;

		// Ticks directly (20/s), no doubling: 40 = 2s, max = 200 is 10s.
		@Opt(name = "Hotbar Item Selection Fade Time", desc = "40 = default", min = 0, max = 200)
		public Integer hotbarItemSelectionFadeTime = 40;
	}

	/** From HudTweaks. */
	public static final class HudPositions {
		// Declared first so the six sections it gates (@Cat(gateOption=...)) sit right beneath it:
		// only one group of them is ever read (see InGameHudMixin.retrotweaks$render).
		@Opt(name = "HUD Positioning System", desc = "Controls which section below is used")
		public Enums.HudPositioning hudPositioningSystem = Enums.HudPositioning.SIMPLE;

		@Cat(name = "Simple Position", desc = "Moves the whole HUD as one block",
			gateOption = "hudPositioningSystem", gateValues = "SIMPLE")
		public final HudElement simple = new HudElement();

		@Cat(name = "Advanced: Hotbar", gateOption = "hudPositioningSystem", gateValues = "ADVANCED")
		public final HudElement hotbar = new HudElement();
		@Cat(name = "Advanced: Health Bar", gateOption = "hudPositioningSystem", gateValues = "ADVANCED")
		public final HudElement hearts = new HudElement();
		@Cat(name = "Advanced: Armor Bar", gateOption = "hudPositioningSystem", gateValues = "ADVANCED")
		public final HudElement armor = new HudElement();
		@Cat(name = "Advanced: Oxygen Bar", gateOption = "hudPositioningSystem", gateValues = "ADVANCED")
		public final HudElement oxygen = new HudElement();
		@Cat(name = "Advanced: Overlay Message", gateOption = "hudPositioningSystem", gateValues = "ADVANCED")
		public final HudElement overlayMessage = new HudElement();

		@Opt(name = "Overlay Messages Below Hotbar", desc = "Vertical offset for overlay text only")
		public Boolean putOverlayMessagesBelowHotbar = false;

		@Opt(name = "Status Bar Icons Below Hotbar", desc = "Vertical offset for the status bars only")
		public Boolean putStatusBarIconsBelowHotbar = false;
	}

	/** One positionable HUD element, shared by all six HUD sections. */
	public static final class HudElement {
		@Opt(name = "Visible")
		public Boolean visible = true;

		@Opt(name = "Horizontal Position")
		public Enums.HorizontalPosition horizontal = Enums.HorizontalPosition.CENTERED;

		// Offsets are in scaled-screen units (roughly 320-850 wide, 240-480 tall under AUTO gui scale).
		// +-256 keeps each step of the 192px slider track worth ~2.7 units, and the documented -32
		// for the Xbox layout falls on an exact slider pixel (224/512 * 192 = 84).
		@Opt(name = "Horizontal Offset", min = -256, max = 256)
		public Integer horizontalOffset = 0;

		@Opt(name = "Vertical Position")
		public Enums.VerticalPosition vertical = Enums.VerticalPosition.BOTTOM;

		@Opt(name = "Vertical Offset", desc = "Bottom with -32 matches the Xbox layout", min = -256, max = 256)
		public Integer verticalOffset = 0;
	}

	/** From UniTweaksTelsAddons, HudTweaks and MojangFix. */
	public static final class DebugOverlay {
		@Opt(name = "Coordinate Display", desc = "Hide or scramble coordinates for streaming")
		public Enums.CoordinateDisplay coordinateDisplay = Enums.CoordinateDisplay.SHOW;

		@Opt(name = "Show Biome")
		public Boolean showBiome = true;

		@Opt(name = "Show Day Counter")
		public Boolean showDayCounter = true;

		@Opt(name = "Show Hours Played")
		public Boolean showHoursPlayed = true;

		@Opt(name = "Show Light Level", desc = "Measured at the player's eye level")
		public Boolean showLightLevel = true;

		@Opt(name = "Show Slime Chunk")
		public Boolean showSlimeChunk = true;

		@Opt(name = "Show World Seed")
		public Boolean showWorldSeed = true;

		@Opt(name = "Additions Y Offset", min = -4096, max = 4096)
		public Integer additionsYOffset = 0;

		@Opt(name = "Disable Entity ID Tags", desc = "Hides the id text above entities", source = Mods.UNITWEAKS)
		public Boolean disableEntityIdTags = true;

		@Opt(name = "Modern Debug Graph", desc = "Adds the pie chart and frame graph")
		public Boolean enableDebugGraph = true;

		@Opt(name = "Debug Graph Needs Shift+F3", desc = "Off = the graph key alone toggles it")
		public Boolean debugGraphModernToggle = true;
	}

	// ================================================================ Inventory

	/** From InventoryTweaks, MouseTweaks and Glass Inventory Tweaks. */
	public static final class Inventory {
		@Cat(name = "Crafting Result", desc = "Shortcuts on the crafting output slot")
		public final CraftingResult crafting = new CraftingResult();

		@Cat(name = "Modern Clicking", desc = "Bring container clicks up to modern parity")
		public final ModernClicking modern = new ModernClicking();

		@Cat(name = "Click And Drag", desc = "Drag to distribute or collect items")
		public final ClickDrag drag = new ClickDrag();

		@Cat(name = "Scroll Wheel", desc = "Scroll over a slot to move items")
		public final ScrollWheel scroll = new ScrollWheel();

		@Opt(name = "Use 2x2 Grid As Inventory", desc = "The player crafting grid keeps its contents")
		public Boolean craftingGridAsInventory = false;
	}

	/** From InventoryTweaks. */
	public static final class CraftingResult {
		@Opt(name = "[Ctrl-Click] Crafting", desc = "Craft one stack into the inventory")
		public Boolean ctrlClickCrafting = true;

		@Opt(name = "[Right-Click] Crafting", desc = "Craft one stack onto the cursor")
		public Boolean rightClickCrafting = true;

		@Opt(name = "[Shift-Click] Crafting", desc = "Craft as many as will fit")
		public Boolean shiftClickCrafting = true;

		@Opt(name = "Stop [Shift-Click] When Item Changes", desc = "Shift crafting sticks to one item type")
		public Boolean stopShiftClickWhenItemChanges = true;
	}

	/** From InventoryTweaks and Glass Inventory Tweaks. */
	public static final class ModernClicking {
		@Opt(name = "[Shift-Click] Into Armor Slots")
		public Boolean shiftClickIntoArmorSlots = true;

		@Opt(name = "[Shift-Click] Into Furnaces")
		public Boolean shiftClickIntoFurnaces = true;

		@Opt(name = "Double [Left-Click] Collects Stack", desc = "Sweeps matching items onto the cursor")
		public Boolean doubleClickCollect = true;

		@Opt(name = "[Shift + Double-Click] Moves All", desc = "Holding a stack: moves every stack of that kind across")
		public Boolean shiftDoubleClickMoveAll = true;

		@Opt(name = "[Number Keys] Swap To Hotbar", desc = "Hover a slot or hold an item")
		public Boolean numberKeyHotbarSwap = true;

		@Opt(name = "[Drop Key] Drops Hovered Item", desc = "Only when the cursor is empty")
		public Boolean dropKeyInInventory = true;

		@Opt(name = "[Ctrl + Drop Key] Drops Whole Stack")
		public Boolean ctrlDropWholeStack = true;

		@Opt(name = "[Shift-Click] Into Dispensers", desc = "Server must run RetroTweaks too")
		public Boolean multiplayerShiftClickDispensers = false;

		@Opt(name = "[Shift-Click] Slot Priority", desc = "Hotbar/armor first in chests and crafting tables")
		public Boolean prioritySlotShiftClick = true;
	}

	/** From InventoryTweaks and MouseTweaks, which shipped overlapping copies of these. */
	public static final class ClickDrag {
		@Opt(name = "Enable [Left-Click + Drag]", desc = "Spread the held stack evenly")
		public Boolean leftClickDrag = true;

		@Opt(name = "Enable [Right-Click + Drag]", desc = "Drop one item per slot")
		public Boolean rightClickDrag = true;

		@Opt(name = "Drag Graphics", desc = "Highlight every slot the drag has crossed")
		public Boolean dragGraphics = true;

		@Opt(name = "Prefer [Shift-Click] Over [LMB + Drag]")
		public Boolean lmbPreferShiftClick = true;

		@Opt(name = "Prefer [Shift-Click] Over [RMB + Drag]")
		public Boolean rmbPreferShiftClick = true;

		@Opt(name = "Empty Cursor [Shift + LMB + Drag]", desc = "Shift-clicks items of any type")
		public Boolean lmbDragShiftClickAny = true;

		@Opt(name = "Held Item [Shift + LMB + Drag]", desc = "Shift-clicks items of the held type")
		public Boolean lmbDragShiftClickHeld = true;

		@Opt(name = "[RMB + Drag] Over Filled Slots", desc = "Tops slots up while dragging")
		public Boolean rmbDragOverFilledSlots = false;

		@Opt(name = "[LMB + Drag] Picks Up Items", desc = "Sweep the cursor to collect")
		public Boolean lmbDragPickUp = true;
	}

	/** From InventoryTweaks, MouseTweaks and Glass Inventory Tweaks. */
	public static final class ScrollWheel {
		@Opt(name = "[Scroll Wheel] Move Between Inventories", desc = "MouseTweaks' wheel tweak; works in multiplayer")
		public Boolean inventoryTransferScroll = true;

		@Opt(name = "Between-Inventory Scroll Direction", desc = "Which way the wheel sends items")
		public Enums.WheelDirection transferScrollDirection = Enums.WheelDirection.NORMAL;

		@Opt(name = "Between-Inventory Search Order", desc = "Which end of the other inventory is drained first")
		public Enums.WheelSearchOrder transferScrollSearchOrder = Enums.WheelSearchOrder.LAST_TO_FIRST;

		@Opt(name = "Enable Scroll Wheel Tweaks", desc = "Cursor/slot transfer; used when holding a stack, singleplayer only")
		public Boolean enableScrollWheelTweaks = true;

		@Opt(name = "Invert Cursor/Slot Direction")
		public Boolean invertCursorSlotDirection = false;

		@Opt(name = "[Scroll Wheel] Slot Priority", desc = "Peels one item toward the best slot instead; singleplayer only")
		public Boolean priorityRoutedScroll = false;
	}

	// ================================================================ Gameplay

	/** From MiscTweaks. Restart required for all of these - they change items at construction. */
	public static final class Equipment {
		@Opt(name = "Bows Have Durability", desc = "384 uses, as in modern Minecraft")
		public Boolean bowsHaveDurability = false;

		@Opt(name = "Equalize Base Armor Durability", desc = "Every slot of a material lasts the same")
		public Boolean equalizeBaseArmorDurability = false;

		@Opt(name = "Modern Armor Defense Points", desc = "Protection varies by material")
		public Boolean modernArmorDefensePoints = false;
	}

	/** From GameplayEssentials, UniTweaks (Gameplay), BetaTweaks and AnnoyanceFix. */
	public static final class Gameplay {
		@Cat(name = "Old Features", desc = "Behaviour from earlier versions, all off by default")
		public final OldFeatures oldFeatures = new OldFeatures();

		@Cat(name = "Equipment", desc = "Armor and bows; restart required")
		public final Equipment equipment = EQUIPMENT;

		@Opt(name = "Shift Placing", desc = "Place blocks against interactive blocks", source = Mods.UNITWEAKS)
		public Boolean shiftPlacing = true;

		@Opt(name = "Shift Placing Blacklist", desc = "Block ids that keep their sneak action", source = Mods.UNITWEAKS)
		public Integer[] shiftPlacingBlacklist = new Integer[0];

		@Opt(name = "Disable Block Interactions Keybind", desc = "Multiplayer always uses sneak")
		public Boolean disableBlockInteractionsKeybind = true;

		@Opt(name = "Right-Click To Equip Armor", source = Mods.UNITWEAKS)
		public Boolean rightClickEquipArmor = true;

		@Opt(name = "No Food Wastage", desc = "Cannot eat at full health", source = Mods.UNITWEAKS)
		public Boolean disableEatingAtMaxHealth = false;

		@Opt(name = "Pick Block From Inventory", desc = "Searches the whole inventory, not just the hotbar", source = Mods.UNITWEAKS)
		public Boolean pickBlockFromInventory = true;

		// source = UNITWEAKS: UniTweaks' pickblockfix rewrites the picked id at the IDENTICAL
		// injection point (@ModifyVariable at the same field read in handlePickBlock), so the two
		// cannot layer. MinecraftPickBlockMixin stands down with this option and UniTweaksBridge
		// drives UniTweaks' bugfixes.pickBlockFix from this row instead; what UniTweaks' version does
		// not cover (boat/minecart/painting picking, the extra block->item table) is lost there.
		@Opt(name = "Pick Block Fixes", desc = "Makes more blocks pickable", source = Mods.UNITWEAKS)
		public Boolean pickBlockFixes = true;

		// source = UNITWEAKS with no bridge binding, so the row greys out: with UniTweaks installed
		// both of this option's consumers (MinecraftPickBlockMixin and PlayerInventoryPickBlockMixin)
		// stand down, and UniTweaks' pick block has no equivalent knob to hand the value to.
		@Opt(name = "Pick Block Behavior", source = Mods.UNITWEAKS)
		public Enums.PickBlock pickBlockBehavior = Enums.PickBlock.CHECK_META;

		@Opt(name = "Step Assist", desc = "Step up a full block without jumping", source = Mods.UNITWEAKS)
		public Boolean stepAssist = false;

		@Opt(name = "Fence Jumping", desc = "Needs the fence bounding box fix on", source = Mods.UNITWEAKS)
		public Boolean fenceJumping = false;

		@Opt(name = "Bed Behavior When Used")
		public Enums.BedBehavior bedBehavior = Enums.BedBehavior.VANILLA;

		@Opt(name = "Disable Sleep Mob Spawning", desc = "Sleeping no longer spawns the ambush", source = Mods.UNITWEAKS)
		public Boolean disableSleepSpawning = false;

		// Read once, when a world is first created (NewWorldMovementRulesMixin), to seed that world's
		// `sprinting`/`swimming` game rules; an existing world keeps whatever it saved. CLIENT scope
		// only so a server never dictates it: it is local to whoever creates the world (the
		// singleplayer client, or a dedicated server's own config).
		@Opt(name = "Enable Sprinting in New Worlds", desc = "New worlds start with the sprinting game rule on", scope = Scope.CLIENT)
		public Boolean sprintingInNewWorlds = false;

		@Opt(name = "Enable Swimming in New Worlds", desc = "New worlds start with the swimming game rule on", scope = Scope.CLIENT)
		public Boolean swimmingInNewWorlds = false;
	}

	/** From BetaTweaks and UniTweaks (Old Features). */
	public static final class OldFeatures {
		@Opt(name = "Allow Gaps In Ladders", source = Mods.UNITWEAKS)
		public Boolean allowGapsInLadders = false;

		@Opt(name = "Elevator Boats", desc = "Boats climb when pushed into a wall", source = Mods.UNITWEAKS)
		public Boolean elevatorBoats = false;

		@Opt(name = "Minecart Boosters", source = Mods.UNITWEAKS)
		public Boolean minecartBoosters = false;

		@Opt(name = "Hoe Grass For Seeds", source = Mods.UNITWEAKS)
		public Boolean hoeGrassForSeeds = false;

		@Opt(name = "Punch Sheep For Wool", source = Mods.UNITWEAKS)
		public Boolean punchSheepForWool = false;

		@Opt(name = "Punch TNT To Ignite", source = Mods.UNITWEAKS)
		public Boolean punchTntToIgnite = false;

		@Opt(name = "Punch Primed TNT To Defuse", source = Mods.UNITWEAKS)
		public Boolean punchTntToDefuse = false;

		@Opt(name = "Milk Squids")
		public Boolean milkSquids = false;

		@Opt(name = "Pigs Drop Brown Mushrooms")
		public Boolean pigsDropBrownMushrooms = false;

		// Here rather than beside the movement options: it is how an older version decided you were in a fluid.
		@Opt(name = "Enter Fluids By South-East Corner", desc = "Restores the pre-1.8 corner rule")
		public Boolean allowSouthEastRule = false;
	}

	// ================================================================ Blocks

	/** From AnnoyanceFix, GameplayEssentials, MiscTweaks and UniTweaks (Tweaks). */
	public static final class Blocks {
		@Cat(name = "Axe Effectivity", desc = "Restart required", source = Mods.UNITWEAKS)
		public final AxeEffectivity axes = new AxeEffectivity();

		@Cat(name = "Pickaxe Effectivity", desc = "Restart required", source = Mods.UNITWEAKS)
		public final PickaxeEffectivity pickaxes = new PickaxeEffectivity();

		@Cat(name = "Shovel Effectivity", desc = "Restart required")
		public final ShovelEffectivity shovels = new ShovelEffectivity();

		@Opt(name = "Fence Placement Fixes", desc = "Place fences on any side", source = Mods.UNITWEAKS)
		public Boolean fencePlacementFixes = true;

		@Opt(name = "Fence Shape Fixes", desc = "Bounding box follows the connections", source = Mods.UNITWEAKS)
		public Boolean fenceShapeFixes = true;

		@Opt(name = "Fences Connect To Blocks", source = Mods.UNITWEAKS)
		public Boolean fencesConnectBlocks = true;

		@Opt(name = "Pumpkin Placement Fixes", desc = "Pumpkins place like a normal block", source = Mods.UNITWEAKS)
		public Boolean pumpkinPlacementFixes = true;

		@Opt(name = "Slab Placement Fixes", desc = "Merge slabs into a double slab")
		public Boolean slabPlacementFixes = true;

		@Opt(name = "Stair Fixes", desc = "Stairs drop themselves and place correctly", source = Mods.UNITWEAKS)
		public Boolean stairFixes = true;

		@Opt(name = "Trapdoors Without Support", source = Mods.UNITWEAKS)
		public Boolean trapdoorsWithoutSupport = true;

		@Opt(name = "Pressure Plates On Fences", source = Mods.UNITWEAKS)
		public Boolean pressurePlatesOnFences = true;

		@Opt(name = "Sugar Cane On Sand", source = Mods.UNITWEAKS)
		public Boolean sugarCaneOnSand = true;

		@Opt(name = "Stackable Chests", desc = "Chests may sit directly on each other", source = Mods.UNITWEAKS)
		public Boolean stackableChests = true;

		@Opt(name = "Chests Open When Blocked", desc = "A block above no longer seals a chest")
		public Boolean chestsOpenWhenBlocked = false;

		@Opt(name = "Bookshelves Drop 3 Books", source = Mods.UNITWEAKS)
		public Boolean bookshelvesDropBooks = true;

		@Opt(name = "Cobweb Fixes", desc = "Shears and swords collect cobwebs")
		public Boolean cobwebFixes = true;

		@Opt(name = "Plant Replacement Fixes", desc = "Place blocks straight into tall grass")
		public Boolean plantReplacementFixes = true;

		@Opt(name = "Log Rotation", desc = "Off converts rotated logs back to oak")
		public Boolean logRotation = false;

		@Opt(name = "Player Placed Leaves Persist", desc = "Placed leaves stop decaying")
		public Boolean playerPlacedLeafPersistence = false;

		@Opt(name = "Glue Trapdoors With A Slimeball", desc = "Consumes the slimeball")
		public Boolean glueTrapdoorsWithSlimeballs = false;

		@Opt(name = "Color Signs With Dye", desc = "Consumes the dye")
		public Boolean colorSignsWithDye = false;

		@Opt(name = "Flint And Steel Fixes", desc = "No durability loss on a failed light", source = Mods.UNITWEAKS)
		public Boolean flintAndSteelFixes = true;

		@Opt(name = "Water Fixes", desc = "Sources form correctly next to falling water", source = Mods.UNITWEAKS)
		public Boolean waterFixes = true;

		@Opt(name = "Lava Fixes", desc = "Lava vanishes when its source is gone", source = Mods.UNITWEAKS)
		public Boolean lavaFixes = true;
	}

	/** From AnnoyanceFix. */
	public static final class AxeEffectivity {
		@Opt(name = "Workbench") public Boolean workbench = true;
		@Opt(name = "Noteblock") public Boolean noteblock = true;
		@Opt(name = "Wood Door") public Boolean woodDoor = true;
		@Opt(name = "Ladders") public Boolean ladders = true;
		@Opt(name = "Signs") public Boolean signs = true;
		@Opt(name = "Wood Pressure Plate") public Boolean woodPressurePlate = true;
		@Opt(name = "Jukebox") public Boolean jukebox = true;
		@Opt(name = "Wood Stairs") public Boolean woodStairs = true;
		@Opt(name = "Fence") public Boolean fence = true;
		@Opt(name = "Pumpkin") public Boolean pumpkin = true;
		@Opt(name = "Jack o' Lantern") public Boolean jackOLantern = true;
		@Opt(name = "Trapdoor") public Boolean trapdoor = true;
	}

	/** From AnnoyanceFix. */
	public static final class PickaxeEffectivity {
		@Opt(name = "Dispenser") public Boolean dispenser = true;
		@Opt(name = "Normal Rails") public Boolean normalRails = true;
		@Opt(name = "Detector Rails") public Boolean detectorRails = true;
		@Opt(name = "Golden Rails") public Boolean goldenRails = true;
		@Opt(name = "Furnace") public Boolean furnace = true;
		@Opt(name = "Lit Furnace") public Boolean furnaceLit = true;
		@Opt(name = "Cobblestone Stairs") public Boolean cobblestoneStairs = true;
		@Opt(name = "Stone Pressure Plate") public Boolean stonePressurePlate = true;
		@Opt(name = "Iron Door") public Boolean ironDoor = true;
		@Opt(name = "Redstone Ore") public Boolean redstoneOre = true;
		@Opt(name = "Lit Redstone Ore") public Boolean redstoneOreLit = true;
		@Opt(name = "Stone Button") public Boolean stoneButton = true;
		@Opt(name = "Bricks") public Boolean bricks = true;
		@Opt(name = "Mob Spawner") public Boolean mobSpawner = true;
	}

	/** From AnnoyanceFix and UniTweaksTelsAddons. */
	public static final class ShovelEffectivity {
		@Opt(name = "Soul Sand") public Boolean soulSand = true;
	}

	// ================================================================ Mobs

	/** From AnnoyanceFix, MiscTweaks, BetaTweaks and UniTweaks. */
	public static final class Mobs {
		@Cat(name = "Better Burning", desc = "Fire spreads between entities")
		public final BetterBurning betterBurning = new BetterBurning();

		@Cat(name = "Farmland Trampling")
		public final FarmlandTrampling trampling = new FarmlandTrampling();

		// Vanilla by default: defaults leave b1.7.3 behaving like b1.7.3 until asked otherwise.
		@Opt(name = "Boat Collision Behavior")
		public Enums.BoatCollision boatCollisionBehavior = Enums.BoatCollision.VANILLA;

		@Opt(name = "Boats Drop Themselves", source = Mods.UNITWEAKS)
		public Boolean boatDropFixes = true;

		@Opt(name = "Vehicle Logout/Login Fixes", desc = "Stops boats and carts eating you on relog")
		public Boolean vehicleLogoutLoginFixes = true;

		@Opt(name = "Expand Chicken Hitbox", desc = "Matches the modern hitbox", source = Mods.UNITWEAKS)
		public Boolean expandChickenHitbox = true;

		// Was "noWaterDarkening"; ConfigManager carries an old file's value over to this key.
		@Opt(name = "Improve Entity Darkening in Water", desc = "Mobs at the water's surface stay lit; deeper ones still darken")
		public Boolean improveEntityWaterDarkening = true;

		@Opt(name = "Pig Saddle Drop Fix", source = Mods.UNITWEAKS)
		public Boolean pigSaddleDropFix = true;

		@Opt(name = "Disable Colored Sheep Spawning", desc = "Sheep always spawn white")
		public Boolean disableColoredSheepSpawning = false;

		// An extra drop on top of the feathers, like the pigman option. Field names kept for saved configs.
		@Opt(name = "Zombies Drop An Extra Item")
		public Boolean zombieDropItem = false;

		@Opt(name = "Zombie Extra Drop")
		public Enums.ZombieDrop zombieDropChoice = Enums.ZombieDrop.FEATHER;

		@Opt(name = "Pigmen Drop An Extra Item")
		public Boolean pigmanDropItem = false;

		@Opt(name = "Pigman Extra Drop")
		public Enums.PigmanDrop pigmanDropChoice = Enums.PigmanDrop.COOKED_PORKCHOP;

		@Opt(name = "Ghast Fireballs Insta-Kill Ghasts")
		public Boolean ghastFireballsKillGhasts = false;
	}

	/**
	 * From UniTweaks (Better Burning).
	 *
	 * <p>{@link #enabled} governs the fire-spreading options below it, not the whole section:
	 * {@link #igniteEntitiesWithFlintAndSteel} is a self-contained item behaviour and is not gated by it.
	 */
	public static final class BetterBurning {
		// Here, not under Blocks: it is a mob interaction.
		@Opt(name = "Ignite Entities With Flint And Steel", desc = "Right-click a mob to set it alight", source = Mods.UNITWEAKS)
		public Boolean igniteEntitiesWithFlintAndSteel = false;

		@Opt(name = "Enable Better Burning", desc = "Master switch for the fire spreading below", source = Mods.UNITWEAKS)
		public Boolean enabled = false;

		@Opt(name = "Burning Skeletons Shoot Fire Arrows", source = Mods.UNITWEAKS)
		public Boolean skeletonsBurningArrows = true;

		@Opt(name = "Fire Arrow Chance", min = 0, max = 100, source = Mods.UNITWEAKS)
		public Integer skeletonBurningArrowChance = 70;

		@Opt(name = "Burning Arrows Set Entities On Fire", source = Mods.UNITWEAKS)
		public Boolean burningArrowsSetOnFire = true;

		@Opt(name = "Burning Entities Spread Fire", source = Mods.UNITWEAKS)
		public Boolean burningEntitySpread = true;

		@Opt(name = "Fire Spread Chance", min = 0, max = 100, source = Mods.UNITWEAKS)
		public Integer burningEntitySpreadChance = 30;
	}

	/** From MiscTweaks. */
	public static final class FarmlandTrampling {
		@Opt(name = "Disable Trampling Entirely", desc = "Nothing tramples farmland")
		public Boolean disableTrampling = false;

		@Opt(name = "No Trampling When Barefoot", desc = "Player without boots only")
		public Boolean noTramplingBarefoot = false;

		@Opt(name = "No Trampling With Leather Boots", desc = "Player in leather boots only")
		public Boolean noTramplingLeatherBoots = false;
	}

	// ================================================================ World

	/** From MiscTweaks, BetaTweaks and UniTweaks. */
	public static final class World {
		@Cat(name = "Explosions", desc = "What TNT, creepers and ghasts destroy")
		public final Explosions explosions = new Explosions();

		@Cat(name = "Fire")
		public final Fire fire = new Fire();

		@Cat(name = "Flora", desc = "Leaves, grass and bushes")
		public final Flora flora = new Flora();

		// Off by default: b1.7.3 sponges do nothing at all, so this is a new behaviour rather than a fix.
		@Opt(name = "Sponge Soaks Up Water", desc = "Clears a 5x5 cube when placed")
		public Boolean spongeSoaksUpWater = false;
	}

	/** From MiscTweaks. */
	public static final class Explosions {
		@Opt(name = "Block Drop Chance", desc = "0.0 = nothing drops, 1.0 = everything", min = 0, max = 1)
		public Float blockDropChance = 0.3F;

		@Opt(name = "Disable All Block Breaking")
		public Boolean disableAllBlockBreaking = false;

		@Opt(name = "Creepers Do Not Break Blocks")
		public Boolean disableCreeperBlockBreaking = false;

		@Opt(name = "Ghasts Do Not Break Blocks")
		public Boolean disableGhastBlockBreaking = false;

		@Opt(name = "Disable TNT Block Breaking")
		public Boolean disableTntBlockBreaking = false;

		@Opt(name = "Defuse TNT With Shears", desc = "Left-click primed TNT holding shears")
		public Boolean defuseTntWithShears = false;
	}

	/** From MiscTweaks and BetaTweaks. */
	public static final class Fire {
		@Opt(name = "Spread Fire Infinitely", desc = "Fire never burns out on its own")
		public Boolean infiniteFireSpread = false;

		@Opt(name = "Fire Spread Tick Rate", desc = "40 = beta default, 10 = alpha", min = 1, max = 36863)
		public Integer fireSpreadTickRate = 40;

		@Opt(name = "Snowballs Extinguish Fire")
		public Boolean snowballsExtinguishFire = false;

		@Opt(name = "Fire Turns Grass Into Dirt")
		public Boolean fireTurnsGrassIntoDirt = false;

		@Opt(name = "Ghast Explosions Cause Fire", desc = "Off removes the fire, not the explosion")
		public Boolean ghastExplosionsCauseFire = true;

		@Opt(name = "Lightning Causes Fire")
		public Boolean lightningCausesFire = true;
	}

	/** From MiscTweaks, BetaTweaks and UniTweaks. */
	public static final class Flora {
		@Opt(name = "Fast Leaf Decay", source = Mods.UNITWEAKS)
		public Boolean fastLeafDecay = false;

		@Opt(name = "Minimum Decay Time", desc = "Ticks", min = 1, max = 1200, source = Mods.UNITWEAKS)
		public Integer minimumDecayTime = 10;

		@Opt(name = "Maximum Decay Time", desc = "Ticks", min = 1, max = 1200, source = Mods.UNITWEAKS)
		public Integer maximumDecayTime = 25;

		@Opt(name = "Apple Drop Chance", desc = "0 = off, 0.5 = the modern 0.5% chance", min = 0, max = 1)
		public Float appleDropChance = 0.0F;

		// Covers the whole tall-plant variant feature: the sheared drop keeping its meta, the three
		// metas being real item subtypes (own sprite, name, tint), and placing back what was picked up.
		//
		// WORLD scope, and deliberately not sourced to UniTweaks: this changes what a block drops and
		// what an item places, so client and server must agree (else a placed fern becomes a dead shrub).
		@Opt(name = "Tall Grass Items", desc = "Fern, short grass and dead shrub are separate items")
		public Boolean tallGrassItems = true;

		// On by default: with Tall Grass Items above it is the only way to obtain short grass at all.
		@Opt(name = "Shears Collect Tall Grass", desc = "Short grass and dead shrubs; ferns below", source = Mods.UNITWEAKS)
		public Boolean shearsCollectTallGrass = true;

		// Separate from Shears Collect Tall Grass: wanting ferns is not wanting every grass patch as an
		// item. Drops RetroTweaks' own fern (block 31, meta 2) regardless of mod list; BHCreative's
		// separately registered fern, if present, simply exists alongside it.
		@Opt(name = "Shears Collect Ferns")
		public Boolean shearsCollectFern = true;

		@Opt(name = "Shears Collect Dead Bushes")
		public Boolean shearsCollectDeadBush = true;

		@Opt(name = "Dead Bushes Drop Sticks", desc = "Same chance as seeds from grass")
		public Boolean deadBushesDropSticks = false;

		@Opt(name = "Hide Long Grass", desc = "Reload the world to take effect")
		public Boolean hideLongGrass = false;

		@Opt(name = "Hide Dead Shrubs", desc = "Reload the world to take effect")
		public Boolean hideDeadShrubs = false;

		@Opt(name = "Disable Tall Grass Generation", source = Mods.UNITWEAKS)
		public Boolean disableTallGrassGeneration = false;

		@Opt(name = "Disable Dead Bush Generation", source = Mods.UNITWEAKS)
		public Boolean disableDeadBushGeneration = false;

		@Opt(name = "Beta 1.8 Leaves Rendering", source = Mods.UNITWEAKS)
		public Boolean beta18LeavesRendering = false;
	}

	// ================================================================ Recipes

	/** From MostlyModernRecipes, NowObtainableRecipes, GameplayEssentials, AnnoyanceFix and UniTweaks. */
	public static final class Recipes {
		@Cat(name = "Modern", desc = "Recipes as they are in modern Minecraft")
		public final ModernRecipes modern = new ModernRecipes();

		@Cat(name = "Tweaked", desc = "Recipes changed rather than modernised")
		public final TweakedRecipes tweaked = new TweakedRecipes();

		@Cat(name = "Obtainable", desc = "Craft things b1.7.3 gives no way to get")
		public final ObtainableRecipes obtainable = new ObtainableRecipes();

		@Cat(name = "Stack Sizes", desc = "Restart required")
		public final StackSizes stackSizes = new StackSizes();

		@Opt(name = "Enable Recipe Tweaks", desc = "Master switch for this whole section")
		public Boolean enableRecipes = true;

		@Opt(name = "More Wooden Items Burn As Fuel")
		public Boolean furnaceFuels = true;

		// Two switches: CraftingRecipeManagerMixin picks the flag from the class of the pair in the grid.
		@Opt(name = "Repair Weapons And Tools In The Crafting Grid", desc = "Combine two damaged tools of a kind")
		public Boolean toolRepair = true;

		@Opt(name = "Repair Armor In The Crafting Grid", desc = "Combine two damaged pieces of a kind")
		public Boolean armorRepair = true;
	}

	/** From MostlyModernRecipes and UniTweaks. */
	public static final class ModernRecipes {
		@Opt(name = "Shapeless Flint And Steel") public Boolean shapelessFlintAndSteel = true;
		@Opt(name = "Shapeless Mushroom Stew") public Boolean shapelessMushroomStew = true;
		@Opt(name = "Shapeless Chest Minecart") public Boolean shapelessChestMinecart = true;
		@Opt(name = "Shapeless Furnace Minecart") public Boolean shapelessFurnaceMinecart = true;
		@Opt(name = "Shapeless Sticky Piston") public Boolean shapelessStickyPiston = true;
		@Opt(name = "Books Require Leather") public Boolean booksRequireLeather = false;
		@Opt(name = "Wool Redyeing") public Boolean woolRedyeing = true;
		@Opt(name = "6 Slabs Per Craft") public Boolean sixSlabsPerCraft = true;
		@Opt(name = "Button Costs 1 Stone") public Boolean oneStonePerButton = true;
		@Opt(name = "Modern Fence Recipe", desc = "4 planks and 2 sticks make 3") public Boolean modernFenceRecipe = true;
		@Opt(name = "Snow Layer Recipe") public Boolean snowLayerRecipe = true;
		@Opt(name = "3 Ladders Per Craft") public Boolean threeLaddersPerCraft = true;
		@Opt(name = "3 Doors Per Craft") public Boolean threeDoorsPerCraft = true;
		@Opt(name = "3 Signs Per Craft") public Boolean threeSignsPerCraft = true;
		@Opt(name = "Modern Golden Apple", desc = "8 ingots, not 8 blocks") public Boolean modernGoldenApple = true;
	}

	/** From GameplayEssentials and UniTweaks. */
	public static final class TweakedRecipes {
		@Opt(name = "Shapeless Jack o' Lantern") public Boolean shapelessJackOLantern = true;
		@Opt(name = "Stairs Per Craft", min = 1, max = 16) public Integer stairsPerCraft = 4;
		@Opt(name = "Trapdoors Per Craft", min = 1, max = 8) public Integer trapdoorsPerCraft = 2;
	}

	/** From NowObtainableRecipes and UniTweaks. */
	public static final class ObtainableRecipes {
		@Opt(name = "Craftable Grass Block") public Boolean grass = false;
		@Opt(name = "Craftable Cobweb") public Boolean cobweb = false;
		@Opt(name = "Craftable Fire") public Boolean fire = false;
		@Opt(name = "Craftable Apple") public Boolean apple = false;
		@Opt(name = "Craftable Dead Bush") public Boolean deadBush = false;
		@Opt(name = "Craftable Sponge") public Boolean sponge = false;
		@Opt(name = "Craftable Ice") public Boolean ice = false;
		@Opt(name = "Craftable Double Stone Slab") public Boolean doubleSlab = false;
		@Opt(name = "Craftable Coal Ore", desc = "8 coal around a stone") public Boolean coalOre = false;
		@Opt(name = "Craftable Iron Ore") public Boolean ironOre = false;
		@Opt(name = "Craftable Gold Ore") public Boolean goldOre = false;
		@Opt(name = "Craftable Lapis Ore") public Boolean lapisOre = false;
		@Opt(name = "Craftable Diamond Ore") public Boolean diamondOre = false;
		@Opt(name = "Craftable Redstone Ore") public Boolean redstoneOre = false;
	}

	/** From UniTweaksTelsAddons. */
	public static final class StackSizes {
		@Opt(name = "Modern Wood Door Stack Size", desc = "64 instead of 1") public Boolean woodDoor = false;
		@Opt(name = "Modern Iron Door Stack Size", desc = "64 instead of 1") public Boolean ironDoor = false;
		@Opt(name = "Modern Sign Stack Size", desc = "16 instead of 1") public Boolean sign = false;
	}

	// ================================================================ Bugfixes

	/** From UniTweaks (Bugfixes), MojangFix, AnnoyanceFix and GameplayEssentials. */
	public static final class Bugfixes {
		@Opt(name = "Bit Depth Fix", desc = "24-bit buffer; fixes AMD banding", restart = true,
			source = {Mods.UNITWEAKS, Mods.RETRODRAGON}, scope = Scope.CLIENT)
		public Boolean bitDepthFix = true;

		@Opt(name = "Far Lands Jitter Fix", source = Mods.UNITWEAKS, scope = Scope.CLIENT)
		public Boolean farLandsJitterFix = true;

		@Opt(name = "Slime Split Fix", desc = "Slimes split even when killed outright", source = Mods.UNITWEAKS)
		public Boolean slimeSplitFix = true;

		@Opt(name = "Nightmare Pathfinding Fix", source = Mods.UNITWEAKS)
		public Boolean nightmarePathfindingFix = true;

		@Opt(name = "Multiplayer Entity Jitter Fix", source = Mods.UNITWEAKS, scope = Scope.CLIENT)
		public Boolean multiplayerEntityJitterFix = true;

		@Opt(name = "Boat Dismount Fix", desc = "Stops you falling through the boat", source = Mods.UNITWEAKS)
		public Boolean boatDismountFix = true;

		@Opt(name = "Sleeping Camera Rotation Fix", source = Mods.UNITWEAKS, scope = Scope.CLIENT)
		public Boolean sleepingCameraRotationFix = true;

		@Opt(name = "Wooden Slab Mining Fix", desc = "Mineable by hand and axe", source = Mods.UNITWEAKS)
		public Boolean woodenSlabMiningFix = true;

		@Opt(name = "Liquid Block Drop Fix", desc = "Torches under water still drop", source = Mods.UNITWEAKS)
		public Boolean liquidBlockDropFix = true;

		@Opt(name = "Bow Held Fix", desc = "Bows are held the right way round", source = Mods.UNITWEAKS, scope = Scope.CLIENT)
		public Boolean bowHeldFix = true;

		@Opt(name = "Leggings When Riding Fix", source = Mods.UNITWEAKS, scope = Scope.CLIENT)
		public Boolean leggingsWhenRidingFix = true;

		@Opt(name = "ItemStack Rendering Fix", desc = "Items no longer draw under container text", source = Mods.UNITWEAKS, scope = Scope.CLIENT)
		public Boolean itemstackRenderingFix = true;

		@Opt(name = "Fish Velocity Fix", desc = "Caught fish stop flying over your head")
		public Boolean fishVelocityFix = true;

		@Opt(name = "Furnace Lava Bucket Fix", desc = "The bucket comes back")
		public Boolean furnaceConsumeBucketFix = true;

		// StationAPI is a source too: its arsenic renderer replaces the dropped-item renderer wholesale,
		// so RetroTweaks cannot reach the size constant. A greyed row beats a live toggle that does nothing.
		@Opt(name = "Dropped Item Size Fix", source = {Mods.UNITWEAKS, Mods.STATIONAPI}, scope = Scope.CLIENT)
		public Boolean droppedItemSizeFix = true;

		@Opt(name = "Breaking Animation Fix", desc = "Renders on the bottom face too", source = Mods.UNITWEAKS, scope = Scope.CLIENT)
		public Boolean breakingAnimationFix = true;

		@Opt(name = "Death Screen Formatting Fix", source = Mods.UNITWEAKS, scope = Scope.CLIENT)
		public Boolean deathScreenFormattingFix = true;

		@Opt(name = "Death Screen Score Fix", desc = "Shows the real score, not a stale one", scope = Scope.CLIENT)
		public Boolean deathScreenScoreFix = true;

		@Opt(name = "Hotbar Rendering Fix", desc = "No white flash on Fast graphics", source = Mods.UNITWEAKS, scope = Scope.CLIENT)
		public Boolean hotbarRenderingFix = true;

		// Covers the texture AND the tint (vanilla tints grass, ferns and tall grass only when there is
		// a world to read a biome colour from, so as items they come out grey); see
		// client.render.TallPlantColorMixin and BlockRenderManagerMixin's grass-top section.
		//
		// Under StationAPI neither mixin is reached: its arsenic renderer tints a face only where the
		// MODEL declares a tintindex, so the fix is supplied by
		// assets/minecraft/stationapi/models/item/{grass_block,grass}.json plus the colour providers in
		// compat.stationapi.StationApiItemColors.
		//
		// The source = UNITWEAKS stand-down only reaches the MIXIN route (where UniTweaks' own fix
		// runs). The StationAPI route must follow the player's chosen value
		// (ConfigManager.chosenBoolean): UniTweaks' fix is dead code there, and a stood-down provider
		// leaves the shipped models untinted - a grey grass block item.
		@Opt(name = "Grass Item Rendering Fix", desc = "Right texture, plus the green tint vanilla forgets",
			source = Mods.UNITWEAKS, scope = Scope.CLIENT)
		public Boolean grassBlockItemFix = true;

		@Opt(name = "Multiplayer Mining Delay Fix", desc = "Some servers may consider this a hack", source = Mods.UNITWEAKS, scope = Scope.CLIENT)
		public Boolean miningDelayFix = false;

		@Opt(name = "Last Durability Point Fix", desc = "The final swing still drops the block", source = Mods.UNITWEAKS)
		public Boolean lastDurabilityFix = true;

		@Opt(name = "Fence Lighting Fix", source = Mods.UNITWEAKS, scope = Scope.CLIENT)
		public Boolean fenceLightingFix = true;

		@Opt(name = "Torch Bottom Face Fix", source = Mods.UNITWEAKS, scope = Scope.CLIENT)
		public Boolean torchBottomFaceFix = true;

		@Opt(name = "Minecart Stopping On Items Fix", scope = Scope.CLIENT)
		public Boolean minecartStoppingOnItemsFix = true;

		@Opt(name = "Slime Drop Fix", desc = "Small slimes drop slimeballs")
		public Boolean slimeDropFix = true;

		@Opt(name = "Stats Checksum Fix", desc = "Lets mods reorganise the stats file")
		public Boolean disableStatsChecksumVerification = true;

		@Opt(name = "Powered Rail Placement Fix", desc = "A powered rail placed next to power turns on at once")
		public Boolean poweredRailPlacementFix = true;

		@Opt(name = "Chunk Border Light Fix", desc = "Light cut off by a chunk not loaded yet is finished when it loads; no black overhangs")
		public Boolean chunkBorderLightFix = true;
	}

	// ================================================================ Scoring

	/**
	 * From WhatAreYouScoring.
	 *
	 * <p>The two display modes are declared FIRST, with the sections they gate directly under them:
	 * the counters tick along either way, but nothing is shown until a mode leaves Vanilla. The two
	 * Custom sections carry a {@link Cat#gateOption()} so they grey out when their mode is not Custom.
	 */
	public static final class Scoring {
		// Vanilla by default, like the HUD mode beside it: the death screen stays "Score: n" until asked.
		@Opt(name = "Death Screen Display Mode", desc = "Vanilla leaves the death screen untouched")
		public Enums.ScoreDisplay deathScoreDisplayMode = Enums.ScoreDisplay.VANILLA;

		@Opt(name = "In Game HUD Display Mode", desc = "Vanilla draws no score on the HUD")
		public Enums.ScoreDisplay hudScoreDisplayMode = Enums.ScoreDisplay.VANILLA;

		@Cat(name = "Custom Death Screen Display", desc = "Which scores the Custom death screen lists",
			gateOption = "deathScoreDisplayMode", gateValues = "CUSTOM")
		public final ScoreDisplayParts customDeathDisplay = new ScoreDisplayParts();

		@Cat(name = "Custom HUD Display", desc = "Which scores the Custom HUD line lists",
			gateOption = "hudScoreDisplayMode", gateValues = "CUSTOM")
		public final ScoreDisplayParts customHudDisplay = new ScoreDisplayParts();

		@Cat(name = "Basic Score") public final BasicScore basic = new BasicScore();
		@Cat(name = "Days Score") public final DaysScore days = new DaysScore();
		@Cat(name = "404 Challenge Score") public final Challenge404 challenge404 = new Challenge404();

		// Off by default: three extra pages push the vanilla page behind < > navigation. The pages
		// exist either way (registered, progress tracked) and are reached through the game menu's
		// "WAYS Achievements..." button instead. See AchievementPage.setHidden.
		@Opt(name = "WAYS Pages On Achievements Screen", desc = "Adds the three WAYS pages beside the vanilla one",
			requires = Mods.RETROAPI)
		public Boolean waysAchievementPages = false;

		// Uses RetroAPI's achievement registry - see ScoreAchievements.
		@Opt(name = "Show Score On Scoring Achievement", desc = "On the WAYS achievement pages",
			requires = Mods.RETROAPI)
		public Boolean showScoreOnAchievement = true;

		@Opt(name = "Difficulty Score Multiplier On Death", desc = "Hard=0, Normal=0.5, Easy=0.75, Peaceful=1")
		public Boolean difficultyDeathMultiplier = false;
	}

	/** From WhatAreYouScoring. */
	public static final class ScoreDisplayParts {
		@Opt(name = "Show Basic Score") public Boolean basic = true;
		@Opt(name = "Show Days Score") public Boolean days = false;
		@Opt(name = "Show 404 Challenge Score") public Boolean challenge404 = false;
	}

	/** From WhatAreYouScoring. */
	public static final class BasicScore {
		@Opt(name = "Enable Basic Scoring", desc = "Reload the world to take effect") public Boolean enabled = true;
		@Opt(name = "+1 Per Block Placed") public Boolean onBlockPlaced = true;
		@Opt(name = "+1 Per Block Removed") public Boolean onBlockRemoved = true;
		@Opt(name = "+1 Per Monster Killed") public Boolean onMonsterKilled = true;
		@Opt(name = "+1 Per Passive Mob Killed") public Boolean onPassiveKilled = true;
	}

	/** From WhatAreYouScoring. */
	public static final class DaysScore {
		@Opt(name = "Enable Days Scoring", desc = "Reload the world to take effect") public Boolean enabled = true;
		@Opt(name = "+1 Per Day Survived") public Boolean perDay = true;
		@Opt(name = "+25 Per 100 Days") public Boolean per100Days = false;
		@Opt(name = "+100 Per 365 Days") public Boolean perYear = false;
	}

	/** From WhatAreYouScoring. */
	public static final class Challenge404 {
		@Opt(name = "Enable 404 Challenge Scoring", desc = "Reload the world to take effect") public Boolean enabled = false;
		@Opt(name = "Hard Mode Multiplier") public Boolean hardModeMultiplier = true;
		@Opt(name = "Never Sleep/Armor Gives Points", desc = "Off makes failing subtract instead") public Boolean positiveNeverSleepWearArmor = true;
		@Opt(name = "Score Mob Kills") public Boolean scoreMobKills = true;
	}

	// ================================================================ Fishing & Food

	/** From FishinFoodTweaks. */
	public static final class FishingAndFood {
		@Opt(name = "Random Fish Sizes")
		public Boolean randomFishSizes = true;

		@Opt(name = "Water Surface Affects Catch", desc = "Bigger water gives bigger fish")
		public Boolean calculateWaterSurfaceSize = true;

		@Opt(name = "Enable Oceanic Fish", desc = "Raises the max fish size from 70 to 110")
		public Boolean biggerFish = false;

		@Opt(name = "Fish Healing Tooltip")
		public Boolean fishHealingTooltip = false;

		@Opt(name = "Food Healing Tooltips")
		public Boolean foodHealingTooltips = false;

		@Opt(name = "Enable Non-vanilla Fish", desc = "Four extra fish species, caught alongside the vanilla two",
			requires = Mods.RETROAPI)
		public Boolean nonVanillaFish = false;
	}

	// ================================================================ Sounds

	/**
	 * From UniTweaks (More Sounds) and MiscTweaks.
	 *
	 * <p>Sounds b1.7.3 never plays are ADDITIONS, so they default to off.
	 */
	public static final class Sounds {
		@Opt(name = "More Sounds", desc = "Tool breaking, shearing, eating and more", source = Mods.UNITWEAKS)
		public Boolean moreSounds = false;

		@Opt(name = "Chest Sounds", source = Mods.UNITWEAKS)
		public Enums.ChestSounds chestSounds = Enums.ChestSounds.NONE;

		// Telvarost's own sounds, each switchable apart from the feature that causes it.
		@Opt(name = "Trapdoor Glue Sound", desc = "Slime sound when a slimeball glues one shut")
		public Boolean trapdoorGlueSound = false;

		@Opt(name = "Trapdoor Refusal Sound", desc = "Thud when a glued trapdoor refuses to open")
		public Boolean trapdoorRefusalSound = false;

		@Opt(name = "Slab Merge Sound", desc = "Placement sound when two slabs merge into a double")
		public Boolean slabMergeSound = false;

		@Opt(name = "Explosion Sound Without Blocks", desc = "Keeps the boom when an explosion breaks nothing")
		public Boolean explosionSoundWithoutBlocks = true;

		// Applied through RetroAPI's RetroSoundCategory.AMBIENT (wired in RetroTweaksClient): vanilla cave
		// ambience plus whatever mods tag as ambient (MAtmos birds, wind, ...). Rain and thunder are not in it.
		@Opt(name = "Ambient Sounds", desc = "Birds, wind, caves and other ambience")
		public Boolean ambientSounds = true;

		@Opt(name = "Ambient Volume", desc = "Percent of the sound volume", min = 0, max = 100)
		public Integer ambientVolume = 100;

		// Beta's paulscode engine has 28 channels; once they are full every new sound cuts one that is still
		// playing (machine loops are priority, so rain, steps and water fight over what is left).
		@Opt(name = "More Sound Channels", desc = "247 sound + 8 streaming channels like modern, instead of 28 + 4: no more cut-off sounds near machines", restart = true)
		public Boolean moreSoundChannels = true;

		@Opt(name = "Merge Duplicate Sounds", desc = "The same sound at the same spot started twice within 50 ms plays once")
		public Boolean mergeDuplicateSounds = true;
	}

	// ================================================================ Textures

	/**
	 * Options purely about how things are textured. The cobblestone and spawn-egg options lived under Blocks
	 * until connected textures arrived; ConfigManager moves a value the player had set.
	 */
	public static final class Textures {
		// Pushed to RetroAPI's RetroCtm each client tick (RetroTweaksClient); a change re-meshes the world.
		@Opt(name = "Connected Textures", desc = "Glass, panes, bookshelves and sandstone join up; OptiFine CTM packs too", scope = Scope.CLIENT)
		public Boolean connectedTextures = true;

		// Applied live by feature.render.OldCobblestone (client tick); only touches the default pack's tile.
		@Opt(name = "Use Old Cobblestone Texture", desc = "The Beta 1.6 cobblestone, default pack only", scope = Scope.CLIENT)
		public Boolean oldCobblestoneTexture = true;

		// Read every frame by RetroAPI's ClassicSpawnEggs (hooked in RetroTweaksClient), so it applies live.
		@Opt(name = "Old Spawn Egg Textures", desc = "Two-colour eggs, as before 1.21.5", scope = Scope.CLIENT)
		public Boolean oldSpawnEggTextures = true;
	}

	// ================================================================ Particles

	/** The two behaviour fixes are RetroTweaks' own; the per-type switches are from UniTweaksTelsAddons. */
	public static final class Particles {
		@Opt(name = "Particles Don't Darken Inside Blocks", desc = "Lit from the open side, as in modern versions")
		public Boolean neighborLighting = true;

		@Opt(name = "Particle Block Collision", desc = "Pushed out of blocks instead of drifting through")
		public Boolean blockCollision = true;

		@Opt(name = "Disable All Particles") public Boolean disableAll = false;
		@Opt(name = "Disable Water Bubbles") public Boolean bubble = false;
		@Opt(name = "Disable Smoke") public Boolean smoke = false;
		@Opt(name = "Disable Large Smoke") public Boolean largeSmoke = false;
		@Opt(name = "Disable Note") public Boolean note = false;
		@Opt(name = "Disable Portal") public Boolean portal = false;
		@Opt(name = "Disable Explosion") public Boolean explosion = false;
		@Opt(name = "Disable Flame") public Boolean flame = false;
		@Opt(name = "Disable Lava Embers") public Boolean lava = false;
		@Opt(name = "Disable Footsteps") public Boolean footstep = false;
		@Opt(name = "Disable Water Splash") public Boolean splash = false;
		@Opt(name = "Disable Redstone Dust") public Boolean redDust = false;
		@Opt(name = "Disable Snowballs") public Boolean snowball = false;
		@Opt(name = "Disable Snow Shovel") public Boolean snowShovel = false;
		@Opt(name = "Disable Slime") public Boolean slime = false;
		@Opt(name = "Disable Hearts") public Boolean heart = false;
	}

	// ================================================================ Multiplayer

	/** From MojangFix and UniTweaks. RetroAuth supersedes the skin and session options. */
	public static final class Multiplayer {
		@Opt(name = "TCP No Delay", desc = "Lower latency, slightly more packets", source = Mods.UNITWEAKS)
		public Boolean tcpNoDelay = true;

		@Opt(name = "Hide Server List IP Addresses", desc = "For screenshots and streaming")
		public Boolean hideServerListIps = false;

		@Opt(name = "Modern Session Authentication", desc = "RetroAuth does this better", restart = true, source = Mods.RETROAUTH)
		public Boolean modernAuthentication = true;

		@Opt(name = "Fetch Player Skins", restart = true, source = Mods.RETROAUTH)
		public Boolean fetchSkins = true;

		@Opt(name = "Render Player Capes", source = Mods.RETROAUTH)
		public Boolean renderCapes = true;

		@Opt(name = "Raise Slim Skin Shoulders", restart = true, source = Mods.RETROAUTH)
		public Boolean raiseSlimSkinShoulders = false;

		@Opt(name = "Download Resources", desc = "Sounds and music from a mirror", restart = true)
		public Boolean useResourcesDownloadUrl = true;

		@Opt(name = "Use The Alternate Resource URL", restart = true)
		public Boolean useAlternateResourcesUrl = false;

		@Opt(name = "Resource URL", restart = true)
		public String resourcesDownloadUrl = "http://s3.betacraft.uk:11705/MinecraftResources/";

		@Opt(name = "Alternate Resource URL", restart = true)
		public String alternateResourcesDownloadUrl = "http://mcresources.modification-station.net/MinecraftResources/";
	}

	// ================================================================ Networking

	/**
	 * RetroNetwork's settings. The option classes stay in their packages
	 * ({@link com.periut.retronetwork.NetConfig}, {@code PredictConfig}, {@code ChunkConfig}, {@code SyncConfig},
	 * {@code TrackingConfig}, {@code ModSyncConfig}) and are read there as plain fields; this section only hangs
	 * them on the RetroTweaks tree, so they show on one page and save to {@code retrotweaks.json} under
	 * {@code "networking"}. Each subsection keeps its own scope: "Server" sections are read only by a dedicated
	 * server (and sent to joining players like any other {@link Scope#WORLD} option), the rest by the client.
	 * Values from the old {@code config/retronetwork*.json} files are carried over once by {@link ConfigManager}.
	 */
	public static final class Networking {
		@Cat(name = "Transport", desc = "When packets leave and are handled", scope = Scope.CLIENT)
		public final com.periut.retronetwork.NetConfig.Transport transport = com.periut.retronetwork.NetConfig.TRANSPORT;

		@Cat(name = "Server", desc = "Dedicated server packet handling", scope = Scope.WORLD)
		public final com.periut.retronetwork.NetConfig.Server server = com.periut.retronetwork.NetConfig.SERVER;

		@Cat(name = "Display", desc = "On-screen network information", scope = Scope.CLIENT)
		public final com.periut.retronetwork.NetConfig.Display display = com.periut.retronetwork.NetConfig.DISPLAY;

		@Cat(name = "Prediction", desc = "Show your own actions before the server answers", scope = Scope.CLIENT)
		public final com.periut.retronetwork.predict.PredictConfig.Predict prediction = com.periut.retronetwork.predict.PredictConfig.PREDICT;

		@Cat(name = "Chunks", desc = "How chunks stream to players")
		public final com.periut.retronetwork.chunk.ChunkConfig.Root chunks = com.periut.retronetwork.chunk.ChunkConfig.ROOT;

		@Cat(name = "Light", desc = "Server light sent to RetroNetwork clients")
		public final com.periut.retronetwork.light.LightConfig.Root light = com.periut.retronetwork.light.LightConfig.ROOT;

		@Cat(name = "Movement & Inventory Sync", desc = "Move checks, vehicle enter/exit and click corrections")
		public final com.periut.retronetwork.sync.SyncConfig.Root sync = com.periut.retronetwork.sync.SyncConfig.ROOT;

		@Cat(name = "Entity Tracking", desc = "How often entity positions are sent")
		public final com.periut.retronetwork.tracking.TrackingConfig.Root tracking = com.periut.retronetwork.tracking.TrackingConfig.ROOT;

		@Cat(name = "Mod Packets", desc = "Mod block entity updates from a dedicated server", scope = Scope.WORLD)
		public final com.periut.retronetwork.modsync.ModSyncConfig.Server modPackets = com.periut.retronetwork.modsync.ModSyncConfig.SERVER;

		@Cat(name = "Warm Inventories", desc = "Nearby inventories, machine progress and computer terminals ahead of the server")
		public final com.periut.retronetwork.warm.WarmConfig.Root warm = com.periut.retronetwork.warm.WarmConfig.ROOT;

		@Cat(name = "Debug", desc = "Simulated latency and timing log", scope = Scope.CLIENT)
		public final com.periut.retronetwork.NetConfig.Debug debug = com.periut.retronetwork.NetConfig.DEBUG;
	}
}
