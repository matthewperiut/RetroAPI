package com.periut.retroapi.parts;

import com.periut.retroapi.register.block.RetroBlockAccess;
import com.periut.retroapi.register.blockentity.RetroBlockEntities;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.block.Block;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.ornithemc.osl.core.api.util.NamespacedIdentifier;
import net.ornithemc.osl.core.api.util.NamespacedIdentifiers;

/**
 * Multi-part blocks: several {@link Part}s, one per face or centre, sharing one block position.
 *
 * <pre>{@code
 * // initRetro():
 * PartType<StonePipe> STONE_PIPE = RetroParts.register(id("stone_pipe"), StonePipe::new);
 *
 * // the pipe item's use, server side:
 * RetroParts.place(world, x, y, z, PartSlot.CENTER, STONE_PIPE.create());
 *
 * // inside a part, BuildCraft-style connection check:
 * boolean joined = getHost().canConnect(getSlot(), RetroDirection.NORTH);
 * }</pre>
 *
 * <p>The shared host block ({@code retroapi:part_host}) is registered by RetroAPI only when at least one part
 * type was registered, so packs without multi-part mods get no extra block.
 */
public final class RetroParts {
	public static final NamespacedIdentifier HOST_ID = NamespacedIdentifiers.from("retroapi", "part_host");

	private static final Map<String, PartType<?>> TYPES = new LinkedHashMap<>();
	private static Block hostBlock;

	private RetroParts() {
	}

	/** Registers a part kind. Call from {@code initRetro()}. The id is what is saved. */
	public static <T extends Part> PartType<T> register(NamespacedIdentifier id, Supplier<T> factory) {
		String key = id.toString();
		if (TYPES.containsKey(key)) {
			throw new IllegalArgumentException("Duplicate part type: " + key);
		}
		PartType<T> type = new PartType<>(id, factory);
		TYPES.put(key, type);
		return type;
	}

	/** The registered type for a saved id, or null. */
	public static PartType<?> getType(String id) {
		return TYPES.get(id);
	}

	/** The host block, or null if no part type was registered. */
	public static Block hostBlock() {
		return hostBlock;
	}

	/** The parts at a position, or null if it is not a part host. */
	public static PartHost getHost(BlockView view, int x, int y, int z) {
		return view.getBlockEntity(x, y, z) instanceof PartHost host ? host : null;
	}

	/**
	 * Adds a part at a position, creating the host block in an air block first. False, with the world
	 * unchanged, if the position holds something else or the slot is taken. Call where {@code !world.isRemote}.
	 */
	public static boolean place(World world, int x, int y, int z, PartSlot slot, Part part) {
		if (hostBlock == null) {
			throw new IllegalStateException("No part type registered, so there is no host block");
		}
		int id = world.getBlockId(x, y, z);
		boolean created = false;
		if (id == 0) {
			world.setBlock(x, y, z, hostBlock.id);
			created = true;
		} else if (id != hostBlock.id) {
			return false;
		}
		PartHost host = getHost(world, x, y, z);
		if (host != null && host.addPart(slot, part)) {
			return true;
		}
		if (created) {
			world.setBlock(x, y, z, 0);
		}
		return false;
	}

	/** Called from RetroAPI's init after every mod's {@code initRetro()}. */
	public static void registerHostBlock() {
		if (hostBlock != null || TYPES.isEmpty()) {
			return;
		}
		// Allocated up front: BlockWithEntity indexes BLOCKS_WITH_ENTITY with the raw id (see CommandBlocks).
		hostBlock = RetroBlockAccess.of(new PartHostBlock(RetroBlockAccess.allocateId()))
			.sounds(Block.GLASS_SOUND_GROUP)
			.strength(0.25F)
			.register(HOST_ID);
		RetroBlockEntities.register(HOST_ID, PartHostBlockEntity.class);
	}
}
