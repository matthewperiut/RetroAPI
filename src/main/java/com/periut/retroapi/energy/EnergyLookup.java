package com.periut.retroapi.energy;

import com.periut.retroapi.util.RetroDirection;
import net.minecraft.block.Block;
import net.minecraft.world.World;

import com.periut.retroapi.registry.ContentKeyedMap;

/**
 * Finds the {@link EnergyStorage} of a block in the world. RetroAPI's stand-in for Fabric's
 * {@code BlockApiLookup}: providers are keyed by block id and asked for one side.
 *
 * <p>Register from {@code initRetro()} only (before any world loads). Each block id takes one provider;
 * a second registration throws. Typical provider for a block entity:
 * <pre>
 * EnergyLookup.register(MY_BLOCK, (world, x, y, z, side) -&gt;
 *     world.getBlockEntity(x, y, z) instanceof MyMachine m ? m.energy.getSideStorage(side) : null);
 * </pre>
 *
 * <p>Push-based: a source pushes into the neighbour at {@code x + dir.offsetX, ...} by asking for that
 * block's storage on side {@code dir.opposite()}, the face that touches the source.
 */
public final class EnergyLookup {
	/** Returns the storage for one side of the block at x, y, z, or null if it has none there. */
	@FunctionalInterface
	public interface Provider {
		/** @param side the face being accessed, or null for the whole storage (GUI, wrench, debug) */
		EnergyStorage find(World world, int x, int y, int z, RetroDirection side);
	}

	/**
	 * Whether the block at x, y, z sends energy out through {@code side} (its own face). For blocks that are
	 * sources only (a BuildCraft engine's output face, an IC2 generator), so cables and pipes of another mod
	 * can connect to them visually and logically. Sinks need no emitter: their {@link Provider} already says so.
	 */
	@FunctionalInterface
	public interface Emitter {
		boolean emitsTo(World world, int x, int y, int z, RetroDirection side);
	}

	// Keyed by the Block behind the id, so entries follow their block when a world remaps it.
	private static final ContentKeyedMap<Provider> PROVIDERS = ContentKeyedMap.blocks();
	private static final ContentKeyedMap<Emitter> EMITTERS = ContentKeyedMap.blocks();

	private EnergyLookup() {
	}

	/** Registers the provider for a block id. Throws if the id already has one. */
	public static void register(int blockId, Provider provider) {
		if (provider == null) {
			throw new IllegalArgumentException("Energy provider for block id " + blockId + " is null");
		}
		Provider old = PROVIDERS.putIfAbsent(blockId, provider);
		if (old != null) {
			throw new IllegalStateException("Block id " + blockId + " already has an energy provider: " + old);
		}
	}

	/** Registers the provider for a block. Throws if the block already has one. */
	public static void register(Block block, Provider provider) {
		register(block.id, provider);
	}

	/**
	 * The energy storage of the block at x, y, z seen from {@code side}, or null if that block has no
	 * provider or the provider returns none for that side.
	 *
	 * @param side the face being accessed, or null for the whole storage
	 */
	public static EnergyStorage find(World world, int x, int y, int z, RetroDirection side) {
		Provider provider = PROVIDERS.get(world.getBlockId(x, y, z));
		return provider == null ? null : provider.find(world, x, y, z, side);
	}

	/** Whether a storage {@link Provider} is registered for this block id. */
	public static boolean hasProvider(int blockId) {
		return PROVIDERS.containsKey(blockId);
	}

	/**
	 * Registers the {@link Emitter} of a block id (the faces it sends energy out of). Independent of
	 * {@link #register}: a block may have both. Throws if the id already has an emitter.
	 */
	public static void registerEmitter(int blockId, Emitter emitter) {
		if (emitter == null) {
			throw new IllegalArgumentException("Energy emitter for block id " + blockId + " is null");
		}
		Emitter old = EMITTERS.putIfAbsent(blockId, emitter);
		if (old != null) {
			throw new IllegalStateException("Block id " + blockId + " already has an energy emitter: " + old);
		}
	}

	/** Registers the {@link Emitter} of a block. Throws if the block already has one. */
	public static void registerEmitter(Block block, Emitter emitter) {
		registerEmitter(block.id, emitter);
	}

	/** Whether an {@link Emitter} is registered for this block id. */
	public static boolean hasEmitter(int blockId) {
		return EMITTERS.containsKey(blockId);
	}

	/** Whether the block at x, y, z sends energy out through its face {@code side}. */
	public static boolean emitsTo(World world, int x, int y, int z, RetroDirection side) {
		Emitter emitter = EMITTERS.get(world.getBlockId(x, y, z));
		return emitter != null && emitter.emitsTo(world, x, y, z, side);
	}

	/**
	 * Whether a cable or pipe should connect to the block at x, y, z through that block's face {@code side}:
	 * it takes energy there ({@link #find} is not null) or sends energy out there ({@link #emitsTo}).
	 * Safe on the client (rendering) as long as the block entity exists there.
	 */
	public static boolean connects(World world, int x, int y, int z, RetroDirection side) {
		return find(world, x, y, z, side) != null || emitsTo(world, x, y, z, side);
	}
}
