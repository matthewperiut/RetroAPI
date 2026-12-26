package com.periut.retroapi.energy.bridge;

import com.periut.retroapi.energy.EnergyItem;
import com.periut.retroapi.energy.EnergyUnits;
import net.minecraft.item.ItemStack;

/**
 * Shape of IC2 1.103 {@code ic2.api.IElectricItem} on top of {@link EnergyItem}: the charge lives in the
 * stack's {@code "retroapi:energy"} component, in E, so any energy mod can charge or drain it.
 *
 * <p>Skipped from IC2: {@code getChargedItemId}/{@code getEmptyItemId} (item swapping on charge). The
 * {@code ElectricItem.charge/discharge} statics are {@link #charge}/{@link #discharge} here.
 *
 * <p>Conversion: limits and capacity are native and become E with {@link EnergyUnits#toE} (rounded down).
 */
public interface IElectricItemBridge extends EnergyItem, BridgedEnergy {
	/** Whether the item can power other things (batteries: true; tools: false). */
	boolean canProvideEnergy();

	/** Capacity, native units. */
	int getMaxCharge();

	/** IC2 tier: 1 (32 EU/t), 2 (128), 3 (512). A charger of a lower tier cannot charge it. */
	int getTier();

	/** Most native units moved per operation. */
	int getTransferLimit();

	@Override
	default long getEnergyCapacity(ItemStack stack) {
		return EnergyUnits.toE(modId(), getMaxCharge());
	}

	@Override
	default long getEnergyMaxInput(ItemStack stack) {
		return EnergyUnits.toE(modId(), getTransferLimit());
	}

	@Override
	default long getEnergyMaxOutput(ItemStack stack) {
		return canProvideEnergy() ? EnergyUnits.toE(modId(), getTransferLimit()) : 0;
	}

	/**
	 * IC2 {@code ElectricItem.charge}: puts up to {@code amount} E into the stack.
	 *
	 * <p>As in IC2 a stack of several takes and gives nothing: they share one charge, so it would count once per item.
	 *
	 * @param tier                the charger's tier; items of a higher tier take nothing
	 * @param ignoreTransferLimit skip {@link #getTransferLimit}
	 * @return E accepted (or that would be, when simulating)
	 */
	static long charge(ItemStack stack, long amount, int tier, boolean ignoreTransferLimit, boolean simulate) {
		if (stack == null || stack.count > 1 || !(stack.getItem() instanceof IElectricItemBridge item) || item.getTier() > tier) {
			return 0;
		}
		long stored = item.getStoredEnergy(stack);
		long limit = ignoreTransferLimit ? Long.MAX_VALUE : item.getEnergyMaxInput(stack);
		long moved = Math.max(0, Math.min(Math.min(amount, limit), item.getEnergyCapacity(stack) - stored));
		if (moved > 0 && !simulate) {
			item.setStoredEnergy(stack, stored + moved);
		}
		return moved;
	}

	/**
	 * IC2 {@code ElectricItem.discharge}: takes up to {@code amount} E out of the stack. Unlike
	 * {@link EnergyItem#getEnergyStorage}, this ignores {@link #canProvideEnergy}, as IC2 does (a tool
	 * using its own charge discharges itself).
	 *
	 * @return E removed (or that would be, when simulating)
	 */
	static long discharge(ItemStack stack, long amount, int tier, boolean ignoreTransferLimit, boolean simulate) {
		if (stack == null || stack.count > 1 || !(stack.getItem() instanceof IElectricItemBridge item) || item.getTier() > tier) {
			return 0;
		}
		long stored = item.getStoredEnergy(stack);
		long limit = ignoreTransferLimit ? Long.MAX_VALUE : EnergyUnits.toE(item.modId(), item.getTransferLimit());
		long moved = Math.max(0, Math.min(Math.min(amount, limit), stored));
		if (moved > 0 && !simulate) {
			item.setStoredEnergy(stack, stored - moved);
		}
		return moved;
	}
}
