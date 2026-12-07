package com.periut.retroapi.parts;

import java.util.function.Supplier;
import net.ornithemc.osl.core.api.util.NamespacedIdentifier;

/**
 * A registered kind of part: an id that is saved with every instance, and the factory that rebuilds it on
 * load. Get one from {@link RetroParts#register}. The BuildCraft equivalent is the {@code pipeId -> Class}
 * map in {@code BlockGenericPipe.registerPipe}, keyed by a string here instead of an item id.
 */
public final class PartType<T extends Part> {
	private final NamespacedIdentifier id;
	private final Supplier<T> factory;

	PartType(NamespacedIdentifier id, Supplier<T> factory) {
		this.id = id;
		this.factory = factory;
	}

	public NamespacedIdentifier getId() {
		return id;
	}

	/** A fresh, unattached part of this type. Always create parts through here, never with {@code new} alone. */
	public T create() {
		T part = factory.get();
		part.type = this;
		return part;
	}

	@Override
	public String toString() {
		return id.toString();
	}
}
