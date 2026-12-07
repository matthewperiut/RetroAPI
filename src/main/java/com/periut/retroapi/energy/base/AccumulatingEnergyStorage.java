package com.periut.retroapi.energy.base;

import com.periut.retroapi.energy.EnergyStorage;

import java.util.function.Supplier;

/**
 * An insert-only E buffer in front of another {@link EnergyStorage}, for a sender whose packets are smaller
 * than what the target takes at once. A BuildCraft quarry, for example, refuses anything under 25 MJ
 * (62.5 E), so an IC2 cable carrying 10 EU packets could never feed it directly. This buffer takes the small
 * packets and passes them on as soon as the target accepts the total (the same job PowerConverters' Energy
 * Link did with its own buffer).
 *
 * <p>It only buffers while the target wants energy: {@link #insert} returns 0 when the target is missing or
 * would take nothing even from a full buffer. Every call first tries to pass the buffer on. The buffer is not
 * saved; whoever owns this object loses at most {@link #getCapacity()} E when it is dropped.
 *
 * <p>Insert-only: nothing can be extracted (push-based contract).
 */
public class AccumulatingEnergyStorage implements EnergyStorage {
	private final Supplier<EnergyStorage> target;
	private final long capacity;
	private long buffered;

	/**
	 * @param target   the storage to pass energy on to, looked up on every call (may return null)
	 * @param capacity the most E held back; at least the target's minimum packet, ideally the sender's largest packet
	 */
	public AccumulatingEnergyStorage(Supplier<EnergyStorage> target, long capacity) {
		EnergyStorage.checkNotNegative(capacity);
		this.target = target;
		this.capacity = capacity;
	}

	/** Passes the buffer on to the target as far as it takes it. Returns E passed on. */
	public long flush() {
		EnergyStorage t = this.target.get();
		long moved = 0;
		for (int i = 0; t != null && this.buffered > 0 && i < 64; i++) {
			long accepted = t.insert(this.buffered, false);
			if (accepted <= 0) {
				break;
			}
			accepted = Math.min(accepted, this.buffered);
			this.buffered -= accepted;
			moved += accepted;
		}
		return moved;
	}

	/** Whether the target wants energy now (it would take some of a full buffer). */
	public boolean wantsEnergy() {
		EnergyStorage t = this.target.get();
		return t != null && t.supportsInsertion() && t.insert(Math.max(1, this.capacity), true) > 0;
	}

	@Override
	public long insert(long maxAmount, boolean simulate) {
		EnergyStorage.checkNotNegative(maxAmount);
		this.flush();
		long room = this.capacity - this.buffered;
		if (maxAmount == 0 || room <= 0 || !this.wantsEnergy()) {
			return 0;
		}
		long taken = Math.min(maxAmount, room);
		if (!simulate) {
			this.buffered += taken;
			this.flush();
		}
		return taken;
	}

	@Override
	public boolean supportsExtraction() {
		return false;
	}

	@Override
	public long extract(long maxAmount, boolean simulate) {
		EnergyStorage.checkNotNegative(maxAmount);
		return 0;
	}

	@Override
	public long getAmount() {
		return this.buffered;
	}

	@Override
	public long getCapacity() {
		return this.capacity;
	}
}
