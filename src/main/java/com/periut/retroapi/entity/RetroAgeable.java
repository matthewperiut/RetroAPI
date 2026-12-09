package com.periut.retroapi.entity;

import net.minecraft.entity.LivingEntity;
import net.minecraft.world.World;

/**
 * A mob with a baby form. Implemented by the mob class (or added to one by a mixin).
 *
 * <p>Beta has no babies, so nothing implements this out of the box. A mob that does gets modern's
 * egg-on-mob behaviour: its spawn egg, used on a grown one, hatches {@link #createBaby} at its feet.
 */
public interface RetroAgeable {

	/** Whether this one is still a baby (a baby is never given another baby). */
	boolean isBaby();

	/** A new baby of this mob's kind, not yet added to the world; null for none. */
	LivingEntity createBaby(World world);
}
