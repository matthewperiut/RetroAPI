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
import com.periut.retroapi.util.RetroDirection;

/**
 * One energy buffer with per-side insert and extract limits. {@link #getSideStorage} returns the view
 * for one side; {@code null} is the unsided view (full access, as for a GUI or a wrench).
 *
 * <p>Override {@link #onChanged()} to mark your block entity dirty. Save {@link #amount} yourself.
 */
public abstract class SimpleSidedEnergyContainer {
	public long amount = 0;
	private final SideStorage[] sideStorages = new SideStorage[7];

	public SimpleSidedEnergyContainer() {
		for (int i = 0; i < 7; ++i) {
			sideStorages[i] = new SideStorage(i == 6 ? null : RetroDirection.fromFace(i));
		}
	}

	/** The current capacity. */
	public abstract long getCapacity();

	/** The most that can be inserted in one operation from {@code side} (null = unsided). */
	public abstract long getMaxInsert(RetroDirection side);

	/** The most that can be extracted in one operation from {@code side} (null = unsided). */
	public abstract long getMaxExtract(RetroDirection side);

	/** Called after a non-simulated operation changed {@link #amount}. Does nothing by default. */
	protected void onChanged() {
	}

	/** The storage view for {@code side}, or the unsided view for null. */
	public EnergyStorage getSideStorage(RetroDirection side) {
		return sideStorages[side == null ? 6 : side.face()];
	}

	private final class SideStorage implements EnergyStorage {
		private final RetroDirection side;

		private SideStorage(RetroDirection side) {
			this.side = side;
		}

		@Override
		public boolean supportsInsertion() {
			return getMaxInsert(side) > 0;
		}

		@Override
		public long insert(long maxAmount, boolean simulate) {
			EnergyStorage.checkNotNegative(maxAmount);
			long inserted = Math.max(0, Math.min(getMaxInsert(side), Math.min(maxAmount, getCapacity() - amount)));
			if (inserted > 0 && !simulate) {
				amount += inserted;
				onChanged();
			}
			return inserted;
		}

		@Override
		public boolean supportsExtraction() {
			return getMaxExtract(side) > 0;
		}

		@Override
		public long extract(long maxAmount, boolean simulate) {
			EnergyStorage.checkNotNegative(maxAmount);
			long extracted = Math.max(0, Math.min(getMaxExtract(side), Math.min(maxAmount, amount)));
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
			return SimpleSidedEnergyContainer.this.getCapacity();
		}
	}
}
