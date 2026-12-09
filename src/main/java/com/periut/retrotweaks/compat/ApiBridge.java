package com.periut.retrotweaks.compat;

import com.periut.retroapi.register.recipe.RetroRecipes;
import com.periut.retrotweaks.RetroTweaks;

import net.minecraft.item.ItemStack;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

/**
 * Talks to the truly optional mods (StationAPI, RetroDragon) without compiling against them.
 *
 * <p>Each lookup is resolved once by name through {@link MethodHandles} and cached; if the class is
 * absent, or its signature has moved, the handle stays null and the caller gets the documented
 * fallback. Anything else that needs an optional mod's knowledge should be added here rather than
 * reaching for a hard dependency. RetroAPI ships in this same jar and is simply called directly.
 */
public final class ApiBridge {

	private ApiBridge() {}

	// --- StationAPI recipes: a fuel or smelting recipe registered through StationAPI is invisible to
	// vanilla's furnace tables, so the inventory tweaks ask it first. ---

	private static final MethodHandle STATION_FUEL_TIME = find(
		"net.modificationstation.stationapi.api.recipe.FuelRegistry", "getFuelTime",
		MethodType.methodType(int.class, ItemStack.class));

	private static final MethodHandle STATION_SMELTING_RESULT = find(
		"net.modificationstation.stationapi.api.recipe.SmeltingRegistry", "getResultFor",
		MethodType.methodType(ItemStack.class, ItemStack.class));

	/** Burn time in ticks (0 when not fuel): StationAPI's answer when it has one, else RetroAPI's full furnace table. */
	public static int fuelTime(ItemStack stack) {
		Integer station = call(STATION_FUEL_TIME, null, null, stack);
		return station != null ? station : RetroRecipes.getTotalFuelTime(stack);
	}

	/**
	 * What the stack smelts into according to StationAPI, or {@code null} when it cannot answer -
	 * which is not the same as "does not smelt", so the caller must still ask vanilla.
	 */
	public static ItemStack smeltingResult(ItemStack stack) {
		return call(STATION_SMELTING_RESULT, null, null, stack);
	}

	/**
	 * Looks up a public static method, or returns null if the class or the method is not there.
	 * A missing class is the normal case (the mod is not installed) and is not logged; a class that
	 * is present but missing the method means the API moved, which is worth a line in the log.
	 */
	private static MethodHandle find(String className, String methodName, MethodType type) {
		return find(className, methodName, type, true);
	}

	/** As above; {@code warnIfMissing=false} for optional methods an installed mod may not have yet. */
	private static MethodHandle find(String className, String methodName, MethodType type, boolean warnIfMissing) {
		Class<?> owner;
		try {
			owner = Class.forName(className);
		} catch (ClassNotFoundException | LinkageError e) {
			return null;
		}
		try {
			return MethodHandles.lookup().findStatic(owner, methodName, type);
		} catch (ReflectiveOperationException | LinkageError e) {
			if (!warnIfMissing) return null;
			RetroTweaks.LOGGER.warn("{} is installed but {}.{} was not where RetroTweaks expected it; "
				+ "falling back to vanilla for this lookup", className, className, methodName);
			return null;
		}
	}

	/**
	 * Invokes {@code handle}, or returns {@code fallback} when the handle is null or the call throws.
	 * A throw is logged only when {@code warnName} (the RetroSettings method name) is given.
	 */
	@SuppressWarnings("unchecked")
	private static <T> T call(MethodHandle handle, T fallback, String warnName, Object... args) {
		if (handle == null) return fallback;
		try {
			return (T) handle.invokeWithArguments(args);
		} catch (Throwable t) {
			if (warnName != null) {
				RetroTweaks.LOGGER.warn("RetroDragon is installed but RetroSettings.{} failed", warnName, t);
			}
			return fallback;
		}
	}

	// --- RetroDragon runtime settings. RGSS/mipmaps arrived in 0.1.5, the frame limit in 0.1.6 and
	// render scale in 0.1.7, hence one has*() per group: an older RetroDragon resolves the newer
	// handles to null exactly as an absent one does, and either way there is nothing to call. ---

	private static MethodHandle retroDragon(String method, Class<?> returnType, Class<?>... params) {
		return find("com.periut.retrodragon.api.RetroSettings", method, MethodType.methodType(returnType, params));
	}

	/** Like {@link #retroDragon} but silent when absent: for methods some RetroDragon versions lack (FXAA before 0.2.5, the frame limit from 0.2.3 on). */
	private static MethodHandle retroDragonOptional(String method, Class<?> returnType, Class<?>... params) {
		return find("com.periut.retrodragon.api.RetroSettings", method, MethodType.methodType(returnType, params), false);
	}

	private static final MethodHandle RETRODRAGON_IS_RGSS = retroDragon("isRgss", boolean.class);
	private static final MethodHandle RETRODRAGON_SET_RGSS = retroDragon("setRgss", void.class, boolean.class);
	private static final MethodHandle RETRODRAGON_IS_MIPMAP = retroDragon("isMipmap", boolean.class);
	private static final MethodHandle RETRODRAGON_SET_MIPMAP = retroDragon("setMipmap", void.class, boolean.class);
	private static final MethodHandle RETRODRAGON_IS_FXAA = retroDragonOptional("isFxaa", boolean.class);
	private static final MethodHandle RETRODRAGON_SET_FXAA = retroDragonOptional("setFxaa", void.class, boolean.class);
	private static final MethodHandle RETRODRAGON_IS_GREEDY_MESHING = retroDragonOptional("isGreedyMeshing", boolean.class);
	private static final MethodHandle RETRODRAGON_SET_GREEDY_MESHING = retroDragonOptional("setGreedyMeshing", void.class, boolean.class);
	private static final MethodHandle RETRODRAGON_IS_FAST_TEXT = retroDragonOptional("isFastText", boolean.class);
	private static final MethodHandle RETRODRAGON_SET_FAST_TEXT = retroDragonOptional("setFastText", void.class, boolean.class);
	private static final MethodHandle RETRODRAGON_GET_FRAME_LIMIT = retroDragonOptional("getFrameLimit", int.class);
	private static final MethodHandle RETRODRAGON_SET_FRAME_LIMIT = retroDragonOptional("setFrameLimit", void.class, int.class);
	private static final MethodHandle RETRODRAGON_GET_RENDER_SCALE = retroDragon("getRenderScale", float.class);
	private static final MethodHandle RETRODRAGON_SET_RENDER_SCALE = retroDragon("setRenderScale", float.class, float.class);
	private static final MethodHandle RETRODRAGON_GET_SCALE_FILTER = retroDragon("getScaleFilter", String.class);
	private static final MethodHandle RETRODRAGON_SET_SCALE_FILTER = retroDragon("setScaleFilter", String.class, String.class);
	private static final MethodHandle RETRODRAGON_GET_AVAILABLE_SCALE_FILTERS =
		retroDragon("getAvailableScaleFilters", String[].class, boolean.class);

	/** True when RetroDragon's numeric frame limit (0.1.6+) is installed and resolved. */
	public static boolean hasFrameLimit() {
		return RETRODRAGON_GET_FRAME_LIMIT != null && RETRODRAGON_SET_FRAME_LIMIT != null;
	}

	/**
	 * Sets RetroDragon's frame cap. {@code fps <= 0} clears it. A no-op when RetroDragon is absent
	 * (or the call fails), where {@code Display.sync} does the pacing instead.
	 */
	public static void setFrameLimit(int fps) {
		call(RETRODRAGON_SET_FRAME_LIMIT, null, null, fps);
	}

	/**
	 * True when RetroDragon's live RGSS/Mipmap toggles (0.1.5+) are installed and resolved. When
	 * false the caller should leave the vanilla Advanced OpenGL button alone.
	 */
	public static boolean hasRetroDragonSettings() {
		return RETRODRAGON_IS_RGSS != null && RETRODRAGON_SET_RGSS != null
			&& RETRODRAGON_IS_MIPMAP != null && RETRODRAGON_SET_MIPMAP != null;
	}

	/** True when RetroDragon's FXAA toggle (not in RetroDragon through 0.1.15) is installed and resolved. */
	public static boolean hasFxaa() {
		return RETRODRAGON_IS_FXAA != null && RETRODRAGON_SET_FXAA != null;
	}

	/** Whether RetroDragon applies FXAA to the world. False when absent. */
	public static boolean isFxaa() {
		return call(RETRODRAGON_IS_FXAA, false, null);
	}

	/** Sets RetroDragon's FXAA toggle; takes effect on the next frame. A no-op when absent. */
	public static void setFxaa(boolean enabled) {
		call(RETRODRAGON_SET_FXAA, null, "setFxaa", enabled);
	}

	/** True when RetroDragon's greedy meshing toggle (0.2.7+) is installed and resolved. */
	public static boolean hasGreedyMeshing() {
		return RETRODRAGON_IS_GREEDY_MESHING != null && RETRODRAGON_SET_GREEDY_MESHING != null;
	}

	/** Whether RetroDragon merges identical faces into larger quads. False when absent. */
	public static boolean isGreedyMeshing() {
		return call(RETRODRAGON_IS_GREEDY_MESHING, false, null);
	}

	/**
	 * Sets RetroDragon's greedy meshing toggle, which it saves to its own config. A change remeshes
	 * every loaded chunk, so do not call this per frame. A no-op when absent.
	 */
	public static void setGreedyMeshing(boolean enabled) {
		call(RETRODRAGON_SET_GREEDY_MESHING, null, "setGreedyMeshing", enabled);
	}

	/** True when RetroDragon's fast text toggle (0.2.7+) is installed and resolved. */
	public static boolean hasFastText() {
		return RETRODRAGON_IS_FAST_TEXT != null && RETRODRAGON_SET_FAST_TEXT != null;
	}

	/** Whether RetroDragon draws text in one batch per string. False when absent. */
	public static boolean isFastText() {
		return call(RETRODRAGON_IS_FAST_TEXT, false, null);
	}

	/** Sets RetroDragon's fast text toggle, which it saves to its own config. A no-op when absent. */
	public static void setFastText(boolean enabled) {
		call(RETRODRAGON_SET_FAST_TEXT, null, "setFastText", enabled);
	}

	/** Whether RetroDragon's terrain shader currently applies RGSS. False when absent. */
	public static boolean isRgss() {
		return call(RETRODRAGON_IS_RGSS, false, null);
	}

	/** Sets RetroDragon's RGSS toggle. Instant on both of its backends. A no-op when absent. */
	public static void setRgss(boolean enabled) {
		call(RETRODRAGON_SET_RGSS, null, "setRgss", enabled);
	}

	/** Whether RetroDragon currently samples the terrain mip chain. False when absent. */
	public static boolean isMipmap() {
		return call(RETRODRAGON_IS_MIPMAP, false, null);
	}

	/**
	 * Sets RetroDragon's mipmap toggle. A no-op when absent. Turning it OFF is free; turning it ON
	 * rebuilds and re-uploads the block atlas mip chain synchronously on the render thread, so do not
	 * call this in a loop or per frame.
	 */
	public static void setMipmap(boolean enabled) {
		call(RETRODRAGON_SET_MIPMAP, null, "setMipmap", enabled);
	}

	/**
	 * True when RetroDragon's live render-scale API (0.1.7+) is installed and resolved. When false
	 * the Graphics tab should draw nothing that depends on it.
	 */
	public static boolean hasRenderScale() {
		return RETRODRAGON_GET_RENDER_SCALE != null && RETRODRAGON_SET_RENDER_SCALE != null
			&& RETRODRAGON_GET_SCALE_FILTER != null && RETRODRAGON_SET_SCALE_FILTER != null
			&& RETRODRAGON_GET_AVAILABLE_SCALE_FILTERS != null;
	}

	/**
	 * The world's render resolution as a multiple of the window's logical size. RetroDragon seeds it
	 * from the window's pixels-per-point (2.0 on an untouched HiDPI window), so read this rather than
	 * assume 1.0. Returns 1.0 when absent; gate on {@link #hasRenderScale()} first.
	 */
	public static float getRenderScale() {
		return call(RETRODRAGON_GET_RENDER_SCALE, 1.0F, null);
	}

	/**
	 * Requests a new render scale. RetroDragon clamps to {@code [0.1, 4.0]} and returns the value it
	 * actually adopted - the caller MUST display that return value rather than what it asked for.
	 * Returns the requested value unchanged when absent.
	 */
	public static float setRenderScale(float scale) {
		return call(RETRODRAGON_SET_RENDER_SCALE, scale, "setRenderScale", scale);
	}

	/** The resample filter currently resolving the world target back to the window. "" when absent. */
	public static String getScaleFilter() {
		return call(RETRODRAGON_GET_SCALE_FILTER, "", null);
	}

	/**
	 * Sets the resample filter by name. RetroDragon falls back on an unknown or unavailable name
	 * rather than throwing, and returns the filter actually in force - same "trust the return value"
	 * contract as {@link #setRenderScale}. Returns the requested name unchanged when absent.
	 */
	public static String setScaleFilter(String name) {
		return call(RETRODRAGON_SET_SCALE_FILTER, name, "setScaleFilter", name);
	}

	/**
	 * The filters usable right now for the given direction ({@code upscale = true} when render scale
	 * is below 1.0, {@code false} for supersampling at or above it). Availability changes at runtime
	 * (backend-only filters, upsamplers offered only below 1.0), so re-ask every time rather than
	 * caching. Never null; empty when absent or when nothing is on offer in that direction.
	 */
	public static String[] getAvailableScaleFilters(boolean upscale) {
		String[] filters = call(RETRODRAGON_GET_AVAILABLE_SCALE_FILTERS, null, null, upscale);
		return filters != null ? filters : new String[0];
	}
}
