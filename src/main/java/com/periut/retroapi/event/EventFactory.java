package com.periut.retroapi.event;

import java.util.function.Function;

/** Creates {@link Event}s. Mirrors Fabric's {@code EventFactory.createArrayBacked}. */
public final class EventFactory {
	private static volatile boolean frozen;

	private EventFactory() {}

	/**
	 * Creates an event whose invoker is built by {@code invokerFactory} from the current listener array.
	 * The factory must handle an empty array (zero listeners must be a no-op or a neutral answer).
	 */
	public static <T> Event<T> createArrayBacked(Class<? super T> type, Function<T[], T> invokerFactory) {
		return new Event<>(type, invokerFactory);
	}

	/** True once initialisation is over; {@link Event#register} throws from then on. */
	public static boolean isFrozen() {
		return frozen;
	}

	/**
	 * Ends the registration phase for every event. RetroAPI calls this at the first client or server
	 * world tick, after every mod's init, client-init and server-init has run. Idempotent.
	 * Mods should not call it.
	 */
	public static void freeze() {
		frozen = true;
	}
}
