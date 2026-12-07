package com.periut.retroapi.parts;

import com.periut.retroapi.util.RetroDirection;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.minecraft.world.World;

/**
 * A block position carrying {@link Part}s, at most one per {@link PartSlot}. {@link PartHostBlockEntity} is
 * the implementation; parts talk to it through this interface.
 */
public interface PartHost {
	/** Null for a host not yet in a world. */
	World getWorld();

	int getX();

	int getY();

	int getZ();

	/** The part in a slot, or null. */
	Part getPart(PartSlot slot);

	/** Every part, in slot order. A snapshot: changing the host does not change it. */
	Collection<Part> getParts();

	/** Puts a part from {@link PartType#create()} into an empty slot. False if the slot is taken. */
	boolean addPart(PartSlot slot, Part part);

	/**
	 * Takes a part out, dropping its {@link Part#getDrop()} when {@code drop} is set (server side only).
	 * Removing the last part removes the host block. Returns the removed part, or null if the slot was empty.
	 */
	Part removePart(PartSlot slot, boolean drop);

	/** The host one step towards {@code direction}, or null if that block carries no parts. */
	PartHost getNeighbourHost(RetroDirection direction);

	/** Saves the change and sends it to clients. Call after changing a part's own saved state. */
	void markChanged();

	/** Every part in the host one step towards {@code direction}; empty if there is none. */
	default List<Part> getNeighbourParts(RetroDirection direction) {
		PartHost neighbour = getNeighbourHost(direction);
		return neighbour == null ? List.of() : new ArrayList<>(neighbour.getParts());
	}

	/** Whether the part in {@code slot} connects to any part of the neighbour towards {@code direction}. */
	default boolean canConnect(PartSlot slot, RetroDirection direction) {
		Part part = getPart(slot);
		if (part == null) {
			return false;
		}
		for (Part other : getNeighbourParts(direction)) {
			if (connects(part, direction, other)) {
				return true;
			}
		}
		return false;
	}

	/**
	 * The connection rule: {@code a} and {@code b}, with {@code b} one step from {@code a} towards
	 * {@code direction}, connect only if both agree. Symmetric by construction, which BuildCraft's
	 * {@code isPipeConnected} gets by checking the transport classes both ways.
	 */
	static boolean connects(Part a, RetroDirection direction, Part b) {
		return a.canConnect(direction, b) && b.canConnect(direction.opposite(), a);
	}
}
