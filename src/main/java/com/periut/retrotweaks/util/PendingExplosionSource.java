package com.periut.retrotweaks.util;

import net.minecraft.entity.Entity;

/**
 * Hands the about-to-explode entity to the {@code Explosion} it is about to create, for the two
 * vanilla call sites that build one with {@code source = null}: {@code TntEntity.explode()} and
 * {@code FireballEntity.tick()} - see {@code ExplosionMixin}.
 *
 * <p>A single slot, not a counter: the owning mixin sets it immediately before the synchronous
 * {@code World.createExplosion(...)} call, and {@code Explosion}'s constructor reads and clears it
 * before any block or entity is touched. Nothing in b1.7.3 nests a second {@code createExplosion}
 * inside that window (a destroyed TNT block only queues a primed entity).
 *
 * <p>Per-thread, and necessarily so: in singleplayer the client builds explosions of its own
 * ({@code ClientNetworkHandler} constructs {@code new Explosion(world, null, ...)} from the server's
 * packet) while the integrated server runs on another thread, and a plain static would let one
 * consume the slot the other had just filled.
 */
public final class PendingExplosionSource {

	private PendingExplosionSource() {}

	private static final ThreadLocal<Entity> PENDING = new ThreadLocal<>();

	public static void set(Entity source) {
		PENDING.set(source);
	}

	public static Entity takeAndClear() {
		Entity source = PENDING.get();
		// remove(), not set(null): the client and server threads live for the whole process, so a
		// lingering entry would pin a dead entity for as long as the game runs.
		PENDING.remove();
		return source;
	}
}
