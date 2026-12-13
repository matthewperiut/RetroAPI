package com.periut.retroapi.world;

import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import com.periut.retroapi.mixin.client.WorldRegionAccessor;
import net.minecraft.world.WorldRegion;

/**
 * BlockView helpers. The one everybody needs: {@link #unwrap}, because chunk rendering
 * hands renderers (and anything they call, like color providers or mixin handlers) a
 * {@code WorldRegion} wrapper rather than the World itself, so naive
 * {@code view instanceof World} checks silently fail during rendering.
 */
public final class RetroWorlds {

	private RetroWorlds() {}

	/**
	 * The World behind a BlockView: the view itself, the world inside a render-time
	 * {@code WorldRegion}, or null for world-less views (item-form rendering).
	 */
	public static World unwrap(BlockView view) {
		if (view instanceof World) {
			return (World) view;
		}
		if (view == null) {
			return null;
		}
		// WorldRegion is a client rendering class that a dedicated server does not have; its
		// reference lives in a holder class, and that class is only touched on the client. A
		// server can still be handed a view that is not a World (a mod's own wrapper): that
		// has no world to give, so null.
		return CLIENT ? RegionUnwrap.tryUnwrap(view) : null;
	}

	/** True on the client. Asked of the loader, so this class never names a client class to find out. */
	static final boolean CLIENT = isClient();

	private static boolean isClient() {
		try {
			return net.fabricmc.loader.api.FabricLoader.getInstance().getEnvironmentType() == net.fabricmc.api.EnvType.CLIENT;
		} catch (RuntimeException | LinkageError e) {
			return false; // no running loader (offline tests): treat as a server, the side without client classes
		}
	}

	/**
	 * One object per world, created the first time it is asked for and kept by the world itself, so it
	 * is freed with the world. Use this for a mod's per-world state (an energy net, a generator, a
	 * cache) instead of a static {@code Map<World, T>}: even a {@code WeakHashMap} never lets go of a
	 * world when {@code T} points back at it, and then every world a player has visited stays in memory.
	 *
	 * @param key anything unique to the caller: its class, or a {@code "modid:name"} string
	 */
	@SuppressWarnings("unchecked")
	public static <T> T attached(World world, Object key, java.util.function.Function<World, T> create) {
		java.util.Map<Object, Object> attached = ((WorldAttachments) world).retroapi$attached();
		Object value = attached.get(key);
		if (value == null) {
			// Not computeIfAbsent: create may attach something of its own.
			value = create.apply(world);
			attached.put(key, value);
		}
		return (T) value;
	}

	/** Says whether a chunk must stay loaded; see {@link #addChunkKeeper}. */
	@FunctionalInterface
	public interface ChunkKeeper {
		boolean keepLoaded(World world, int chunkX, int chunkZ);
	}

	private static final java.util.List<ChunkKeeper> CHUNK_KEEPERS = new java.util.concurrent.CopyOnWriteArrayList<>();

	/**
	 * For chunk loaders: registers a rule for chunks that must not be unloaded just because no player
	 * is near. Asked for a singleplayer world when something is about to unload a far chunk; a dedicated
	 * server's own unloading is not routed through here.
	 */
	public static void addChunkKeeper(ChunkKeeper keeper) {
		CHUNK_KEEPERS.add(keeper);
	}

	/** True when any registered {@link ChunkKeeper} wants this chunk kept. */
	public static boolean keepsChunkLoaded(World world, int chunkX, int chunkZ) {
		for (ChunkKeeper keeper : CHUNK_KEEPERS) {
			if (keeper.keepLoaded(world, chunkX, chunkZ)) {
				return true;
			}
		}
		return false;
	}

	private static final class RegionUnwrap {
		static World tryUnwrap(BlockView view) {
			if (view instanceof WorldRegion) {
				return ((WorldRegionAccessor) view).retroapi$getWorld();
			}
			return null;
		}
	}
}
