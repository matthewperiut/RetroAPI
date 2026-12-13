package com.periut.retronetwork.warm;

import com.periut.retroapi.entrypoint.RetroModInitializer;

import net.minecraft.block.entity.FurnaceBlockEntity;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;

/**
 * Public API of warm inventories and local machine simulation ({@code docs/retronetwork-warm-inventories.md}).
 * Mods reach it by reflection (the class is absent from standalone RetroAPI builds). Also the common entrypoint.
 */
public final class RetroWarm implements RetroModInitializer {

	public static final Logger LOGGER = LogManager.getLogger("RetroNetwork/Warm");

	private static final Map<Class<?>, BiConsumer<Object, Boolean>> PREDICTORS = new ConcurrentHashMap<>();
	private static final Map<Class<?>, BiConsumer<Object, Boolean>> RESOLVED = new ConcurrentHashMap<>();
	private static final BiConsumer<Object, Boolean> NONE = (a, b) -> { };
	private static final Map<String, BiConsumer<Object, int[]>> OPEN_HOOKS = new ConcurrentHashMap<>();

	@Override
	public void initRetro() {
		WarmChannels.init();
		registerPredictor(FurnaceBlockEntity.class, (o, complete) -> FurnaceModel.tick((FurnaceBlockEntity) o, complete));
	}

	/**
	 * A client-side model of a machine: {@code tick.accept(machine, complete)} advances a detached client copy of
	 * the block entity by one tick; {@code complete} says whether it may finish operations (move input to output).
	 * Call from common init: the server includes the block entity's NBT in warm entries of registered classes
	 * only, and the client reads that NBT into its copy ({@code readNbt}) only for them. The lambda runs on the
	 * client only. Subclasses inherit a registration.
	 */
	public static void registerPredictor(Class<?> cls, BiConsumer<Object, Boolean> tick) {
		PREDICTORS.put(cls, tick);
		RESOLVED.clear();
	}

	/** The predictor for this class or its nearest registered superclass, or null. */
	public static BiConsumer<Object, Boolean> predictor(Class<?> cls) {
		BiConsumer<Object, Boolean> p = RESOLVED.computeIfAbsent(cls, c -> {
			for (Class<?> k = c; k != null; k = k.getSuperclass()) {
				BiConsumer<Object, Boolean> found = PREDICTORS.get(k);
				if (found != null) return found;
			}
			return NONE;
		});
		return p == NONE ? null : p;
	}

	/**
	 * Client: called after a screen for {@code guiId} was opened locally from the warm cache, with the screen and
	 * the block position {@code {x, y, z}}, before the server's window arrives.
	 */
	public static void onLocalOpen(String guiId, BiConsumer<Object, int[]> hook) {
		OPEN_HOOKS.put(guiId, hook);
	}

	public static BiConsumer<Object, int[]> openHook(String guiId) {
		return OPEN_HOOKS.get(guiId);
	}

	/** Client: whether ComputerCraft should open terminals at once and echo typing locally. */
	public static boolean terminals() {
		return WarmConfig.on(WarmConfig.CLIENT.terminals);
	}
}
