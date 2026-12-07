package com.periut.retroapi.fluid;

import net.minecraft.nbt.NbtCompound;

/**
 * A tank holding one variant at a time, up to a fixed capacity. The beta stand-in for Fabric Transfer's
 * {@code SingleVariantStorage}. While it holds fluid it refuses any other variant; once emptied it takes
 * any.
 *
 * <p>Override {@link #canInsert}/{@link #canExtract} to filter, and {@link #onChanged} to mark the owning
 * block entity dirty. Persist with {@link #writeNbt}/{@link #readNbt} from the block entity's own nbt.
 */
public class SingleFluidStorage implements FluidStorage {

	private final long capacity;
	protected FluidVariant variant = FluidVariant.BLANK;
	protected long amount;

	public SingleFluidStorage(long capacity) {
		this.capacity = capacity;
	}

	protected boolean canInsert(FluidVariant variant) {
		return true;
	}

	protected boolean canExtract(FluidVariant variant) {
		return true;
	}

	/** Called after a non-simulated insert or extract moved fluid. */
	protected void onChanged() {
	}

	@Override
	public long insert(FluidVariant variant, long maxAmount, boolean simulate) {
		if (variant.isBlank() || maxAmount <= 0 || !canInsert(variant)
				|| !(this.variant.isBlank() || this.variant.equals(variant))) {
			return 0;
		}
		long moved = Math.min(maxAmount, capacity - amount);
		if (moved > 0 && !simulate) {
			this.variant = variant;
			amount += moved;
			onChanged();
		}
		return Math.max(moved, 0);
	}

	@Override
	public long extract(FluidVariant variant, long maxAmount, boolean simulate) {
		if (variant.isBlank() || maxAmount <= 0 || !variant.equals(this.variant) || !canExtract(variant)) {
			return 0;
		}
		long moved = Math.min(maxAmount, amount);
		if (moved > 0 && !simulate) {
			amount -= moved;
			if (amount == 0) {
				this.variant = FluidVariant.BLANK;
			}
			onChanged();
		}
		return moved;
	}

	@Override
	public long getAmount() {
		return amount;
	}

	@Override
	public long getCapacity() {
		return capacity;
	}

	@Override
	public FluidVariant getVariant() {
		return variant;
	}

	/** Writes {@code fluid}/{@code meta}/{@code amount} into nbt (nothing when empty). */
	public void writeNbt(NbtCompound nbt) {
		if (amount > 0) {
			variant.writeNbt(nbt);
			nbt.putLong("amount", amount);
		}
	}

	public void readNbt(NbtCompound nbt) {
		variant = FluidVariant.fromNbt(nbt);
		amount = variant.isBlank() ? 0 : Math.min(nbt.getLong("amount"), capacity);
		if (amount <= 0) {
			variant = FluidVariant.BLANK;
			amount = 0;
		}
	}
}
