package net.minecraft.block.entity;

import net.minecraft.nbt.NbtCompound;

public class JukeboxBlockEntity extends BlockEntity {
	public int recordId;

	@Override
	public void readNbt(NbtCompound nbt) {
		super.readNbt(nbt);
		this.recordId = nbt.getInt("Record");
	}

	@Override
	public void writeNbt(NbtCompound nbt) {
		super.writeNbt(nbt);
		if (this.recordId > 0) {
			nbt.putInt("Record", this.recordId);
		}
	}
}
