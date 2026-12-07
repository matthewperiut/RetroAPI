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

import java.util.Objects;

/** Applies extra per-insert and per-extract limits to another storage. */
public class LimitingEnergyStorage implements EnergyStorage {
	protected final EnergyStorage backingStorage;
	protected final long maxInsert, maxExtract;

	public LimitingEnergyStorage(EnergyStorage backingStorage, long maxInsert, long maxExtract) {
		EnergyStorage.checkNotNegative(maxInsert);
		EnergyStorage.checkNotNegative(maxExtract);
		this.backingStorage = Objects.requireNonNull(backingStorage);
		this.maxInsert = maxInsert;
		this.maxExtract = maxExtract;
	}

	@Override
	public boolean supportsInsertion() {
		return maxInsert > 0 && backingStorage.supportsInsertion();
	}

	@Override
	public long insert(long maxAmount, boolean simulate) {
		EnergyStorage.checkNotNegative(maxAmount);
		return backingStorage.insert(Math.min(maxAmount, maxInsert), simulate);
	}

	@Override
	public boolean supportsExtraction() {
		return maxExtract > 0 && backingStorage.supportsExtraction();
	}

	@Override
	public long extract(long maxAmount, boolean simulate) {
		EnergyStorage.checkNotNegative(maxAmount);
		return backingStorage.extract(Math.min(maxAmount, maxExtract), simulate);
	}

	@Override
	public long getAmount() {
		return backingStorage.getAmount();
	}

	@Override
	public long getCapacity() {
		return backingStorage.getCapacity();
	}
}
