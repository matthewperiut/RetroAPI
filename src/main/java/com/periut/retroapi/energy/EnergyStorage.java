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
package com.periut.retroapi.energy;

/**
 * A container of energy, measured in E (1 E = 1 IC2 EU; see {@link EnergyUnits}).
 *
 * <p>Port of TechReborn's {@code EnergyStorage}. The one deliberate difference: there is no
 * {@code TransactionContext}. Beta has no transaction system and each world ticks on one thread, so
 * every operation takes {@code simulate} instead. With {@code simulate == true} nothing changes and the
 * return value is the amount that <em>would</em> have moved.
 *
 * <p>Convention: <b>push-based</b>. Sources {@link #insert} into their neighbours; machines and cables
 * never pull. Two energy mods meet only through this interface, never through each other's fields.
 *
 * <p>All amounts are non-negative; a negative {@code maxAmount} throws {@link IllegalArgumentException}.
 */
public interface EnergyStorage {
	/** A storage that holds nothing and accepts nothing. */
	EnergyStorage EMPTY = new EnergyStorage() {
		@Override
		public boolean supportsInsertion() {
			return false;
		}

		@Override
		public long insert(long maxAmount, boolean simulate) {
			EnergyStorage.checkNotNegative(maxAmount);
			return 0;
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
			return 0;
		}

		@Override
		public long getCapacity() {
			return 0;
		}
	};

	/**
	 * Whether {@link #insert} can ever return more than 0. A hint for cables and UIs; {@code insert} must
	 * still be called to know how much is accepted right now.
	 */
	default boolean supportsInsertion() {
		return true;
	}

	/**
	 * Inserts up to {@code maxAmount} E.
	 *
	 * @param maxAmount the most to insert, not negative
	 * @param simulate  if true, change nothing and report what would have been inserted
	 * @return the amount inserted (or that would be), between 0 and {@code maxAmount}
	 */
	long insert(long maxAmount, boolean simulate);

	/** Whether {@link #extract} can ever return more than 0. */
	default boolean supportsExtraction() {
		return true;
	}

	/**
	 * Extracts up to {@code maxAmount} E.
	 *
	 * @param maxAmount the most to extract, not negative
	 * @param simulate  if true, change nothing and report what would have been extracted
	 * @return the amount extracted (or that would be), between 0 and {@code maxAmount}
	 */
	long extract(long maxAmount, boolean simulate);

	/** The energy currently stored, in E. */
	long getAmount();

	/** The most energy this storage can hold, in E. */
	long getCapacity();

	/** Throws {@link IllegalArgumentException} if {@code amount} is negative. */
	static void checkNotNegative(long amount) {
		if (amount < 0) {
			throw new IllegalArgumentException("Energy amount may not be negative: " + amount);
		}
	}
}
