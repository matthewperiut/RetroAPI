/*
 * Ported from TechReborn/energy (https://github.com/TechReborn/energy), team.reborn.energy.api.
 * Adapted for Minecraft Beta 1.7.3 / RetroAPI: TransactionContext replaced by a `simulate` flag.
 *
 * MIT License
 *
 * Copyright (c) 2022 TechReborn
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package com.periut.retroapi.energy.base;

import com.periut.retroapi.energy.EnergyStorage;

/**
 * A storage with a fixed capacity and per-operation insert and extract limits.
 *
 * <p>Override {@link #onChanged()} to mark your block entity dirty (upstream's {@code onFinalCommit}).
 * It runs after every real (non-simulated) operation that moved energy. Save {@link #amount} yourself in
 * the block entity's NBT.
 */
public class SimpleEnergyStorage implements EnergyStorage {
	public long amount = 0;
	public final long capacity;
	public final long maxInsert, maxExtract;

	public SimpleEnergyStorage(long capacity, long maxInsert, long maxExtract) {
		EnergyStorage.checkNotNegative(capacity);
		EnergyStorage.checkNotNegative(maxInsert);
		EnergyStorage.checkNotNegative(maxExtract);
		this.capacity = capacity;
		this.maxInsert = maxInsert;
		this.maxExtract = maxExtract;
	}

	/** Called after a non-simulated operation changed {@link #amount}. Does nothing by default. */
	protected void onChanged() {
	}

	@Override
	public boolean supportsInsertion() {
		return maxInsert > 0;
	}

	@Override
	public long insert(long maxAmount, boolean simulate) {
		EnergyStorage.checkNotNegative(maxAmount);
		long inserted = Math.max(0, Math.min(maxInsert, Math.min(maxAmount, capacity - amount)));
		if (inserted > 0 && !simulate) {
			amount += inserted;
			onChanged();
		}
		return inserted;
	}

	@Override
	public boolean supportsExtraction() {
		return maxExtract > 0;
	}

	@Override
	public long extract(long maxAmount, boolean simulate) {
		EnergyStorage.checkNotNegative(maxAmount);
		long extracted = Math.max(0, Math.min(maxExtract, Math.min(maxAmount, amount)));
		if (extracted > 0 && !simulate) {
			amount -= extracted;
			onChanged();
		}
		return extracted;
	}

	@Override
	public long getAmount() {
		return amount;
	}

	@Override
	public long getCapacity() {
		return capacity;
	}
}
