package com.periut.retroapi.register.item.event;

import net.ornithemc.osl.core.api.events.Event;


public class ItemRegistrationCallback {
	public static final Event<Runnable> EVENT = Event.runnable();
}
