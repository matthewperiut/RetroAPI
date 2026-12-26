package com.periut.retrotweaks.feature.options;

import com.periut.retrotweaks.compat.ApiBridge;
import com.periut.retrotweaks.compat.Mods;
import com.periut.retrotweaks.config.Config;
import com.periut.retrotweaks.config.Enums;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.option.Option;

import org.lwjgl.input.Keyboard;
import net.minecraft.client.util.ScreenScaler;

/**
 * The video settings b1.7.3 never had, added as real entries in vanilla's {@code Option} enum.
 * From UniTweaks.
 *
 * <p>They have to be enum constants because every part of the options machinery - buttons, sliders,
 * saving to options.txt - is keyed on {@code Option}. The constants are appended from the enum's own
 * class initialiser; see {@code OptionMixin}.
 *
 * <p>Values are held here rather than on {@code GameOptions} and saved under their own keys, so
 * adding or removing the jar never leaves unreadable lines in options.txt.
 */
@Environment(EnvType.CLIENT)
public final class ModOptions {

	private ModOptions() {}

	/**
	 * Forces vanilla's {@code Option} enum to initialise, which is what makes the eight settings below
	 * exist: {@code OptionMixin} appends them from inside {@code Option.<clinit>}, and nothing on the
	 * startup path touches {@code Option}. Without this call from the client entry point the handles
	 * stay null and every saved override is ignored until the options screen is first opened.
	 *
	 * <p>{@code values()} rather than a constant read: it cannot be optimised away.
	 */
	public static void ensureRegistered() {
		Option.values();
	}

	// Filled in by OptionMixin as the enum initialises - see ensureRegistered().
	public static Option fogDensityOption;
	public static Option cloudsOption;
	public static Option cloudHeightOption;
	public static Option fpsLimitOption;
	public static Option renderDistanceOption;
	public static Option brightnessOption;
	public static Option guiScaleOption;
	public static Option fovOption;

	/**
	 * Where each slider starts on a fresh install, all 0..1 as the vanilla slider widget expects.
	 *
	 * <p>Two are deliberately not at the end of their track: fog density sits where
	 * {@link #fogMultiplier()} reads 1.0 (vanilla fog; the top end is 400%), and render distance where
	 * {@link #renderDistanceChunks()} reads 12, vanilla's own "Far".
	 *
	 * <p>Named constants because the config screen's "Defaults" puts them back - see
	 * {@link #restoreVideoDefaults}.
	 */
	public static final float DEFAULT_FOG_DENSITY = 0.2F;
	public static final float DEFAULT_CLOUD_HEIGHT = 0.0F;
	/** The VSync stop. */
	public static final float DEFAULT_FPS_LIMIT = 0.0F;
	public static final float DEFAULT_RENDER_DISTANCE = 10.0F / 30.0F;
	public static final float DEFAULT_BRIGHTNESS = 0.0F;
	public static final float DEFAULT_GUI_SCALE = 0.0F;
	public static final float DEFAULT_FOV = 0.0F;
	public static final boolean DEFAULT_CLOUDS = true;

	/** Live slider positions. Anything already in the options file wins over the defaults above at
	 *  startup - see {@code GameOptionsMixin.retrotweaks$load}. */
	public static float fogDensity = DEFAULT_FOG_DENSITY;
	public static float cloudHeight = DEFAULT_CLOUD_HEIGHT;
	public static float fpsLimit = DEFAULT_FPS_LIMIT;
	public static float renderDistance = DEFAULT_RENDER_DISTANCE;
	public static float brightness = DEFAULT_BRIGHTNESS;
	public static float guiScale = DEFAULT_GUI_SCALE;
	public static float fov = DEFAULT_FOV;

	/**
	 * Hotbar-scroll input accumulated for the current frame while {@code ModKeyBindings.ZOOM} is
	 * held; consumed and reset by {@code GameRendererFovMixin.getFovMultiplier} every call. From
	 * UniTweaks' {@code ModOptions.zoomFovOffset}.
	 */
	public static float zoomFovOffset = 0.0F;

	public static void addZoomFovOffset(float offset) {
		zoomFovOffset = offset;
	}

	/** The GUI scale actually in force. Separate so dragging the slider does not thrash the layout. */
	public static float realGuiScale = DEFAULT_GUI_SCALE;

	public static boolean clouds = DEFAULT_CLOUDS;

	/**
	 * Puts all eight video settings back to the values a fresh install starts with, and writes them out.
	 *
	 * <p>The fields are assigned directly rather than through {@code GameOptions.setFloat}: that path is
	 * cancelled for any option whose override flag is off (see {@code GameOptionsMixin}), which would
	 * exempt exactly those settings from the reset. {@code GameOptions.save} is extended by the same
	 * mixin to write the RetroTweaks file alongside vanilla's.
	 */
	public static void restoreVideoDefaults(Minecraft minecraft) {
		fogDensity = DEFAULT_FOG_DENSITY;
		cloudHeight = DEFAULT_CLOUD_HEIGHT;
		fpsLimit = DEFAULT_FPS_LIMIT;
		renderDistance = DEFAULT_RENDER_DISTANCE;
		brightness = DEFAULT_BRIGHTNESS;
		guiScale = realGuiScale = DEFAULT_GUI_SCALE;
		fov = DEFAULT_FOV;
		clouds = DEFAULT_CLOUDS;
		if (minecraft == null || minecraft.options == null) return;
		minecraft.options.save();
		// The GUI scale just changed under the open screen; rebuild it at the new size, exactly as
		// releasing that slider does.
		refreshScreen(minecraft);
	}

	/** True while the third-person camera is looking back at the player. */
	public static boolean frontView = false;

	/** Whether the camera is currently front-facing (Normal and Hide HUD both add the front view). */
	public static boolean isFrontView(Minecraft minecraft) {
		return !Mods.HAS_UNITWEAKS && Config.INTERFACE.frontViewThirdPerson != Enums.FrontView.DISABLED && frontView
			&& minecraft != null && minecraft.options != null && minecraft.options.thirdPerson;
	}

	/** Hide HUD mode: no crosshair in either third-person view (back or front). Normal leaves the HUD alone. */
	public static boolean hideThirdPersonCrosshair(Minecraft minecraft) {
		return !Mods.HAS_UNITWEAKS && Config.INTERFACE.frontViewThirdPerson == Enums.FrontView.HIDE_HUD
			&& minecraft != null && minecraft.options != null && minecraft.options.thirdPerson;
	}

	/** Cloud height in blocks. Vanilla draws them at 108. */
	public static float cloudHeightBlocks() {
		return 108.0F + cloudHeight * 128.0F;
	}

	/** Fog distance multiplier. 1.0 is vanilla. */
	public static float fogMultiplier() {
		// Below 1 thickens the fog, above 1 pushes it back; the range is deliberately generous
		// because "how far can I see" is the whole point of the slider.
		return 0.25F + fogDensity * 3.75F;
	}

	/** The three things the FPS limit slider can select. */
	public enum FrameLimitMode { VSYNC, CAPPED, UNLIMITED }

	/**
	 * Stops between the slider's two ends, exclusive of the ends themselves: VSync (index 0), then
	 * 10 fps through 250 fps in steps of ten (indices 1..25), then Unlimited (index 26) - 27 stops,
	 * 26 gaps. {@link #frameLimitStopIndex()} is {@code round(fpsLimit * FRAME_LIMIT_STEPS)}, so every
	 * index lands on a whole stop and nothing in between is ever selectable or displayed.
	 */
	private static final int FRAME_LIMIT_STEPS = 26;

	/** The slider's raw 0..1 position resolved onto its nearest stop, 0..{@link #FRAME_LIMIT_STEPS}. */
	public static int frameLimitStopIndex() {
		int index = Math.round(fpsLimit * FRAME_LIMIT_STEPS);
		return Math.max(0, Math.min(FRAME_LIMIT_STEPS, index));
	}

	/** Which of the three states {@link #frameLimitStopIndex()} currently selects. */
	public static FrameLimitMode frameLimitMode() {
		int index = frameLimitStopIndex();
		if (index == 0) return FrameLimitMode.VSYNC;
		if (index == FRAME_LIMIT_STEPS) return FrameLimitMode.UNLIMITED;
		return FrameLimitMode.CAPPED;
	}

	/**
	 * The fps target in {@link FrameLimitMode#CAPPED}, 10..250 in steps of ten. Meaningless in either
	 * other mode (0 at the VSync stop, 260 at the Unlimited stop) - callers must check
	 * {@link #frameLimitMode()} first.
	 */
	public static int frameLimit() {
		return frameLimitStopIndex() * 10;
	}

	/**
	 * Rounds a raw 0..1 slider position onto the stop it is currently displaying, the FPS-limit
	 * counterpart of {@link #snapToGuiScaleStep}. Uses {@link #frameLimitStopIndex()}'s {@code round},
	 * not {@code floor}: unlike GUI scale, stop 0 (VSync) is a real selectable state.
	 */
	public static float snapToFpsLimitStep(float value) {
		float clamped = Math.max(0.0F, Math.min(1.0F, value));
		return Math.round(clamped * FRAME_LIMIT_STEPS) / (float) FRAME_LIMIT_STEPS;
	}

	/** True when the FPS limit override flag is on, whatever mode it is currently set to. */
	public static boolean fpsLimitEnabled() {
		return enabled(fpsLimitOption);
	}

	/**
	 * True when RetroTweaks' own numeric frame pacing - the vanilla Performance-tier override in
	 * {@code FpsLimitMixin} and the {@code Display.sync} call in {@code FpsLimitSyncMixin} - should
	 * govern the frame rate: the config toggle is on AND something can act on a numeric target.
	 *
	 * <p>That is when RetroDragon is absent (vanilla LWJGL 2 {@code Display.sync} paces it) or new
	 * enough (0.1.6+) to take the cap through {@code RetroSettings.setFrameLimit}. It stands down
	 * only for an older RetroDragon, where nothing would act on the target.
	 *
	 * <p>VSync is deliberately NOT gated by this - {@code FpsLimitSyncMixin}'s VSync block checks
	 * {@link #fpsLimitEnabled()} alone, because VSync is a driver-level swap interval that works on
	 * both backends.
	 */
	public static boolean fpsLimitActive() {
		return fpsLimitEnabled()
			&& !Mods.HAS_RETRODRAGON_WITHOUT_SYNC;
	}

	/**
	 * True unless the slider sits at Unlimited: both VSync and a numeric cap count as "limited", which
	 * is all vanilla's Performance-tier bookkeeping in {@code FpsLimitMixin} cares about. Where a
	 * numeric fps value is needed, check for {@link FrameLimitMode#CAPPED} instead.
	 */
	public static boolean frameLimited() {
		return frameLimitMode() != FrameLimitMode.UNLIMITED;
	}

	/**
	 * Render distance in chunks, beyond vanilla's four fixed steps: 2..{@link
	 * #MAX_RENDER_DISTANCE_CHUNKS}. Matches UniTweaks' {@code getRenderDistanceChunks()} except that
	 * it rounds where UniTweaks floors.
	 */
	public static int renderDistanceChunks() {
		return 2 + Math.round(renderDistance * 30.0F);
	}

	/**
	 * The highest {@link #renderDistanceChunks()} can return - UniTweaks' own {@code maxRenderDistance}.
	 * Do not raise it: {@code WorldRendererMixin} sizes the chunk grid at {@code chunks * 2 + 1} per
	 * axis, so 32 already means 65 against vanilla's worst case of 26 - roughly 6x the
	 * {@code ChunkBuilder} objects.
	 */
	public static final int MAX_RENDER_DISTANCE_CHUNKS = 32;

	/** Inverse of {@link #renderDistanceChunks()}: the slider position that displays as {@code chunks}. */
	public static void setRenderDistanceChunks(int chunks) {
		renderDistance = (chunks - 2) / 30.0F;
	}

	/**
	 * Steps the render distance through 2 (Tiny), 4 (Short), 8 (Normal), 12 (Far), forward or, with
	 * Shift held, backward. Bound to the vanilla render-distance key by
	 * {@code MinecraftRenderDistanceMixin} so that key still works once the slider has replaced
	 * vanilla's four-tier option. From UniTweaks' {@code ModOptions.cycleRenderDistance()}.
	 */
	public static void cycleRenderDistance() {
		boolean inverted = Keyboard.isKeyDown(Keyboard.KEY_LSHIFT) || Keyboard.isKeyDown(Keyboard.KEY_RSHIFT);
		int chunks = renderDistanceChunks();
		if (chunks <= 3) {
			setRenderDistanceChunks(inverted ? 12 : 4);
		} else if (chunks <= 7) {
			setRenderDistanceChunks(inverted ? 2 : 8);
		} else if (chunks <= 11) {
			setRenderDistanceChunks(inverted ? 4 : 12);
		} else {
			setRenderDistanceChunks(inverted ? 8 : 2);
		}
		renderDistance = Math.max(0.0F, Math.min(1.0F, renderDistance));
	}

	/** Extra brightness added to the world light table, 0 for vanilla. */
	public static float brightnessBoost() {
		return brightness;
	}

	/**
	 * Approximate FOV in degrees for the slider's own label: vanilla's 70 plus up to +-40 from the
	 * slider position. Matches UniTweaks' {@code getFovInDegrees()}; the actual FOV applied to the
	 * render also accounts for water and low health, which this ignores same as UniTweaks does.
	 */
	public static int fovDegrees() {
		return Math.round(70.0F + fov * 40.0F);
	}

	/**
	 * The offset {@code GameRendererFovMixin} adds onto whatever vanilla already computed for the
	 * frame (water, low health, etc.), rather than replacing it outright. Matches UniTweaks'
	 * {@code getFovOffsetInDegrees()}.
	 */
	public static int fovOffsetDegrees() {
		return Math.round(fov * 40.0F);
	}

	/**
	 * Highest GUI scale this window can actually reach, so the slider never offers a step that does
	 * nothing (UniTweaks hardcodes 8). Kept up to date by {@code ScreenScalerMixin} every frame; 8
	 * until the first frame.
	 */
	private static int guiScaleMaxSteps = 8;

	/**
	 * Recomputes the reachable ceiling from a framebuffer size. This is vanilla's own limit, read off
	 * {@code ScreenScaler}'s loop: it stops raising the factor once {@code width/(factor+1) < 320} or
	 * {@code height/(factor+1) < 240}, so the largest usable factor is {@code min(w/320, h/240)}.
	 */
	public static void updateGuiScaleCeiling(int framebufferWidth, int framebufferHeight) {
		guiScaleMaxSteps = Math.max(1, Math.min(framebufferWidth / 320, framebufferHeight / 240));
	}

	/** Highest step the slider currently offers. 0 ("auto") sits below 1..this. */
	public static int guiScaleCeiling() {
		return guiScaleMaxSteps;
	}

	/**
	 * The scale actually applied to the render, e.g. by {@code ScreenScalerMixin}:
	 * {@code floor(x * ceiling)} (UniTweaks uses {@code floor(x * 8)}). 0 means "auto" - vanilla
	 * reads it as 1000 and takes the largest that fits.
	 */
	public static int guiScaleSteps() {
		return (int) Math.floor(realGuiScale * guiScaleMaxSteps);
	}

	/**
	 * The scale the slider is currently showing, updated every frame while dragging. Separate from
	 * {@link #guiScaleSteps()} so the label tracks the drag live even though the render is only
	 * re-applied on release - see {@code GameOptionsMixin.retrotweaks$setFloat}.
	 */
	public static int guiScaleDisplaySteps() {
		return (int) Math.floor(guiScale * guiScaleMaxSteps);
	}

	/**
	 * Rounds a raw 0..1 slider position onto the step it is currently displaying, so releasing the
	 * mouse lands the handle on a whole scale. Same {@code floor} and ceiling as
	 * {@link #guiScaleDisplaySteps()} on purpose, or the value would jump under the cursor on release.
	 */
	public static float snapToGuiScaleStep(float value) {
		float clamped = Math.max(0.0F, Math.min(1.0F, value));
		return (int) Math.floor(clamped * guiScaleMaxSteps) / (float) guiScaleMaxSteps;
	}

	/** True when the option exists and its config override flag is on. */
	public static boolean enabled(Option option) {
		Config.VideoSettings video = Config.GRAPHICS.video;
		if (option == null) return false;
		if (option == fogDensityOption) return video.fogDensityOverride;
		if (option == cloudsOption) return video.cloudsToggle;
		if (option == cloudHeightOption) return video.cloudHeightOverride;
		if (option == fpsLimitOption) return video.fpsLimitOverride;
		if (option == renderDistanceOption) return video.renderDistanceOverride;
		if (option == brightnessOption) return video.brightnessOverride;
		if (option == guiScaleOption) return video.guiScaleOverride;
		if (option == fovOption) return video.fovOverride;
		return false;
	}

	/** True when this is one of ours at all, whatever the config says. */
	public static boolean isModOption(Option option) {
		return option != null && (option == fogDensityOption || option == cloudsOption
			|| option == cloudHeightOption || option == fpsLimitOption
			|| option == renderDistanceOption || option == brightnessOption
			|| option == guiScaleOption || option == fovOption);
	}

	/**
	 * The "Label: " prefix {@code GameOptionsMixin.retrotweaks$getString} prepends to one of our
	 * options' value text; also used by {@link com.periut.retrotweaks.client.gui.ConfigScreen}'s
	 * Graphics-tab rows so the two never drift.
	 */
	public static String optionLabel(Option option) {
		if (option == fogDensityOption) return "Fog Density: ";
		if (option == cloudsOption) return "Clouds: ";
		if (option == cloudHeightOption) return "Cloud Height: ";
		if (option == fpsLimitOption) return "FPS Limit: ";
		if (option == renderDistanceOption) return "Render Distance: ";
		if (option == brightnessOption) return "Brightness: ";
		if (option == fovOption) return "FOV: ";
		return "GUI Scale: ";
	}

	/** Redraws the current screen after a GUI scale change so it does not sit at the old size. */
	public static void refreshScreen(Minecraft minecraft) {
		if (minecraft == null || minecraft.currentScreen == null) return;
		ScreenScaler scaler =
			new ScreenScaler(minecraft.options, minecraft.displayWidth, minecraft.displayHeight);
		minecraft.currentScreen.init(minecraft, scaler.getScaledWidth(), scaler.getScaledHeight());
	}
}
