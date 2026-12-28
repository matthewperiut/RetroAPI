package com.periut.retroapi.netsync;

import java.util.HashSet;
import java.util.Set;

/** What is synced for one class, and how often. */
public class SyncOptions {
	public static final int DEFAULT_INTERVAL = 4;

	private boolean nbt = true;
	private boolean fields = true;
	private int interval = DEFAULT_INTERVAL;
	private final Set<String> excluded = new HashSet<>();

	/** Whether the class's NBT write and read methods are used. */
	public SyncOptions nbt(boolean nbt) { this.nbt = nbt; return this; }

	/** Whether the plain fields the modded class declares are synced. */
	public SyncOptions fields(boolean fields) { this.fields = fields; return this; }

	/** Ticks between checks for changes (at least 1). */
	public SyncOptions interval(int ticks) { this.interval = Math.max(1, ticks); return this; }

	/** Fields never synced, by name. */
	public SyncOptions exclude(String... names) {
		for (String name : names) this.excluded.add(name);
		return this;
	}

	public boolean nbt() { return this.nbt; }
	public boolean fields() { return this.fields; }
	public int interval() { return this.interval; }
	public Set<String> excluded() { return this.excluded; }
}
