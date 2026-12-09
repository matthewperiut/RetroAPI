package com.periut.retroapi.peripheral;

import com.periut.retroapi.util.RetroDirection;
import net.minecraft.block.Block;
import net.minecraft.world.World;

import com.periut.retroapi.registry.ContentKeyedMap;

/**
 * Finds the {@link Peripheral} of a block in the world, keyed by block id and side. Same shape as
 * {@link com.periut.retroapi.energy.EnergyLookup}.
 *
 * <p>Register from {@code initRetro()} only. Each block id takes one provider; a second registration throws.
 * A computer looks at its neighbour at {@code x + dir.offsetX, ...} with side {@code dir.opposite()}.
 * Returning null for a side replaces CC's {@code canAttachToSide}.
 */
public final class PeripheralLookup {
	// Keyed by the Block behind the id, so a provider follows its block when a world remaps it.
	private static final ContentKeyedMap<PeripheralProvider> PROVIDERS = ContentKeyedMap.blocks();

	private PeripheralLookup() {
	}

	/** Registers the provider for a block id. Throws if the id already has one. */
	public static void register(int blockId, PeripheralProvider provider) {
		if (provider == null) {
			throw new IllegalArgumentException("Peripheral provider for block id " + blockId + " is null");
		}
		PeripheralProvider old = PROVIDERS.putIfAbsent(blockId, provider);
		if (old != null) {
			throw new IllegalStateException("Block id " + blockId + " already has a peripheral provider: " + old);
		}
	}

	/** Registers the provider for a block. Throws if the block already has one. */
	public static void register(Block block, PeripheralProvider provider) {
		register(block.id, provider);
	}

	/** The peripheral of the block at x, y, z seen from {@code side}, or null. */
	public static Peripheral find(World world, int x, int y, int z, RetroDirection side) {
		PeripheralProvider provider = PROVIDERS.get(world.getBlockId(x, y, z));
		return provider == null ? null : provider.find(world, x, y, z, side);
	}
}
