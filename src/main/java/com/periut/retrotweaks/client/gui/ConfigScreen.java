package com.periut.retrotweaks.client.gui;

import com.periut.retroapi.config.ConfigNetworking;
import com.periut.retroapi.config.ConfigSync;
import com.periut.retroapi.config.ConfigTree;
import com.periut.retroapi.config.RetroConfig;
import com.periut.retrotweaks.compat.ApiBridge;
import com.periut.retrotweaks.config.ConfigManager;
import com.periut.retrotweaks.feature.hud.HudEditorMath;
import com.periut.retrotweaks.feature.hud.HudLayout;
import com.periut.retrotweaks.feature.hud.HudPanelState;
import com.periut.retrotweaks.feature.options.ModOptions;
import com.periut.retrotweaks.feature.options.RenderScaleMath;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.option.Option;

import org.lwjgl.input.Keyboard;

import java.util.List;
import com.periut.retroapi.achievement.AchievementPage;
import com.periut.retrotweaks.feature.scoring.achievement.ScoreAchievements;
import java.lang.reflect.Array;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.gui.screen.AchievementsScreen;

/**
 * The RetroTweaks config screen: one screen class for the whole tree.
 *
 * <p>Opening it shows the top-level sections; clicking a section opens the same screen one level
 * down. How a page is drawn belongs to {@link ListScreen}; this class only says what the rows ARE.
 *
 * <p>Three kinds of row exist. Most come straight off the reflected {@link ConfigTree}. The Graphics
 * page adds rows that are not {@code ConfigTree} options: RetroDragon's live render scale and filter,
 * and the eight video settings that live on {@code Minecraft.options} (see "Graphics page extras").
 * And the six HUD-element subsections replace the list with a drag-to-position editor (see "HUD
 * element drag-to-position").
 */
@Environment(EnvType.CLIENT)
public class ConfigScreen extends ListScreen {

	// ---- HUD element drag-to-position - only used when isHudElementScreen() is true ----
	private static final int PANEL_TITLE_HEIGHT = 14;
	private static final int PANEL_PADDING = 4;
	/** Same twelve pixels a list row gets, so the panel's controls read as the same controls. */
	private static final int PANEL_ROW_HEIGHT = ListScreen.ROW_HEIGHT;
	private static final int PANEL_ROW_GAP = 2;
	private static final int PANEL_MINIMIZE_SIZE = 10;
	private static final int PANEL_READOUT_HEIGHT = 10;
	/** Floor on the content column, so a short category name never yields a panel too cramped to click. */
	private static final int MIN_PANEL_CONTENT_WIDTH = 96;
	/** Near-opaque rather than the list's flat black, since it floats over the HUD it describes. */
	private static final int PANEL_TITLE_COLOR = 0xF0181818;
	private static final int PANEL_BODY_COLOR = 0xE0000000;
	private static final int PANEL_BORDER_COLOR = 0xFFFFD040;
	private static final int OUTLINE_COLOR = 0xA000E5FF;
	private static final int OUTLINE_ACTIVE_COLOR = 0xF0FFD040;

	/** Keeps the list panel off the hotbar's default span ({@code width/2 +- 91}) on the HUD
	 *  Positions page, where the live HUD is drawn behind the screen. */
	private static final int HUD_PREVIEW_CLEARANCE = 91 + 8;
	/** Below this the panel is too narrow to read, so it is allowed onto the hotbar's left end instead. */
	private static final int HUD_PREVIEW_MIN_PANEL = 140;

	private final Screen parent;
	/** The screen OUTSIDE the config system, threaded down every page so a top-level page can leave
	 *  in one step; see {@link #done()}. */
	private final Screen exit;
	/** Which mod's config this page belongs to - the one an edit is saved and sent under. */
	private final RetroConfig config;
	private final ConfigTree.Category category;
	private final String breadcrumb;

	// ---- HUD element drag-to-position state - see initHudElementPanel/layoutHudElementPanel ----
	private ConfigTree.Option hOffsetOption;
	private ConfigTree.Option vOffsetOption;
	private List<HudEditorMath.Kind> dragKinds = List.of();
	/** The three Options the panel edits, and why each one cannot be (see
	 *  {@link ConfigTree#unavailableReasonOf}) - resolved once per {@link #init()}. */
	private ConfigTree.Option panelVisibleOption;
	private ConfigTree.Option panelHorizontalOption;
	private ConfigTree.Option panelVerticalOption;
	private String panelVisibleReason = "";
	private String panelHorizontalReason = "";
	private String panelVerticalReason = "";
	/** Screen-space tops of the panel's six rows and the width they share, all set every frame by
	 *  {@link #layoutHudElementPanel} so drawing and hit-testing can never disagree. */
	private int panelContentWidth;
	private int panelVisibleY;
	private int panelHorizontalY;
	private int panelVerticalY;
	private int panelReadoutY;
	private int panelDefaultsY;
	private int panelDoneY;
	private int hudPanelWidth;
	private int hudPanelHeight;
	private boolean panelDragging;
	private int panelGrabDX;
	private int panelGrabDY;
	private boolean elementDragging;
	private int elementDragStartMouseX;
	private int elementDragStartMouseY;
	private int elementDragStartH;
	private int elementDragStartV;

	/** Seeded from {@link ApiBridge#getRenderScale} on every {@link #init()}, then only ever updated
	 *  from what {@link ApiBridge#setRenderScale} actually adopted - never from the value requested. */
	private float graphicsRenderScale;

	/** The landing page: this mod's own settings, with a way across to every other mod's. */
	public ConfigScreen(Screen parent) {
		this(parent, parent, ConfigManager.config(), ConfigManager.tree(), "Configs");
	}

	/** Any registered config's top page, which is what the Mods list opens. */
	public ConfigScreen(Screen parent, Screen exit, RetroConfig config) {
		this(parent, exit, config, config.tree(), config.name());
	}

	private ConfigScreen(Screen parent, Screen exit, RetroConfig config, ConfigTree.Category category,
			String breadcrumb) {
		this.parent = parent;
		this.exit = exit;
		this.config = config;
		this.category = category;
		this.breadcrumb = breadcrumb;
	}

	/**
	 * True while this screen is the "HUD Positions" page itself or one of its six element subsections.
	 * Also read by {@link com.periut.retrotweaks.mixin.client.hud.InGameHudMixin}, which draws the
	 * live preview.
	 */
	public boolean isHudPositionsScreen() {
		ConfigTree.Category hudPositions = ConfigManager.hudPositionsNode();
		return hudPositions != null && (category == hudPositions || hudPositions.children.contains(category));
	}

	/** True on one of the six HUD-element subsections (not the "HUD Positions" listing page itself):
	 *  the ones that get the drag-to-position panel instead of the list. */
	public boolean isHudElementScreen() {
		ConfigTree.Category hudPositions = ConfigManager.hudPositionsNode();
		return hudPositions != null && category != hudPositions && hudPositions.children.contains(category);
	}

	/** True while this screen is the top-level "Scoring" page, which gets the WAYS viewer row. */
	public boolean isScoringScreen() {
		ConfigTree.Category scoring = ConfigManager.scoringNode();
		return scoring != null && category == scoring;
	}

	/** True on the top-level "Graphics" page - not its "Video Settings" subsection, a plain reflected page. */
	public boolean isGraphicsScreen() {
		ConfigTree.Category graphics = ConfigManager.graphicsNode();
		return graphics != null && category == graphics;
	}

	// ================================================================ list mode

	@Override
	protected boolean listVisible() {
		// A list would cover the HUD being positioned; the movable panel carries that page's controls.
		return !isHudElementScreen();
	}

	@Override
	protected String title() {
		return breadcrumb;
	}

	@Override
	protected int maxPanelWidth() {
		if (!isHudPositionsScreen()) return super.maxPanelWidth();
		// Keep clear of the hotbar's default span where the window is wide enough; a very small window
		// gets a legible panel over the hotbar's left end rather than an illegible one beside it.
		return Math.min(super.maxPanelWidth(),
			Math.max(HUD_PREVIEW_MIN_PANEL, this.width / 2 - HUD_PREVIEW_CLEARANCE));
	}

	@Override
	protected void buildRows(List<Row> out) {
		// Before the settings: it is a way OUT of this page, not a value on it.
		if (isScoringScreen()) addWaysViewerRow(out);
		for (ConfigTree child : category.children) {
			if (child instanceof ConfigTree.Category sub) {
				out.add(new CategoryRow(sub));
			} else {
				ConfigTree.Option option = (ConfigTree.Option) child;
				out.add(new OptionRow(option, ConfigTree.unavailableReasonOf(option)));
			}
		}
		if (isGraphicsScreen()) addGraphicsRows(out);
	}

	/**
	 * The way in to the WAYS pages while they are kept off the achievements screen: opens that screen
	 * with navigation switched to the hidden set. Needs a world (the screen reads this player's stats),
	 * so out of one the row says so rather than opening something empty.
	 */
	private void addWaysViewerRow(List<Row> out) {
		// Visibility follows the setting right above this row, so re-apply it before asking what is
		// hidden - otherwise toggling the setting would not show/hide this row until the next launch.
		ScoreAchievements.applyPageVisibility();
		if (!AchievementPage.hasHiddenPages()) return;
		boolean inWorld = this.minecraft != null && this.minecraft.world != null;
		out.add(new LinkRow("WAYS Achievements", "The score pages, kept off the achievements screen",
			inWorld ? "" : "only in a world",
			screen -> {
				// Built first, armed second: the screen's own constructor resets the mode, so every
				// ordinary way in starts on the vanilla page. See AchievementsScreenMixin.
				AchievementsScreen achievements =
					new AchievementsScreen(this.minecraft.stats);
				AchievementPage.setViewingHidden(true);
				this.minecraft.setScreen(achievements);
			}));
	}

	@Override
	protected void buildFooter(List<FooterButton> out) {
		out.add(new FooterButton("Defaults", this::confirmDefaults));
		out.add(new FooterButton("Done", this::done));
	}

	/**
	 * Leaves this page - one level up inside a config, straight out ({@link #exit}) at the top of one,
	 * so leaving another mod's settings does not retrace Configs > Mods > the mod.
	 */
	private void done() {
		config.save();
		this.minecraft.setScreen(category == config.tree() ? exit : parent);
	}

	/** The way across to every other mod's config. Only on the top page; deeper pages have a breadcrumb. */
	@Override
	protected HeaderButton headerButton() {
		if (category != config.tree()) return null;
		return new HeaderButton("Mods", () -> this.minecraft.setScreen(new ModsScreen(exit)));
	}

	/** Says once, at the bottom, what the red asterisks mean - only when the page has at least one. */
	@Override
	protected String footnote() {
		if (!ConfigSync.canEditServerConfig()) return null;
		for (Row row : rows) {
			if (row.serverEdit()) return ListScreen.SERVER_EDIT_MARK + " Edits affect server config";
		}
		return null;
	}

	/**
	 * Restores this page and everything under it (not only the rows in view), after confirming; the
	 * top-level page therefore resets the entire config, and the confirmation says which is about to
	 * happen. Suppressed options are reset too: their stored value is still the user's and comes back
	 * if the suppressing mod is uninstalled.
	 */
	private void confirmDefaults() {
		boolean everything = category == config.tree();
		String message = everything
			? "Restore every " + config.name() + " setting, on every page, to its default? This cannot be undone."
			: "Restore " + category.name + " - and every section inside it - to defaults? This cannot be undone.";
		openPopup(new ConfirmPopup("Restore Defaults", message, serverDefaultsWarning(), "Restore", this::applyDefaults));
	}

	/** What a reset on this page would do to the SERVER (with a count), or null when nothing. */
	private String serverDefaultsWarning() {
		int count = countServerOptions();
		if (count == 0) return null;
		String subject = count == 1 ? "1 setting" : count + " settings";
		return ConfigSync.canEditServerConfig()
			? ListScreen.SERVER_EDIT_MARK + " " + subject + " here belong to the server. Restoring them "
				+ "changes the server's config for everyone on it."
			: ListScreen.SERVER_EDIT_MARK + " " + subject + " here belong to the server and will be left "
				+ "alone - only an operator can change those.";
	}

	/** How many options under this page a server currently owns. */
	private int countServerOptions() {
		int[] count = { 0 };
		ConfigTree.forEachOption(category, option -> {
			if (ConfigSync.isServerScoped(option)) count[0]++;
		});
		return count[0];
	}

	/**
	 * Resets every option on this page - each to wherever its value actually lives. A server's option
	 * cannot be reset by writing the local copy (the field reads the server's value while it is in
	 * charge), so an operator's reset is SENT one option at a time; for anyone else it is skipped, as
	 * the confirmation said.
	 */
	private void applyDefaults() {
		ConfigTree.forEachOption(category, option -> {
			if (ConfigSync.isServerScoped(option)) {
				if (ConfigSync.canEditServerConfig() && ConfigTree.isSyncable(option)) {
					ConfigNetworking.pushServerEdit(config, option, option.defaultValue);
				}
				return;
			}
			// Not set(): a reset hands the option back (pack default, else code default) rather than
			// recording "the player chose the default".
			option.resetToDefault();
		});
		// The video settings are not ConfigTree options (see Graphics page extras), so a reset that
		// covers their page has to put them back separately.
		if (category == ConfigManager.tree() || isGraphicsScreen()) {
			ModOptions.restoreVideoDefaults(this.minecraft);
		}
		HudLayout.configUpdated = true;
		config.save();
		if (isHudElementScreen()) {
			init(this.minecraft, this.width, this.height);
		} else {
			rebuildRows();
		}
	}

	@Override
	public void removed() {
		super.removed();
		config.save();
	}

	private static boolean isShiftDown() {
		return Keyboard.isKeyDown(Keyboard.KEY_LSHIFT) || Keyboard.isKeyDown(Keyboard.KEY_RSHIFT);
	}

	// ================================================================ rows

	/** A subsection: opens the same screen one level down. */
	private final class CategoryRow extends Row {
		private final ConfigTree.Category sub;

		CategoryRow(ConfigTree.Category sub) {
			this.sub = sub;
		}

		@Override
		public String label() {
			return sub.name;
		}

		@Override
		public String value() {
			return sub.isGateOpen() ? ">" : null;
		}

		@Override
		public String subLabel() {
			return sub.isGateOpen() ? null : "needs " + sub.gate.describeEnabledValues();
		}

		@Override
		public boolean enabled() {
			return sub.hasContent() && sub.isGateOpen();
		}

		@Override
		public String hint() {
			if (!sub.isGateOpen()) {
				String gateHint = "Only used when " + sub.gate.controller.name + " is "
					+ sub.gate.describeEnabledValues() + " (" + breadcrumb + ")";
				return sub.desc.isEmpty() ? gateHint : sub.desc + ". " + gateHint;
			}
			return sub.desc;
		}

		@Override
		public void click(ListScreen screen, int relativeX, int button) {
			if (button != 0) return;
			minecraft.setScreen(new ConfigScreen(ConfigScreen.this, exit, config, sub, breadcrumb + " > " + sub.name));
		}
	}

	/** One reflected {@link ConfigTree.Option}. The kind decides the gesture; see {@link #click}. */
	private final class OptionRow extends Row {
		private final ConfigTree.Option option;
		private final String reason;

		OptionRow(ConfigTree.Option option, String reason) {
			this.option = option;
			this.reason = reason;
		}

		@Override
		public String label() {
			return option.name;
		}

		/** The value, or why it cannot be changed. A live boolean needs neither: its checkbox says it. */
		@Override
		public String subLabel() {
			if (!reason.isEmpty()) return reason;
			return option.kind == ConfigTree.Kind.BOOLEAN ? null : valueText();
		}

		private String valueText() {
			Object value = option.effective();
			return switch (option.kind) {
				case FLOAT -> String.format(Locale.ROOT, "%.2f", ((Number) value).floatValue());
				// Arrays have no sensible gesture in a twelve-pixel row: read-only here, edited in the JSON.
				case LIST -> Array.getLength(value) + " entries";
				default -> String.valueOf(value);
			};
		}

		@Override
		public boolean checkbox() {
			return option.kind == ConfigTree.Kind.BOOLEAN;
		}

		/** The value actually in force, which under a server is the SERVER's, not the one saved locally. */
		@Override
		public boolean checked() {
			return Boolean.TRUE.equals(option.effective());
		}

		/** Red asterisk: this value belongs to the server, and this player is allowed to change it. */
		@Override
		public boolean serverEdit() {
			return ConfigSync.canEditServerConfig() && ConfigSync.isServerScoped(option);
		}

		/** A server-owned option is shown but not editable unless the player can administer the server. */
		@Override
		public boolean enabled() {
			if (ConfigSync.isServerScoped(option) && !ConfigSync.canEditServerConfig()) return false;
			return reason.isEmpty() && option.kind != ConfigTree.Kind.LIST;
		}

		@Override
		public String hint() {
			String hint = option.desc;
			if (ConfigSync.isServerScoped(option)) {
				// Say whose value it is, and - for an operator - what changing it would do.
				String note = ConfigSync.canEditServerConfig()
					? "This is the server's setting; changing it changes it for everyone"
					: "Set by the server for this session";
				hint = hint.isEmpty() ? note : hint + ". " + note;
			}
			if (option.restart) hint = hint.isEmpty() ? "Restart required" : hint + " (restart required)";
			String shared = ConfigTree.sharedNoteOf(option);
			if (!shared.isEmpty()) {
				// The row stays live and editable; this only says where the value ends up.
				String note = "Applied through " + shared.substring("shared with ".length())
					+ ", which owns this feature while it is installed";
				hint = hint.isEmpty() ? note : hint + ". " + note;
			}
			if (option.kind == ConfigTree.Kind.LIST) {
				hint = hint.isEmpty() ? "Edit this list in the config file" : hint + ". Edit this list in the config file";
			}
			return hint;
		}

		@Override
		public void click(ListScreen screen, int relativeX, int button) {
			if (button != 0) return;
			switch (option.kind) {
				case BOOLEAN -> apply(!Boolean.TRUE.equals(option.effective()));
				case ENUM -> screen.openPopup(new ChoicePopup(option.name, enumLabels(option),
					((Enum<?>) option.effective()).ordinal(),
					index -> apply(option.enumValues[index])));
				case STRING -> screen.openPopup(new TextPopup(option.name, String.valueOf(option.effective()),
					String.valueOf(option.defaultValue), this::apply));
				case INT, FLOAT -> screen.openPopup(new SliderPopup(option.name, new NumberModel(option, this::apply),
					() -> apply(option.defaultValue)));
				default -> { }
			}
		}

		/**
		 * Writes a new value wherever this option's value lives: a server-owned option is SENT (the row
		 * moves once the server accepts and rebroadcasts it), anything else is set and saved here.
		 * Sending unconditionally is safe - only an operator's row is clickable (see {@link #enabled()})
		 * and the server re-checks anyway.
		 */
		private void apply(Object value) {
			if (ConfigSync.isServerScoped(option)) {
				ConfigNetworking.pushServerEdit(config, option, value);
				return;
			}
			option.set(value);
			changed();
		}

		/**
		 * Applies the change immediately rather than at Done: saving is what triggers the disk write,
		 * the recipe/stack-size rebuild, the HUD layout recompute and the UniTweaks hand-off. Rows are
		 * rebuilt because the changed option can be a sibling section's gate controller (e.g. HUD
		 * Positioning System), which must grey or ungrey at once.
		 */
		private void changed() {
			HudLayout.configUpdated = true;
			config.save();
			rebuildRows();
		}
	}

	private static String[] enumLabels(ConfigTree.Option option) {
		String[] labels = new String[option.enumValues.length];
		for (int i = 0; i < labels.length; i++) labels[i] = String.valueOf(option.enumValues[i]);
		return labels;
	}

	/**
	 * Maps a numeric {@link ConfigTree.Option}'s min/max onto the 0..1 a {@link SliderPopup} speaks.
	 *
	 * <p>A local option is written on every frame of a drag, so the world changes live under the
	 * slider. A SERVER's option cannot be (each write is a packet), so the drag is held here and sent
	 * once on release; until then the readout shows the held value.
	 */
	private static final class NumberModel implements SliderPopup.Model {
		private final ConfigTree.Option option;
		private final Consumer<Object> apply;
		private final boolean deferred;
		/** The in-progress value of a deferred drag, or null when there is none. */
		private Object pending;

		NumberModel(ConfigTree.Option option, Consumer<Object> apply) {
			this.option = option;
			this.apply = apply;
			this.deferred = ConfigSync.isServerScoped(option);
		}

		/** What the slider is showing: the held value mid-drag, otherwise whatever is in force. */
		private Object shown() {
			return pending != null ? pending : option.effective();
		}

		@Override
		public float fraction() {
			double span = option.max - option.min;
			if (span <= 0) return 0.0F;
			return (float) Math.max(0.0, Math.min(1.0, (((Number) shown()).doubleValue() - option.min) / span));
		}

		@Override
		public void setFraction(float fraction) {
			double raw = option.min + fraction * (option.max - option.min);
			Object value = option.kind == ConfigTree.Kind.INT ? (Object) (int) Math.round(raw) : (Object) (float) raw;
			if (deferred) {
				pending = value;
			} else {
				apply.accept(value);
			}
		}

		@Override
		public String display() {
			Object value = shown();
			return option.kind == ConfigTree.Kind.FLOAT
				? String.format(Locale.ROOT, "%.2f", ((Number) value).floatValue())
				: String.valueOf(value);
		}

		@Override
		public float step() {
			double span = option.max - option.min;
			if (span <= 0) return 0.05F;
			// One whole unit per tap for an integer, so exact values (e.g. HUD offsets) are reachable.
			return option.kind == ConfigTree.Kind.INT ? (float) (1.0 / span) : 0.01F;
		}

		/** The end of a drag: a deferred value is sent now; a local one (already live) is re-applied
		 *  through {@code apply}, as on every drag frame. */
		@Override
		public void released() {
			Object value = pending;
			pending = null;
			apply.accept(value != null ? value : option.effective());
		}
	}

	/**
	 * A row that opens something, drawn like a {@link CategoryRow}: label, chevron, one line. Unlike
	 * {@link ActionRow} it has no value to show on a second line.
	 */
	private static final class LinkRow extends Row {
		private final String name;
		private final String description;
		private final String reason;
		private final Consumer<ListScreen> action;

		LinkRow(String name, String description, String reason,
				Consumer<ListScreen> action) {
			this.name = name;
			this.description = description;
			this.reason = reason;
			this.action = action;
		}

		@Override
		public String label() {
			return name;
		}

		@Override
		public String value() {
			return reason.isEmpty() ? ">" : null;
		}

		/** Only when it cannot be opened; an available door needs no second line. */
		@Override
		public String subLabel() {
			return reason.isEmpty() ? null : reason;
		}

		@Override
		public boolean enabled() {
			return reason.isEmpty();
		}

		@Override
		public String hint() {
			return description;
		}

		@Override
		public void click(ListScreen screen, int relativeX, int button) {
			if (button == 0) action.accept(screen);
		}
	}

	/** A row whose state is a plain boolean somewhere outside the config tree (RGSS, Mipmaps, Clouds). */
	private static final class ToggleRow extends Row {
		private final String name;
		private final String description;
		private final BooleanSupplier state;
		private final Runnable toggle;
		private final String reason;

		ToggleRow(String name, String description, BooleanSupplier state, Runnable toggle, String reason) {
			this.name = name;
			this.description = description;
			this.state = state;
			this.toggle = toggle;
			this.reason = reason;
		}

		@Override
		public String label() {
			return name;
		}

		@Override
		public String subLabel() {
			return reason.isEmpty() ? null : reason;
		}

		@Override
		public boolean checkbox() {
			return true;
		}

		@Override
		public boolean checked() {
			return state.getAsBoolean();
		}

		@Override
		public boolean enabled() {
			return reason.isEmpty();
		}

		@Override
		public String hint() {
			return description;
		}

		@Override
		public void click(ListScreen screen, int relativeX, int button) {
			if (button == 0) toggle.run();
		}
	}

	/** A row that shows a value and opens something when clicked. Used by the render scale and filter. */
	private static final class ActionRow extends Row {
		private final String name;
		private final String description;
		private final Supplier<String> value;
		private final Consumer<ListScreen> action;
		private final BooleanSupplier available;
		private final String reason;

		ActionRow(String name, String description, Supplier<String> value,
				BooleanSupplier available, String reason,
				Consumer<ListScreen> action) {
			this.name = name;
			this.description = description;
			this.value = value;
			this.available = available;
			this.reason = reason;
			this.action = action;
		}

		@Override
		public String label() {
			return name;
		}

		/** The live value, or the reason there is no point reading it. */
		@Override
		public String subLabel() {
			return reason.isEmpty() ? value.get() : reason;
		}

		@Override
		public boolean enabled() {
			return available.getAsBoolean();
		}

		@Override
		public String hint() {
			return description;
		}

		@Override
		public void click(ListScreen screen, int relativeX, int button) {
			if (button == 0) action.accept(screen);
		}
	}

	// ================================================================ Graphics page extras
	//
	// Only built on the top-level "Graphics" page (isGraphicsScreen()). None of it is backed by a
	// ConfigTree.Option: render scale/filter/RGSS/Mipmaps are RetroDragon's live RetroSettings state,
	// and the eight video-option rows are bound straight through Minecraft.options'
	// getFloat/setFloat/getString (the methods GameOptionsMixin is woven into), so a row here and its
	// vanilla-screen counterpart always show and store the same value.

	private void addGraphicsRows(List<Row> out) {
		if (ApiBridge.hasRenderScale()) {
			// Read rather than assumed 1.0: RetroDragon seeds its default from the window's
			// pixels-per-point (2.0 on an untouched HiDPI window).
			graphicsRenderScale = ApiBridge.getRenderScale();
			out.add(new ActionRow("Render Scale", "Renders the world above or below the window's own resolution",
				() -> String.format(Locale.ROOT, "%.2fx", graphicsRenderScale),
				() -> true, "",
				screen -> screen.openPopup(new SliderPopup("Render Scale", new RenderScaleModel(), null))));
			out.add(new ActionRow("Scale Filter", "How the render is resampled to the window",
				this::filterValue,
				() -> currentScaleFilters().length > 0, "",
				screen -> {
					// Asked fresh, not cached: which filters exist depends on which side of 1.0 the
					// render scale currently sits on.
					String[] filters = currentScaleFilters();
					screen.openPopup(new ChoicePopup("Scale Filter", filters, indexOf(filters, ApiBridge.getScaleFilter()),
						index -> ApiBridge.setScaleFilter(filters[index])));
				}));
		}
		if (ApiBridge.hasRetroDragonSettings()) {
			out.add(new ToggleRow("RGSS Anti-Aliasing", "Rotated grid supersampling, from RetroDragon",
				ApiBridge::isRgss, () -> ApiBridge.setRgss(!ApiBridge.isRgss()), ""));
			out.add(new ToggleRow("Mipmaps", "Smooths distant textures, from RetroDragon",
				ApiBridge::isMipmap, () -> ApiBridge.setMipmap(!ApiBridge.isMipmap()), ""));
		}
		if (ApiBridge.hasFxaa()) {
			out.add(new ToggleRow("FXAA", "Smooths jagged edges in the world, from RetroDragon",
				ApiBridge::isFxaa, () -> ApiBridge.setFxaa(!ApiBridge.isFxaa()), ""));
		}
		if (ApiBridge.hasGreedyMeshing()) {
			out.add(new ToggleRow("Greedy Meshing", "Merges identical faces into larger quads to reduce GPU load",
				ApiBridge::isGreedyMeshing, () -> ApiBridge.setGreedyMeshing(!ApiBridge.isGreedyMeshing()), ""));
		}
		if (ApiBridge.hasFastText()) {
			out.add(new ToggleRow("Fast Text Rendering", "Draws text in one batch; turn off if a font mod draws text",
				ApiBridge::isFastText, () -> ApiBridge.setFastText(!ApiBridge.isFastText()), ""));
		}

		// UniTweaks supersedes the entire video-settings stack, OptionMixin included, so under it these
		// eight Option constants do not exist. The "Video Settings" subsection still lists the override
		// flags, which then drive UniTweaks' own sliders through UniTweaksBridge.
		if (ModOptions.fogDensityOption == null) return;

		ConfigTree.Category videoCat = ConfigTree.find(category, "video");
		out.add(videoRow(ModOptions.fogDensityOption, videoCat, "fogDensityOverride", "How far you can see before fog closes in", 0.05F));
		out.add(videoRow(ModOptions.cloudsOption, videoCat, "cloudsToggle", "Draw clouds at all", 0.0F));
		out.add(videoRow(ModOptions.cloudHeightOption, videoCat, "cloudHeightOverride", "Height in blocks the clouds are drawn at", 0.02F));
		out.add(videoRow(ModOptions.brightnessOption, videoCat, "brightnessOverride", "Extra light added to the whole world", 0.05F));
		out.add(videoRow(ModOptions.fovOption, videoCat, "fovOverride", "Field of view, added on top of vanilla's own 70 degrees", 0.025F));
		// One tap per chunk / per stop, so the -/+ buttons land on whole values rather than between two.
		out.add(videoRow(ModOptions.renderDistanceOption, videoCat, "renderDistanceOverride", "Chunks drawn around you", 1.0F / 30.0F));
		out.add(videoRow(ModOptions.fpsLimitOption, videoCat, "fpsLimitOverride", "VSync, a numeric cap, or unlimited", 1.0F / 26.0F));
		out.add(videoRow(ModOptions.guiScaleOption, videoCat, "guiScaleOverride", "Reaches scales vanilla's four fixed steps cannot", 0.0F));
	}

	/**
	 * One of RetroTweaks' added video options as a row. {@code overrideFieldKey} names the sibling
	 * {@link com.periut.retrotweaks.config.Config.VideoSettings} flag whose
	 * {@link ConfigTree#unavailableReasonOf} greys this row out, so a row is never left live while
	 * the value it writes is being ignored.
	 */
	private Row videoRow(Option option, ConfigTree.Category videoCat, String overrideFieldKey, String description, float step) {
		ConfigTree.Option gate = videoCat != null ? ConfigTree.findOption(videoCat, overrideFieldKey) : null;
		String reason = gate != null ? ConfigTree.unavailableReasonOf(gate) : "";
		String name = stripLabelSuffix(ModOptions.optionLabel(option));

		if (option == ModOptions.cloudsOption) {
			return new ToggleRow(name, description, () -> ModOptions.clouds,
				() -> this.minecraft.options.setInt(option, 1), reason);
		}
		if (option == ModOptions.guiScaleOption) {
			// One tap per reachable step, which depends on the window size (ModOptions.guiScaleCeiling).
			return new ActionRow(name, description, () -> videoValue(option), () -> reason.isEmpty(), reason,
				screen -> screen.openPopup(new SliderPopup(name,
					new VideoOptionModel(option, 1.0F / Math.max(1, ModOptions.guiScaleCeiling())), null)));
		}
		return new ActionRow(name, description, () -> videoValue(option), () -> reason.isEmpty(), reason,
			screen -> screen.openPopup(new SliderPopup(name, new VideoOptionModel(option, step), null)));
	}

	/** "Fog Density: " -> "Fog Density"; the row draws the value in its own column instead. */
	private static String stripLabelSuffix(String label) {
		return label.endsWith(": ") ? label.substring(0, label.length() - 2) : label;
	}

	/** The value the vanilla screen would show, minus the "Fog Density: " prefix
	 *  {@code GameOptionsMixin.getString} prepends. */
	private String videoValue(Option option) {
		String full = this.minecraft.options.getString(option);
		String prefix = ModOptions.optionLabel(option);
		return full.startsWith(prefix) ? full.substring(prefix.length()) : full;
	}

	/** Binds a {@link SliderPopup} straight to {@code Minecraft.options}, with no cached copy. */
	private final class VideoOptionModel implements SliderPopup.Model {
		private final Option option;
		private final float step;

		VideoOptionModel(Option option, float step) {
			this.option = option;
			this.step = step <= 0.0F ? 0.05F : step;
		}

		@Override
		public float fraction() {
			return minecraft.options.getFloat(option);
		}

		@Override
		public void setFraction(float fraction) {
			minecraft.options.setFloat(option, fraction);
		}

		@Override
		public String display() {
			return minecraft.options.getString(option);
		}

		@Override
		public float step() {
			return step;
		}

		/**
		 * GUI scale and the FPS limit only snap onto a whole step (and GUI scale is only applied) once
		 * the mouse button is up, which {@code GameOptionsMixin.setFloat} tests for; nothing else calls
		 * it again when a drag ends, so this does.
		 */
		@Override
		public void released() {
			minecraft.options.setFloat(option, minecraft.options.getFloat(option));
		}
	}

	/**
	 * The render scale as a fraction of RetroDragon's {@code [0.1, 4.0]}. Every write is a REQUEST:
	 * the readout is updated from what {@link ApiBridge#setRenderScale} returns (RetroDragon's clamp),
	 * never from the value asked for.
	 */
	private final class RenderScaleModel implements SliderPopup.Model {
		private static final float SPAN = RenderScaleMath.MAX_SCALE - RenderScaleMath.MIN_SCALE;

		@Override
		public float fraction() {
			return (graphicsRenderScale - RenderScaleMath.MIN_SCALE) / SPAN;
		}

		@Override
		public void setFraction(float fraction) {
			float requested = RenderScaleMath.step(RenderScaleMath.MIN_SCALE + fraction * SPAN, 0.0F);
			graphicsRenderScale = ApiBridge.setRenderScale(requested);
		}

		@Override
		public String display() {
			return String.format(Locale.ROOT, "%.2fx", graphicsRenderScale);
		}

		@Override
		public float step() {
			return 0.05F / SPAN;
		}
	}

	/** Where {@code value} sits in {@code values}, or 0 when it is not there. */
	private static int indexOf(String[] values, String value) {
		for (int i = 0; i < values.length; i++) {
			if (values[i].equals(value)) return i;
		}
		return 0;
	}

	private String[] currentScaleFilters() {
		return ApiBridge.getAvailableScaleFilters(graphicsRenderScale < 1.0F);
	}

	private String filterValue() {
		return currentScaleFilters().length == 0 ? "none available" : ApiBridge.getScaleFilter();
	}

	// ================================================================ HUD element drag-to-position
	//
	// Only active on the six HUD-element subsections (isHudElementScreen()). The movable panel always
	// wins a click inside its own footprint, padding included; a click outside it can start dragging a
	// HUD element (there is no list on this page - see listVisible()).
	//
	// Bounds for hit-testing and outlining come from HudEditorMath.elementBounds, fed by HudLayout's
	// published offsets - InGameHudMixin's offset maths is never recomputed here.
	//
	// Which Options a drag writes into is decided in initHudElementPanel: "Simple Position" maps all
	// five on-screen regions to the same pair (so the whole HUD moves together, as
	// Enums.HudPositioning.SIMPLE reads it); each "Advanced: *" subsection maps only its own region.
	// DISABLED needs no handling: the subsections' gates are closed, so none is reachable.

	@Override
	public void init() {
		super.init();
		if (isHudElementScreen()) {
			initHudElementPanel();
			// Lay out once now, so the panel is clickable even before the first render() call.
			layoutHudElementPanel(0, 0);
		} else {
			hOffsetOption = null;
			vOffsetOption = null;
			dragKinds = List.of();
		}
	}

	private static List<HudEditorMath.Kind> dragKindsFor(String categoryKey) {
		return switch (categoryKey) {
			case "simple" -> List.of(HudEditorMath.Kind.HOTBAR, HudEditorMath.Kind.HEARTS,
				HudEditorMath.Kind.ARMOR, HudEditorMath.Kind.OXYGEN, HudEditorMath.Kind.OVERLAY);
			case "hotbar" -> List.of(HudEditorMath.Kind.HOTBAR);
			case "hearts" -> List.of(HudEditorMath.Kind.HEARTS);
			case "armor" -> List.of(HudEditorMath.Kind.ARMOR);
			case "oxygen" -> List.of(HudEditorMath.Kind.OXYGEN);
			case "overlayMessage" -> List.of(HudEditorMath.Kind.OVERLAY);
			default -> List.of();
		};
	}

	/** Picks up which Options this page edits. Positions are decided every frame in
	 *  {@link #layoutHudElementPanel}; nothing here is a widget - see {@link #drawHudPanel}. */
	private void initHudElementPanel() {
		hOffsetOption = ConfigTree.findOption(category, "horizontalOffset");
		vOffsetOption = ConfigTree.findOption(category, "verticalOffset");
		dragKinds = dragKindsFor(category.key);

		panelVisibleOption = ConfigTree.findOption(category, "visible");
		panelHorizontalOption = ConfigTree.findOption(category, "horizontal");
		panelVerticalOption = ConfigTree.findOption(category, "vertical");
		panelVisibleReason = ConfigTree.unavailableReasonOf(panelVisibleOption);
		panelHorizontalReason = ConfigTree.unavailableReasonOf(panelHorizontalOption);
		panelVerticalReason = ConfigTree.unavailableReasonOf(panelVerticalOption);

		panelDragging = false;
		elementDragging = false;
	}

	/**
	 * Escape does what Done does (steps back ONE level) instead of vanilla's {@code setScreen(null)}.
	 * The arrow keys are the precision fallback for dragging, so an exact offset stays reachable. An
	 * open popup gets first refusal on both, via {@link ListScreen#keyPressed}.
	 */
	@Override
	protected void keyPressed(char character, int keyCode) {
		if (!hasPopup()) {
			if (keyCode == Keyboard.KEY_ESCAPE) {
				done();
				return;
			}
			if (isHudElementScreen() && category.isGateOpen() && isNudgeKey(keyCode)) {
				nudgeElement(keyCode);
				return;
			}
		}
		super.keyPressed(character, keyCode);
	}

	private static boolean isNudgeKey(int keyCode) {
		return keyCode == Keyboard.KEY_LEFT || keyCode == Keyboard.KEY_RIGHT
			|| keyCode == Keyboard.KEY_UP || keyCode == Keyboard.KEY_DOWN;
	}

	/**
	 * Moves {@link #hOffsetOption}/{@link #vOffsetOption} by {@link HudEditorMath#NUDGE_STEP}
	 * ({@link HudEditorMath#NUDGE_STEP_FAST} with Shift), clamped like a drag. Up/Left decrease,
	 * Down/Right increase (screen Y grows downward).
	 */
	private void nudgeElement(int keyCode) {
		int step = isShiftDown() ? HudEditorMath.NUDGE_STEP_FAST : HudEditorMath.NUDGE_STEP;
		int dh = 0;
		int dv = 0;
		switch (keyCode) {
			case Keyboard.KEY_LEFT -> dh = -step;
			case Keyboard.KEY_RIGHT -> dh = step;
			case Keyboard.KEY_UP -> dv = -step;
			case Keyboard.KEY_DOWN -> dv = step;
			default -> { return; }
		}
		int currentH = ((Number) hOffsetOption.get()).intValue();
		int currentV = ((Number) vOffsetOption.get()).intValue();
		hOffsetOption.set(HudEditorMath.clampOffset(currentH + dh, (int) hOffsetOption.min, (int) hOffsetOption.max));
		vOffsetOption.set(HudEditorMath.clampOffset(currentV + dv, (int) vOffsetOption.min, (int) vOffsetOption.max));
		HudLayout.configUpdated = true;
	}

	@Override
	protected void renderAfterWidgets(int mouseX, int mouseY, float delta) {
		if (isHudElementScreen()) {
			layoutHudElementPanel(mouseX, mouseY);
			// Outlines first, panel over them. Outlining needs a live HUD frame, which needs a world -
			// see the matching guard in mouseClicked.
			if (this.minecraft.world != null) drawHudElementOutlines();
			drawHudPanel(mouseX, mouseY);
		}
		if (isHudPositionsScreen() && this.minecraft.world == null) {
			// With no world loaded InGameHud.render() is never called, so there is nothing to preview:
			// say so, centred in (and trimmed to) whichever gap beside the panel is the wider.
			int leftGap = listVisible() ? panelLeft : 0;
			int rightGap = listVisible() ? this.width - panelRight() : this.width;
			int gapLeft = rightGap >= leftGap ? this.width - rightGap : 0;
			int gapWidth = Math.max(rightGap, leftGap);
			this.drawCenteredTextWithShadow(this.textRenderer,
				trim("Live preview appears here once you are in a world", gapWidth - 8),
				gapLeft + gapWidth / 2, this.height / 2 - 4, 0x808080);
		}
	}

	/** "Offset: h, v" - the live values, drawn whenever the panel is expanded. */
	private String readoutText() {
		return "Offset: " + hOffsetOption.get() + ", " + vOffsetOption.get();
	}

	/**
	 * Every-frame layout: follows an active panel drag, re-measures the widest row (values and the
	 * readout change length), sizes and positions the panel and its rows via
	 * {@link HudEditorMath#panelWidth}/{@link HudEditorMath#panelBody}, clamps it on screen, and -
	 * while an element drag is active - writes the live mouse delta into the two offset options.
	 */
	private void layoutHudElementPanel(int mouseX, int mouseY) {
		if (HudPanelState.x < 0) {
			// First time this session: park it near the top-right, clear of the HUD's default span.
			// The clamp below corrects it onto the screen.
			HudPanelState.x = Math.max(0, this.width - 150);
			HudPanelState.y = 8;
		}
		if (panelDragging) {
			HudPanelState.x = mouseX - panelGrabDX;
			HudPanelState.y = mouseY - panelGrabDY;
		}

		int content = ListScreen.CHECKBOX_SIZE + 4 + this.textRenderer.getWidth(panelVisibleOption.name);
		content = Math.max(content, valueRowWidth(panelHorizontalOption));
		content = Math.max(content, valueRowWidth(panelVerticalOption));
		content = Math.max(content, this.textRenderer.getWidth(readoutText()));
		content = Math.max(content, MIN_PANEL_CONTENT_WIDTH);
		panelContentWidth = content;

		int titleWidth = HudEditorMath.panelTitleWidth(this.textRenderer.getWidth(category.name), PANEL_PADDING, PANEL_MINIMIZE_SIZE);
		hudPanelWidth = HudEditorMath.panelWidth(content, PANEL_PADDING, titleWidth);

		HudEditorMath.PanelBody body = HudEditorMath.panelBody(
			PANEL_TITLE_HEIGHT, PANEL_PADDING, PANEL_ROW_HEIGHT, PANEL_ROW_GAP, PANEL_READOUT_HEIGHT);
		hudPanelHeight = HudPanelState.minimized ? PANEL_TITLE_HEIGHT : body.height();

		HudPanelState.x = HudEditorMath.clampPanelPosition(HudPanelState.x, hudPanelWidth, this.width);
		HudPanelState.y = HudEditorMath.clampPanelPosition(HudPanelState.y, hudPanelHeight, this.height);

		panelVisibleY = HudPanelState.y + body.visibleY();
		panelHorizontalY = HudPanelState.y + body.horizontalY();
		panelVerticalY = HudPanelState.y + body.verticalY();
		panelReadoutY = HudPanelState.y + body.readoutY();
		panelDefaultsY = HudPanelState.y + body.navRowY();
		panelDoneY = HudPanelState.y + body.doneY();

		if (elementDragging) {
			int dx = mouseX - elementDragStartMouseX;
			int dy = mouseY - elementDragStartMouseY;
			hOffsetOption.set(HudEditorMath.clampOffset(elementDragStartH + dx, (int) hOffsetOption.min, (int) hOffsetOption.max));
			vOffsetOption.set(HudEditorMath.clampOffset(elementDragStartV + dy, (int) vOffsetOption.min, (int) vOffsetOption.max));
			// Without this the live preview would not pick the new offset up until a save.
			HudLayout.configUpdated = true;
		}
	}

	/** Room a "Label            Value" row needs: both texts plus a readable gap between them. */
	private int valueRowWidth(ConfigTree.Option option) {
		return this.textRenderer.getWidth(option.name) + 10 + this.textRenderer.getWidth(String.valueOf(option.get()));
	}

	/**
	 * The whole floating panel, drawn in one pass: title bar, the three controls, the live offset
	 * readout, Defaults and Done. The controls are the same twelve-pixel checkbox and value rows the
	 * list uses, not widgets.
	 */
	private void drawHudPanel(int mouseX, int mouseY) {
		int x = HudPanelState.x;
		int y = HudPanelState.y;
		boolean expanded = !HudPanelState.minimized;

		this.fill(x, y, x + hudPanelWidth, y + PANEL_TITLE_HEIGHT, PANEL_TITLE_COLOR);
		if (expanded) this.fill(x, y + PANEL_TITLE_HEIGHT, x + hudPanelWidth, y + hudPanelHeight, PANEL_BODY_COLOR);
		outline(x, y, hudPanelWidth, hudPanelHeight, PANEL_BORDER_COLOR);
		this.drawTextWithShadow(this.textRenderer,
			trim(category.name, hudPanelWidth - PANEL_PADDING * 2 - PANEL_MINIMIZE_SIZE - 2),
			x + PANEL_PADDING, y + 3, ListScreen.TEXT);

		HudEditorMath.Rect minimize = minimizeRect();
		drawButton(minimize.x(), minimize.y(), minimize.width(), minimize.height(),
			HudPanelState.minimized ? "+" : "-", true, minimize.contains(mouseX, mouseY));
		if (!expanded) return;

		int left = x + PANEL_PADDING;
		int right = left + panelContentWidth;
		drawPanelCheckboxRow(left, right, panelVisibleY, panelVisibleOption, panelVisibleReason, mouseX, mouseY);
		drawPanelValueRow(left, right, panelHorizontalY, panelHorizontalOption, panelHorizontalReason, mouseX, mouseY);
		drawPanelValueRow(left, right, panelVerticalY, panelVerticalOption, panelVerticalReason, mouseX, mouseY);

		this.drawTextWithShadow(this.textRenderer, readoutText(), left, panelReadoutY, ListScreen.TEXT_DIM);
		drawButton(left, panelDefaultsY, panelContentWidth, PANEL_ROW_HEIGHT, "Defaults", true,
			inPanelRow(mouseX, mouseY, left, right, panelDefaultsY));
		drawButton(left, panelDoneY, panelContentWidth, PANEL_ROW_HEIGHT, "Done", true,
			inPanelRow(mouseX, mouseY, left, right, panelDoneY));
	}

	private void drawPanelCheckboxRow(int left, int right, int rowY, ConfigTree.Option option, String reason,
			int mouseX, int mouseY) {
		boolean enabled = reason.isEmpty();
		boolean hovered = enabled && inPanelRow(mouseX, mouseY, left, right, rowY);
		int color = !enabled ? ListScreen.TEXT_OFF : hovered ? ListScreen.TEXT_HOVER : ListScreen.TEXT;
		if (hovered) this.fill(left - 1, rowY, right + 1, rowY + PANEL_ROW_HEIGHT, ListScreen.ROW_HOVER_BG);
		drawCheckbox(left, rowY + 2, Boolean.TRUE.equals(option.get()), enabled, hovered, color);
		int textX = left + ListScreen.CHECKBOX_SIZE + 4;
		this.drawTextWithShadow(this.textRenderer, trim(enabled ? option.name : reason, right - textX), textX, rowY + 2, color);
	}

	private void drawPanelValueRow(int left, int right, int rowY, ConfigTree.Option option, String reason,
			int mouseX, int mouseY) {
		boolean enabled = reason.isEmpty();
		boolean hovered = enabled && inPanelRow(mouseX, mouseY, left, right, rowY);
		int color = !enabled ? ListScreen.TEXT_OFF : hovered ? ListScreen.TEXT_HOVER : ListScreen.TEXT;
		if (hovered) this.fill(left - 1, rowY, right + 1, rowY + PANEL_ROW_HEIGHT, ListScreen.ROW_HOVER_BG);
		if (!enabled) {
			this.drawTextWithShadow(this.textRenderer, trim(reason, right - left), left, rowY + 2, color);
			return;
		}
		String value = String.valueOf(option.get());
		int valueWidth = this.textRenderer.getWidth(value);
		this.drawTextWithShadow(this.textRenderer, trim(option.name, right - left - valueWidth - 6), left, rowY + 2, color);
		this.drawTextWithShadow(this.textRenderer, value, right - valueWidth, rowY + 2,
			hovered ? ListScreen.TEXT_HOVER : ListScreen.TEXT_VALUE);
	}

	private static boolean inPanelRow(int mouseX, int mouseY, int left, int right, int rowY) {
		return mouseX >= left - 1 && mouseX <= right + 1 && mouseY >= rowY && mouseY < rowY + PANEL_ROW_HEIGHT;
	}

	private HudEditorMath.Rect minimizeRect() {
		return new HudEditorMath.Rect(HudPanelState.x + hudPanelWidth - PANEL_PADDING - PANEL_MINIMIZE_SIZE,
			HudPanelState.y + 2, PANEL_MINIMIZE_SIZE, PANEL_MINIMIZE_SIZE);
	}

	/** Dispatches a click that landed inside the panel. Anything not on a control drags the panel. */
	private void clickedHudPanel(int mouseX, int mouseY) {
		if (minimizeRect().contains(mouseX, mouseY)) {
			playClick();
			HudPanelState.minimized = !HudPanelState.minimized;
			return;
		}
		if (mouseY < HudPanelState.y + PANEL_TITLE_HEIGHT) {
			panelDragging = true;
			panelGrabDX = mouseX - HudPanelState.x;
			panelGrabDY = mouseY - HudPanelState.y;
			return;
		}
		if (HudPanelState.minimized) return;

		int left = HudPanelState.x + PANEL_PADDING;
		int right = left + panelContentWidth;
		if (panelVisibleReason.isEmpty() && inPanelRow(mouseX, mouseY, left, right, panelVisibleY)) {
			playClick();
			panelVisibleOption.set(!Boolean.TRUE.equals(panelVisibleOption.get()));
			// Without this the live preview would not show the change until the screen is closed.
			HudLayout.configUpdated = true;
			config.save();
			return;
		}
		if (panelHorizontalReason.isEmpty() && inPanelRow(mouseX, mouseY, left, right, panelHorizontalY)) {
			openPanelChoice(panelHorizontalOption);
			return;
		}
		if (panelVerticalReason.isEmpty() && inPanelRow(mouseX, mouseY, left, right, panelVerticalY)) {
			openPanelChoice(panelVerticalOption);
			return;
		}
		if (inPanelRow(mouseX, mouseY, left, right, panelDefaultsY)) {
			playClick();
			confirmDefaults();
			return;
		}
		if (inPanelRow(mouseX, mouseY, left, right, panelDoneY)) {
			playClick();
			done();
			return;
		}
		// Empty padding between the controls drags the panel too.
		panelDragging = true;
		panelGrabDX = mouseX - HudPanelState.x;
		panelGrabDY = mouseY - HudPanelState.y;
	}

	private void openPanelChoice(ConfigTree.Option option) {
		playClick();
		openPopup(new ChoicePopup(option.name, enumLabels(option), ((Enum<?>) option.get()).ordinal(), index -> {
			option.set(option.enumValues[index]);
			HudLayout.configUpdated = true;
			config.save();
		}));
	}

	private void drawHudElementOutlines() {
		if (!category.isGateOpen()) return;
		int color = elementDragging ? OUTLINE_ACTIVE_COLOR : OUTLINE_COLOR;
		for (HudEditorMath.Kind kind : dragKinds) {
			if (!HudLayout.visible(kind)) continue;
			HudEditorMath.Rect r = HudEditorMath.elementBounds(kind, HudLayout.scaledWidth, HudLayout.scaledHeight,
				HudLayout.xOffset(kind), HudLayout.yOffset(kind));
			outline(r.x(), r.y(), r.width(), r.height(), color);
		}
	}

	@Override
	protected void mouseClicked(int mouseX, int mouseY, int button) {
		// Sampled before the click is dispatched: a click that DISMISSES a popup must not also start
		// dragging whatever HUD element happened to be under the popup.
		boolean hadPopup = hasPopup();
		super.mouseClicked(mouseX, mouseY, button);
		if (hadPopup || button != 0 || !isHudElementScreen()) return;

		// The panel is drawn on top, so it wins any click inside its footprint, padding included.
		HudEditorMath.Rect panelRect = new HudEditorMath.Rect(HudPanelState.x, HudPanelState.y, hudPanelWidth, hudPanelHeight);
		if (panelRect.contains(mouseX, mouseY)) {
			clickedHudPanel(mouseX, mouseY);
			return;
		}

		// Nothing to hit-test without a live HUD frame to have published HudLayout's numbers.
		if (this.minecraft.world == null) return;
		if (!category.isGateOpen()) return;

		for (HudEditorMath.Kind kind : dragKinds) {
			if (!HudLayout.visible(kind)) continue;
			HudEditorMath.Rect rect = HudEditorMath.elementBounds(kind, HudLayout.scaledWidth, HudLayout.scaledHeight,
				HudLayout.xOffset(kind), HudLayout.yOffset(kind));
			if (rect.contains(mouseX, mouseY)) {
				elementDragging = true;
				elementDragStartMouseX = mouseX;
				elementDragStartMouseY = mouseY;
				elementDragStartH = ((Number) hOffsetOption.get()).intValue();
				elementDragStartV = ((Number) vOffsetOption.get()).intValue();
				return;
			}
		}
	}

	@Override
	protected void mouseReleased(int mouseX, int mouseY, int button) {
		super.mouseReleased(mouseX, mouseY, button);
		if (button == 0) {
			panelDragging = false;
			elementDragging = false;
		}
	}
}
