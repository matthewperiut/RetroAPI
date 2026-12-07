package com.periut.retroapi.fluid;

import net.minecraft.nbt.NbtCompound;
import net.ornithemc.osl.core.api.util.NamespacedIdentifier;
import net.ornithemc.osl.core.api.util.NamespacedIdentifiers;

import java.util.Objects;

/**
 * An immutable kind of fluid: a fluid id plus an optional meta ({@link #NO_META} when unused). The beta
 * stand-in for Fabric Transfer's {@code FluidVariant}; amounts live in the storage, never here.
 *
 * <p>This class holds only the id, so it can be used without the game loaded. Resolve it to the
 * registered fluid with {@link RetroFluid#get(NamespacedIdentifier)}.
 */
public final class FluidVariant {

	public static final int NO_META = -1;

	/** "No fluid": what an empty storage reports. */
	public static final FluidVariant BLANK = new FluidVariant(null, NO_META);

	private final NamespacedIdentifier fluid;
	private final int meta;

	private FluidVariant(NamespacedIdentifier fluid, int meta) {
		this.fluid = fluid;
		this.meta = meta;
	}

	public static FluidVariant of(NamespacedIdentifier fluid) {
		return of(fluid, NO_META);
	}

	public static FluidVariant of(NamespacedIdentifier fluid, int meta) {
		return fluid == null ? BLANK : new FluidVariant(fluid, meta);
	}

	/** The fluid id, or null for {@link #BLANK}. */
	public NamespacedIdentifier getFluid() {
		return fluid;
	}

	public int getMeta() {
		return meta;
	}

	public boolean isBlank() {
		return fluid == null;
	}

	/** Writes {@code fluid} (and {@code meta} when set) into nbt. Writes nothing for {@link #BLANK}. */
	public void writeNbt(NbtCompound nbt) {
		if (fluid == null) {
			return;
		}
		nbt.putString("fluid", fluid.toString());
		if (meta != NO_META) {
			nbt.putInt("meta", meta);
		}
	}

	/** Reads what {@link #writeNbt} wrote; {@link #BLANK} if there is no fluid. */
	public static FluidVariant fromNbt(NbtCompound nbt) {
		if (!nbt.contains("fluid")) {
			return BLANK;
		}
		String id = nbt.getString("fluid");
		int colon = id.indexOf(':');
		NamespacedIdentifier fluid = colon < 0
			? NamespacedIdentifiers.from("minecraft", id)
			: NamespacedIdentifiers.from(id.substring(0, colon), id.substring(colon + 1));
		return of(fluid, nbt.contains("meta") ? nbt.getInt("meta") : NO_META);
	}

	@Override
	public boolean equals(Object o) {
		return this == o || o instanceof FluidVariant other
			&& meta == other.meta && Objects.equals(fluid, other.fluid);
	}

	@Override
	public int hashCode() {
		return Objects.hashCode(fluid) * 31 + meta;
	}

	@Override
	public String toString() {
		return fluid == null ? "blank" : meta == NO_META ? fluid.toString() : fluid + "@" + meta;
	}
}
