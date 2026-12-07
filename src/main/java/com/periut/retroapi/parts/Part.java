package com.periut.retroapi.parts;

import com.periut.retroapi.util.RetroDirection;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.Box;

/**
 * One piece of a multi-part block: a pipe, a wire, a cover, a cable. Lives in one {@link PartSlot} of a
 * {@link PartHost}, which saves it, ticks it and drops it.
 *
 * <p>Shaped after BuildCraft's {@code Pipe}/{@code PipeLogic} (a plain object held by the tile, told about
 * its container) rather than a block entity of its own. Create instances only through {@link PartType#create()}.
 *
 * <p>Rendering is not a method here on purpose: common code may not name client classes. A client-side
 * renderer registry keyed by {@link PartType} is the intended hook.
 */
public abstract class Part {
	PartType<?> type;
	PartHost host;
	PartSlot slot;

	public final PartType<?> getType() {
		return type;
	}

	/** The host this part is in, or null before it is added and after it is removed. */
	public final PartHost getHost() {
		return host;
	}

	public final PartSlot getSlot() {
		return slot;
	}

	/** Called once when the part is put into a host (not when it is loaded from disk). */
	public void onAdded() {
	}

	/** Called once when the part leaves its host, by removal or by the whole block breaking. */
	public void onRemoved() {
	}

	/** Every world tick, on both sides. Guard gameplay with {@code !getHost().getWorld().isRemote}. */
	public void tick() {
	}

	/** A block next to the host changed (BuildCraft's {@code onNeighborBlockChange}). */
	public void onNeighborUpdate() {
	}

	/** This part's shape in block-local coordinates, 0 to 1 on each axis. Used for collision and the outline. */
	public abstract Box getBoundingBox();

	/**
	 * Whether this part will join {@code other}, a part in the host one step towards {@code direction}.
	 * Only half the answer: a connection exists when both sides agree, see {@link PartHost#connects}.
	 * BuildCraft's rule (same transport family, then {@code PipeLogic.isPipeConnected}) goes here, and so
	 * does RedPower's connect-class check.
	 */
	public boolean canConnect(RetroDirection direction, Part other) {
		return false;
	}

	/** What the part drops when removed with drops on, or null for nothing. */
	public ItemStack getDrop() {
		return null;
	}

	public void writeNbt(NbtCompound nbt) {
	}

	public void readNbt(NbtCompound nbt) {
	}
}
