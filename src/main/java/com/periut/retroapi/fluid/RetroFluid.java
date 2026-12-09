package com.periut.retroapi.fluid;

import com.periut.retroapi.registry.ContentKeyedMap;
import net.minecraft.block.Block;
import net.ornithemc.osl.core.api.util.NamespacedIdentifier;
import net.ornithemc.osl.core.api.util.NamespacedIdentifiers;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The fluid registry. Beta has none: water and lava are just block pairs (flowing 8/10, still 9/11). A
 * {@code RetroFluid} names such a pair so storages, items and pipes can talk about "water" rather than a
 * block id. Water and lava are built in and mapped onto the vanilla blocks; registering here changes no
 * block behaviour.
 *
 * <p>Register from {@code initRetro()}:
 * <pre>{@code
 * RetroFluid OIL = RetroFluid.register(id("oil"), oilStill.id, oilFlowing.id);
 * }</pre>
 */
public final class RetroFluid {

	/** One bucket, in millibuckets. */
	public static final long BUCKET = 1000;

	private static final Map<NamespacedIdentifier, RetroFluid> BY_ID = new LinkedHashMap<>();
	// Keyed by the Block behind the id, so a fluid follows its blocks when a world remaps them.
	private static final ContentKeyedMap<RetroFluid> BY_BLOCK = ContentKeyedMap.blocks();

	public static final RetroFluid WATER = register(NamespacedIdentifiers.from("minecraft", "water"),
		Block.WATER.id, Block.FLOWING_WATER.id);
	public static final RetroFluid LAVA = register(NamespacedIdentifiers.from("minecraft", "lava"),
		Block.LAVA.id, Block.FLOWING_LAVA.id);

	private final NamespacedIdentifier id;
	private final int stillBlockId;
	private final int flowingBlockId;
	// The blocks behind the ids at registration; their current id is reported, not the provisional one.
	private final Block stillBlock;
	private final Block flowingBlock;

	private RetroFluid(NamespacedIdentifier id, int stillBlockId, int flowingBlockId) {
		this.id = id;
		this.stillBlockId = stillBlockId;
		this.flowingBlockId = flowingBlockId;
		this.stillBlock = blockAt(stillBlockId);
		this.flowingBlock = blockAt(flowingBlockId);
	}

	private static Block blockAt(int id) {
		return id >= 0 && id < Block.BLOCKS.length ? Block.BLOCKS[id] : null;
	}

	/**
	 * Registers a fluid backed by a still and a flowing block (the same id twice is fine for a fluid that
	 * does not flow). Throws if the id or either block is already taken by another fluid.
	 */
	public static synchronized RetroFluid register(NamespacedIdentifier id, int stillBlockId, int flowingBlockId) {
		if (BY_ID.containsKey(id)) {
			throw new IllegalStateException("Fluid " + id + " is already registered");
		}
		for (int block : new int[] {stillBlockId, flowingBlockId}) {
			if (BY_BLOCK.get(block) != null) {
				throw new IllegalStateException("Block " + block + " already belongs to fluid " + BY_BLOCK.get(block).id);
			}
		}
		RetroFluid fluid = new RetroFluid(id, stillBlockId, flowingBlockId);
		BY_ID.put(id, fluid);
		BY_BLOCK.putIfAbsent(stillBlockId, fluid);
		BY_BLOCK.putIfAbsent(flowingBlockId, fluid);
		return fluid;
	}

	/** The fluid with this id, or null. */
	public static RetroFluid get(NamespacedIdentifier id) {
		return BY_ID.get(id);
	}

	/** The fluid whose still OR flowing block this is, or null. */
	public static RetroFluid byBlockId(int blockId) {
		return BY_BLOCK.get(blockId);
	}

	public static Collection<RetroFluid> all() {
		return Collections.unmodifiableCollection(BY_ID.values());
	}

	public NamespacedIdentifier getId() {
		return id;
	}

	/** The still block's current id (follows a world remap). */
	public int getStillBlockId() {
		return stillBlock != null ? stillBlock.id : stillBlockId;
	}

	/** The flowing block's current id (follows a world remap). */
	public int getFlowingBlockId() {
		return flowingBlock != null ? flowingBlock.id : flowingBlockId;
	}

	public FluidVariant variant() {
		return FluidVariant.of(id);
	}

	@Override
	public String toString() {
		return id.toString();
	}
}
