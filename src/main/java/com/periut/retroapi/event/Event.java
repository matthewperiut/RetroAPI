package com.periut.retroapi.event;

import java.lang.reflect.Array;
import java.util.Arrays;
import java.util.Objects;
import java.util.function.Function;

/**
 * A list of listeners of type {@code T}, called through {@link #invoker()}. Same shape as Fabric's
 * {@code Event<T>}, so Fabric-style code reads the same: create one with
 * {@link EventFactory#createArrayBacked(Class, Function)}, add listeners with {@link #register}, and
 * fire it with {@code EVENT.invoker().method(args)}.
 *
 * <p>Listeners may only be registered while mods initialise ({@code initRetro()} and the client/server
 * entrypoints). The first game tick freezes every event; {@link #register} then throws instead of
 * silently adding a listener that some ticks would miss.
 */
public final class Event<T> {
	private final Class<? super T> type;
	private final Function<T[], T> invokerFactory;
	private T[] listeners;
	private volatile T invoker;

	@SuppressWarnings("unchecked")
	Event(Class<? super T> type, Function<T[], T> invokerFactory) {
		this.type = type;
		this.invokerFactory = invokerFactory;
		this.listeners = (T[]) Array.newInstance(type, 0);
		this.invoker = invokerFactory.apply(this.listeners);
	}

	/** Returns a {@code T} that calls every registered listener in registration order. */
	public T invoker() {
		return invoker;
	}

	/**
	 * Adds a listener. Listeners run in registration order.
	 *
	 * @throws IllegalStateException if called after initialisation (events are frozen at the first tick)
	 */
	public synchronized void register(T listener) {
		Objects.requireNonNull(listener, "listener");
		if (EventFactory.isFrozen()) {
			throw new IllegalStateException("Cannot register a " + type.getName()
				+ " listener after initialization; register it from initRetro() or a RetroAPI client/server entrypoint");
		}
		listeners = Arrays.copyOf(listeners, listeners.length + 1);
		listeners[listeners.length - 1] = listener;
		invoker = invokerFactory.apply(listeners);
	}
}
