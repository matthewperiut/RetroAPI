package net.minecraft.world;

import net.minecraft.nbt.NbtCompound;

public abstract class PersistentState {
	public final String id;
	private boolean dirty;

	public PersistentState(String id) {
		this.id = id;
	}

	public abstract void readNbt(NbtCompound nbt);

	public abstract void writeNbt(NbtCompound nbt);

	public void markDirty() {
		this.setDirty(true);
	}

	public void setDirty(boolean dirty) {
		this.dirty = (boolean)dirty;
	}

	public boolean isDirty() {
		return this.dirty;
	}
}
