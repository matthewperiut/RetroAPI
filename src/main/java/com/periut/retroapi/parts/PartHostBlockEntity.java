package com.periut.retroapi.parts;

import com.periut.retroapi.RetroAPI;
import com.periut.retroapi.register.blockentity.RetroBlockEntities;
import com.periut.retroapi.register.blockentity.RetroSyncedBlockEntity;
import com.periut.retroapi.util.RetroDirection;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.world.World;

/**
 * The block entity of {@link RetroParts#hostBlock()}: holds the parts, saves them by type id, ticks them and
 * syncs them to clients.
 *
 * <p>Saved form: a {@code "parts"} list of {@code {slot: byte, type: "mod:id", data: {...}}}. An entry whose
 * type is no longer registered (its mod was removed) is kept as-is and written back, so the data survives.
 */
public class PartHostBlockEntity extends BlockEntity implements PartHost, RetroSyncedBlockEntity {
	private final EnumMap<PartSlot, Part> parts = new EnumMap<>(PartSlot.class);
	private final List<NbtCompound> unknown = new ArrayList<>();

	@Override
	public World getWorld() {
		return world;
	}

	@Override
	public int getX() {
		return x;
	}

	@Override
	public int getY() {
		return y;
	}

	@Override
	public int getZ() {
		return z;
	}

	@Override
	public Part getPart(PartSlot slot) {
		return parts.get(slot);
	}

	@Override
	public Collection<Part> getParts() {
		return List.copyOf(parts.values());
	}

	/** True when no part, known or unknown, is left. */
	public boolean isEmpty() {
		return parts.isEmpty() && unknown.isEmpty();
	}

	@Override
	public boolean addPart(PartSlot slot, Part part) {
		if (part.type == null) {
			throw new IllegalArgumentException("Create parts with PartType.create(), not new: " + part.getClass());
		}
		if (part.host != null || parts.containsKey(slot)) {
			return false;
		}
		bind(slot, part);
		part.onAdded();
		markChanged();
		return true;
	}

	@Override
	public Part removePart(PartSlot slot, boolean drop) {
		Part part = parts.remove(slot);
		if (part == null) {
			return null;
		}
		part.onRemoved();
		part.host = null;
		if (drop) {
			drop(part);
		}
		if (world != null && isEmpty()) {
			// The block's onBreak finds this entity empty, so nothing drops twice.
			world.setBlock(x, y, z, 0);
		} else {
			markChanged();
		}
		return part;
	}

	/** Removes every part without dropping them; for the block breaking. */
	List<Part> takeAll() {
		List<Part> taken = new ArrayList<>(parts.values());
		parts.clear();
		for (Part part : taken) {
			part.onRemoved();
			part.host = null;
		}
		return taken;
	}

	void drop(Part part) {
		ItemStack stack = part.getDrop();
		if (stack != null && world != null && !world.isRemote) {
			PartHostBlock.dropAt(world, x, y, z, stack);
		}
	}

	@Override
	public PartHost getNeighbourHost(RetroDirection direction) {
		if (world == null) {
			return null;
		}
		BlockEntity neighbour = world.getBlockEntity(x + direction.offsetX, y + direction.offsetY, z + direction.offsetZ);
		return neighbour instanceof PartHost host ? host : null;
	}

	@Override
	public void markChanged() {
		if (world != null) {
			markDirty();
			RetroBlockEntities.sync(this);
		}
	}

	@Override
	public void tick() {
		for (Part part : new ArrayList<>(parts.values())) {
			if (part.host == this) {
				part.tick();
			}
		}
	}

	void neighborUpdate() {
		for (Part part : new ArrayList<>(parts.values())) {
			if (part.host == this) {
				part.onNeighborUpdate();
			}
		}
	}

	@Override
	public void writeNbt(NbtCompound nbt) {
		super.writeNbt(nbt);
		writeParts(nbt);
	}

	@Override
	public void readNbt(NbtCompound nbt) {
		super.readNbt(nbt);
		readParts(nbt);
	}

	/** The parts half of {@link #writeNbt}, without vanilla's id/x/y/z. */
	public void writeParts(NbtCompound nbt) {
		NbtList list = new NbtList();
		for (Map.Entry<PartSlot, Part> entry : parts.entrySet()) {
			NbtCompound data = new NbtCompound();
			entry.getValue().writeNbt(data);
			NbtCompound tag = new NbtCompound();
			tag.putByte("slot", (byte) entry.getKey().ordinal());
			tag.putString("type", entry.getValue().type.getId().toString());
			tag.put("data", data);
			list.add(tag);
		}
		for (NbtCompound tag : unknown) {
			list.add(tag);
		}
		nbt.put("parts", list);
	}

	/** The parts half of {@link #readNbt}. Replaces whatever parts were held (a client resync does this). */
	public void readParts(NbtCompound nbt) {
		for (Part part : parts.values()) {
			part.host = null;
		}
		parts.clear();
		unknown.clear();
		NbtList list = nbt.getList("parts");
		for (int i = 0; i < list.size(); i++) {
			if (!(list.get(i) instanceof NbtCompound tag)) {
				continue;
			}
			PartSlot slot = PartSlot.byIndex(tag.getByte("slot"));
			PartType<?> type = RetroParts.getType(tag.getString("type"));
			if (slot == null || type == null || parts.containsKey(slot)) {
				RetroAPI.LOGGER.warn("Keeping unloadable part {} in slot {} at {},{},{}",
					tag.getString("type"), tag.getByte("slot"), x, y, z);
				unknown.add(tag);
				continue;
			}
			Part part = type.create();
			bind(slot, part);
			part.readNbt(tag.getCompound("data"));
		}
	}

	private void bind(PartSlot slot, Part part) {
		part.host = this;
		part.slot = slot;
		parts.put(slot, part);
	}
}
