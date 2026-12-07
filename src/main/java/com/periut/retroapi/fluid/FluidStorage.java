package com.periut.retroapi.fluid;

/**
 * Something that holds fluid: a tank, a pipe segment, a cell. Shaped after Fabric Transfer's
 * {@code Storage<FluidVariant>} + {@code StorageView}, without transactions: {@code simulate = true}
 * answers "how much would move" and changes nothing.
 *
 * <p>Amounts are in millibuckets ({@link RetroFluid#BUCKET} = one bucket), the unit Forge mods use.
 */
public interface FluidStorage {

	/**
	 * Inserts up to {@code maxAmount} of {@code variant}.
	 *
	 * @return the amount accepted (0..maxAmount)
	 */
	long insert(FluidVariant variant, long maxAmount, boolean simulate);

	/**
	 * Extracts up to {@code maxAmount} of {@code variant}.
	 *
	 * @return the amount removed (0..maxAmount)
	 */
	long extract(FluidVariant variant, long maxAmount, boolean simulate);

	long getAmount();

	long getCapacity();

	/** What is stored, or {@link FluidVariant#BLANK} when empty. */
	FluidVariant getVariant();
}
