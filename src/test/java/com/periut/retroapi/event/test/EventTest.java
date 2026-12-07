package com.periut.retroapi.event.test;

import com.periut.retroapi.commands.test.Tests;
import com.periut.retroapi.event.Event;
import com.periut.retroapi.event.EventFactory;
import com.periut.retroapi.event.FuelLookup;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Offline checks for {@link Event}. Freezing is global, so the late-registration check runs last.
 * FuelLookup listeners here ignore their stack and are called with {@code null}: no Minecraft class
 * is ever initialised.
 */
public final class EventTest {
	private EventTest() {}

	@SuppressWarnings("unchecked")
	public static void run() {
		Tests.group("events");

		Event<Consumer<List<String>>> event = EventFactory.createArrayBacked(Consumer.class, listeners -> log -> {
			for (Consumer<List<String>> l : listeners) l.accept(log);
		});
		List<String> log = new ArrayList<>();
		event.invoker().accept(log);
		Tests.check("zero listeners is a no-op", log.isEmpty());

		event.register(l -> l.add("a"));
		event.register(l -> l.add("b"));
		event.register(l -> l.add("c"));
		event.invoker().accept(log);
		Tests.eq("listeners run in registration order", List.of("a", "b", "c"), log);

		Tests.eq("FuelLookup with zero listeners answers 0", 0, FuelLookup.EVENT.invoker().getFuelTime(null));
		FuelLookup.EVENT.register(stack -> 0);
		FuelLookup.EVENT.register(stack -> 300);
		FuelLookup.EVENT.register(stack -> 1600);
		Tests.eq("FuelLookup returns the first positive answer", 300, FuelLookup.EVENT.invoker().getFuelTime(null));

		EventFactory.freeze();
		Tests.throwsError("registration after freeze throws", IllegalStateException.class,
			() -> event.register(l -> l.add("late")));
		log.clear();
		event.invoker().accept(log);
		Tests.eq("a rejected late listener is not called", List.of("a", "b", "c"), log);
	}
}
