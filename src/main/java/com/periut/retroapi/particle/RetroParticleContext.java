package com.periut.retroapi.particle;

import java.util.ArrayList;

/**
 * A scope of {@link RetroParticleOptions} for particle spawn sites you cannot pass options to directly
 * (vanilla code, other mods). While a scope is open, every particle created through
 * {@code World.addParticle} on this thread gets its options - the client applies them to the particle
 * object it builds, and a dedicated server forwards them with RetroAPI's particle bridge.
 *
 * <pre>
 * try (RetroParticleContext.Scope s = RetroParticleContext.push(RetroParticleOptions.tint(0x40FF40))) {
 *     world.addParticle("smoke", x, y, z, 0, 0, 0);   // green smoke
 * }
 * RetroParticleContext.run(options, () -&gt; vanillaThingThatSpawnsParticles());
 * </pre>
 *
 * <p>Scopes nest: an inner scope's properties win, unset ones are inherited from the outer scope.
 * Thread-local, so a server thread never affects the client thread and vice versa.
 */
public final class RetroParticleContext {

	private static final ThreadLocal<ArrayList<RetroParticleOptions>> STACK = ThreadLocal.withInitial(ArrayList::new);

	private RetroParticleContext() {}

	/** Opens a scope; close it (try-with-resources) to restore the previous options. Null acts like NONE. */
	public static Scope push(RetroParticleOptions options) {
		ArrayList<RetroParticleOptions> stack = STACK.get();
		stack.add(current().overlay(options));
		return new Scope(stack, stack.size());
	}

	/** Runs {@code action} with {@code options} in effect. */
	public static void run(RetroParticleOptions options, Runnable action) {
		try (Scope ignored = push(options)) {
			action.run();
		}
	}

	/** The options in effect on this thread right now ({@link RetroParticleOptions#NONE} outside any scope). */
	public static RetroParticleOptions current() {
		ArrayList<RetroParticleOptions> stack = STACK.get();
		return stack.isEmpty() ? RetroParticleOptions.NONE : stack.get(stack.size() - 1);
	}

	/** Number of open scopes on this thread (for tests and debugging). */
	public static int depth() {
		return STACK.get().size();
	}

	/** An open scope. Closing is idempotent; closing an outer scope also closes any still-open inner ones. */
	public static final class Scope implements AutoCloseable {
		private final ArrayList<RetroParticleOptions> stack;
		private final int depth;
		private boolean closed;

		private Scope(ArrayList<RetroParticleOptions> stack, int depth) {
			this.stack = stack;
			this.depth = depth;
		}

		@Override
		public void close() {
			if (this.closed) {
				return;
			}
			this.closed = true;
			while (this.stack.size() >= this.depth) {
				this.stack.remove(this.stack.size() - 1);
			}
		}
	}
}
