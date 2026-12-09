package com.periut.retroapi.facepart;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;

/**
 * The face parts of one {@link FacePartHost}: per side 0-5 a type id and that part's NBT. The host saves it
 * inside its own NBT under {@link #NBT_KEY}, written only while a part is present, so a host's saves without
 * parts are unchanged and old saves load with none. A part whose type is not registered (its mod was removed)
 * is kept and written back, but has no shape and blocks nothing.
 */
public final class FaceParts {
	public static final String NBT_KEY = "retroapi:faceparts";

	private final String[] types = new String[6];
	private final NbtCompound[] data = new NbtCompound[6];

	public boolean has(int side) {
		return side >= 0 && side < 6 && this.types[side] != null;
	}

	/** The type id on a side, or null. */
	public String getType(int side) {
		return this.has(side) ? this.types[side] : null;
	}

	/** The registered type on a side, or null (empty, or not registered). */
	public FacePartType getTypeObject(int side) {
		return this.has(side) ? RetroFaceParts.get(this.types[side]) : null;
	}

	/** The part's own NBT, live: change it, then call {@link FacePartHost#onFacePartsChanged}. Null when empty. */
	public NbtCompound getData(int side) {
		return this.has(side) ? this.data[side] : null;
	}

	/** Bit {@code 1 << side} for every occupied side. */
	public int mask() {
		int m = 0;
		for (int i = 0; i < 6; i++) {
			if (this.types[i] != null) {
				m |= 1 << i;
			}
		}
		return m;
	}

	public boolean isEmpty() {
		return this.mask() == 0;
	}

	/** Puts a part on a free side; false when taken. Prefer {@link RetroFaceParts#add}, which asks the host. */
	public boolean put(int side, String type, NbtCompound partData) {
		if (side < 0 || side >= 6 || this.types[side] != null || type == null) {
			return false;
		}
		this.types[side] = type;
		this.data[side] = partData == null ? new NbtCompound() : partData;
		return true;
	}

	/** Empties a side; false when it was empty. */
	public boolean remove(int side) {
		if (!this.has(side)) {
			return false;
		}
		this.types[side] = null;
		this.data[side] = null;
		return true;
	}

	/** True when a registered, non-hollow part closes this face. */
	public boolean blocks(int side) {
		FacePartType t = this.getTypeObject(side);
		return t != null && !t.isHollow(side, this.data[side]);
	}

	/** The part's boxes (block-local), empty for none or an unregistered type. */
	public float[][] boxes(int side) {
		FacePartType t = this.getTypeObject(side);
		return t == null ? new float[0][] : t.getBoxes(side, this.data[side]);
	}

	/** One side's drops (empty for an unregistered type). */
	public List<ItemStack> drops(int side) {
		FacePartType t = this.getTypeObject(side);
		List<ItemStack> out = new ArrayList<>();
		if (t != null) {
			for (ItemStack s : t.getDrops(side, this.data[side])) {
				if (s != null) {
					out.add(s);
				}
			}
		}
		return out;
	}

	public void writeNbt(NbtCompound hostNbt) {
		if (this.isEmpty()) {
			return;
		}
		NbtList list = new NbtList();
		for (int i = 0; i < 6; i++) {
			if (this.types[i] != null) {
				NbtCompound tag = new NbtCompound();
				tag.putByte("side", (byte) i);
				tag.putString("type", this.types[i]);
				tag.put("data", this.data[i]);
				list.add(tag);
			}
		}
		hostNbt.put(NBT_KEY, list);
	}

	/** Replaces the held parts with the saved ones (none when the key is absent). */
	public void readNbt(NbtCompound hostNbt) {
		for (int i = 0; i < 6; i++) {
			this.types[i] = null;
			this.data[i] = null;
		}
		if (!hostNbt.contains(NBT_KEY)) {
			return;
		}
		NbtList list = hostNbt.getList(NBT_KEY);
		for (int i = 0; i < list.size(); i++) {
			if (list.get(i) instanceof NbtCompound tag) {
				int side = tag.getByte("side");
				String type = tag.getString("type");
				if (side >= 0 && side < 6 && !type.isEmpty()) {
					this.types[side] = type;
					this.data[side] = tag.getCompound("data");
				}
			}
		}
	}
}
