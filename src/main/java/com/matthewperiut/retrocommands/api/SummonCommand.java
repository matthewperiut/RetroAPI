package com.matthewperiut.retrocommands.api;

import net.minecraft.entity.Entity;
import net.minecraft.world.World;

/** Old-package {@link com.periut.retrocommands.api.SummonCommand}. */
@FunctionalInterface
public interface SummonCommand {
    Entity create(World level, PosParse pos, String[] parameters);
}
