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

import com.periut.retroapi.component.RetroComponentType;
import com.periut.retroapi.component.RetroComponents;
import net.minecraft.item.ItemStack;
import net.ornithemc.osl.core.api.util.NamespacedIdentifiers;

/**
 * Implement on an {@code Item} that stores energy in each stack (batteries, charged tools).
 * Port of TechReborn's {@code SimpleEnergyItem}, without {@code ContainerItemContext}.
 *
 * <p>Beta stacks have no NBT of their own, so the amount lives in RetroAPI's item components under
 * the key {@value #NBT_KEY} (saved inside the stack's {@code retroapi:components} tag). Stacks of an
 * energy item should not stack (max count 1); the amount is per stack, not per item.
 *
 * <pre>
 * EnergyStorage s = ((EnergyItem) stack.getItem()).getEnergyStorage(stack);
 * long moved = s.insert(32, false);
 * </pre>
 */
public interface EnergyItem {
	/** The component id, and so the NBT key, the stored amount is saved under. */
	String NBT_KEY = "retroapi:energy";

	/** The stored amount, in E. Prefer {@link #getStoredEnergy}/{@link #setStoredEnergy}. */
	RetroComponentType<Long> ENERGY_COMPONENT =
		RetroComponents.register(NamespacedIdentifiers.from("retroapi", "energy"), 0L, RetroComponentType.LONG);

	/** The most energy this stack can hold, in E. */
	long getEnergyCapacity(ItemStack stack);

	/** The most energy that can be inserted into this stack in one operation. */
	long getEnergyMaxInput(ItemStack stack);

	/** The most energy that can be extracted from this stack in one operation. */
	long getEnergyMaxOutput(ItemStack stack);

	/** The stored amount, in E. */
	default long getStoredEnergy(ItemStack stack) {
		return getStoredEnergyUnchecked(stack);
	}

	/** Sets the stored amount, in E. Not clamped to capacity; callers keep it in range. */
	default void setStoredEnergy(ItemStack stack, long newAmount) {
		setStoredEnergyUnchecked(stack, newAmount);
	}

	/**
	 * Uses {@code amount} E if the stack has at least that much. All or nothing.
	 *
	 * @return true if the energy was used
	 */
	default boolean tryUseEnergy(ItemStack stack, long amount) {
		EnergyStorage.checkNotNegative(amount);
		long stored = getStoredEnergy(stack);
		if (stored < amount) {
			return false;
		}
		setStoredEnergy(stack, stored - amount);
		return true;
	}

	/** An {@link EnergyStorage} view of this stack, bounded by its capacity and per-operation limits. */
	default EnergyStorage getEnergyStorage(ItemStack stack) {
		EnergyItem item = this;
		return new EnergyStorage() {
			@Override
			public boolean supportsInsertion() {
				return item.getEnergyMaxInput(stack) > 0;
			}

			@Override
			public long insert(long maxAmount, boolean simulate) {
				EnergyStorage.checkNotNegative(maxAmount);
				long stored = item.getStoredEnergy(stack);
				long inserted = Math.max(0, Math.min(item.getEnergyMaxInput(stack),
					Math.min(maxAmount, item.getEnergyCapacity(stack) - stored)));
				if (inserted > 0 && !simulate) {
					item.setStoredEnergy(stack, stored + inserted);
				}
				return inserted;
			}

			@Override
			public boolean supportsExtraction() {
				return item.getEnergyMaxOutput(stack) > 0;
			}

			@Override
			public long extract(long maxAmount, boolean simulate) {
				EnergyStorage.checkNotNegative(maxAmount);
				long stored = item.getStoredEnergy(stack);
				long extracted = Math.max(0, Math.min(item.getEnergyMaxOutput(stack), Math.min(maxAmount, stored)));
				if (extracted > 0 && !simulate) {
					item.setStoredEnergy(stack, stored - extracted);
				}
				return extracted;
			}

			@Override
			public long getAmount() {
				return item.getStoredEnergy(stack);
			}

			@Override
			public long getCapacity() {
				return item.getEnergyCapacity(stack);
			}
		};
	}

	/** The amount stored on any stack, whatever its item. 0 if unset. */
	static long getStoredEnergyUnchecked(ItemStack stack) {
		return RetroComponents.get(stack, ENERGY_COMPONENT);
	}

	/** Writes the stored amount on any stack, whatever its item. 0 removes the entry. */
	static void setStoredEnergyUnchecked(ItemStack stack, long newAmount) {
		EnergyStorage.checkNotNegative(newAmount);
		if (newAmount == 0) {
			RetroComponents.remove(stack, ENERGY_COMPONENT);
		} else {
			RetroComponents.set(stack, ENERGY_COMPONENT, newAmount);
		}
	}

	/**
	 * Internal: registers {@link #ENERGY_COMPONENT} at startup, so a saved stack's energy is recognised
	 * when it loads even before any energy code has run. Called once by RetroAPI.
	 */
	static void bootstrap() {
	}
}
