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
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * Delegates to another storage, with an optional check that the storage is still valid (for example
 * that the block entity has not been removed). While invalid it moves nothing and reports 0.
 */
public class DelegatingEnergyStorage implements EnergyStorage {
	protected final Supplier<EnergyStorage> backingStorage;
	protected final BooleanSupplier validPredicate;

	/** @param validPredicate may be null, meaning always valid */
	public DelegatingEnergyStorage(EnergyStorage backingStorage, BooleanSupplier validPredicate) {
		this(constant(backingStorage), validPredicate);
	}

	/** A backing storage that may change over time. {@code validPredicate} may be null. */
	public DelegatingEnergyStorage(Supplier<EnergyStorage> backingStorage, BooleanSupplier validPredicate) {
		this.backingStorage = Objects.requireNonNull(backingStorage);
		this.validPredicate = validPredicate == null ? () -> true : validPredicate;
	}

	private static Supplier<EnergyStorage> constant(EnergyStorage storage) {
		Objects.requireNonNull(storage);
		return () -> storage;
	}

	@Override
	public boolean supportsInsertion() {
		return validPredicate.getAsBoolean() && backingStorage.get().supportsInsertion();
	}

	@Override
	public long insert(long maxAmount, boolean simulate) {
		EnergyStorage.checkNotNegative(maxAmount);
		return validPredicate.getAsBoolean() ? backingStorage.get().insert(maxAmount, simulate) : 0;
	}

	@Override
	public boolean supportsExtraction() {
		return validPredicate.getAsBoolean() && backingStorage.get().supportsExtraction();
	}

	@Override
	public long extract(long maxAmount, boolean simulate) {
		EnergyStorage.checkNotNegative(maxAmount);
		return validPredicate.getAsBoolean() ? backingStorage.get().extract(maxAmount, simulate) : 0;
	}

	@Override
	public long getAmount() {
		return validPredicate.getAsBoolean() ? backingStorage.get().getAmount() : 0;
	}

	@Override
	public long getCapacity() {
		return validPredicate.getAsBoolean() ? backingStorage.get().getCapacity() : 0;
	}
}
