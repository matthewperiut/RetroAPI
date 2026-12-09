package com.periut.retroapi.fluid;

import net.minecraft.world.World;

import com.periut.retroapi.registry.ContentKeyedMap;

/**
 * Block id + side -> {@link FluidStorage}, the beta stand-in for Fabric's {@code BlockApiLookup}. Register
 * providers from {@code initRetro()} only; {@link #find} is then safe from any thread that may read the
 * world.
 *
 * <pre>{@code
 * FluidLookup.register(tank.id, (world, x, y, z, side) ->
 *     ((TankBlockEntity) world.getBlockEntity(x, y, z)).tank);
 * }</pre>
 *
 * <p>{@code side} is vanilla's face index (0 down, 1 up, 2..5 horizontal), or -1 for "no particular side".
 */
public final class FluidLookup {

	@FunctionalInterface
	public interface Provider {
		/** The storage exposed on {@code side}, or null if none. */
		FluidStorage find(World world, int x, int y, int z, int side);
	}

	// Keyed by the Block behind the id, so a provider follows its block when a world remaps it.
	private static final ContentKeyedMap<Provider> PROVIDERS = ContentKeyedMap.blocks();

	private FluidLookup() {
	}

	/** Registers the provider for a block id. Throws if that block already has one. */
	public static synchronized void register(int blockId, Provider provider) {
		if (PROVIDERS.putIfAbsent(blockId, provider) != null) {
			throw new IllegalStateException("Block " + blockId + " already has a FluidLookup provider");
		}
	}

	/** The fluid storage at a position on a side, or null. */
	public static FluidStorage find(World world, int x, int y, int z, int side) {
		Provider provider = PROVIDERS.get(world.getBlockId(x, y, z));
		return provider == null ? null : provider.find(world, x, y, z, side);
	}
}
