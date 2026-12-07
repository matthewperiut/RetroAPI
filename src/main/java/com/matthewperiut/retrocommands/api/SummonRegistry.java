package com.matthewperiut.retrocommands.api;

import net.minecraft.entity.Entity;
import net.minecraft.world.World;

/** Old-package {@link com.periut.retrocommands.api.SummonRegistry}. */
public class SummonRegistry {
    public static void add(Class<? extends Entity> entity, SummonCommand cmd, String param_desc) {
        com.periut.retrocommands.api.SummonRegistry.add(entity,
            (world, pos, parameters) -> cmd.create(world, PosParse.of(pos), parameters), param_desc);
    }

    public static Entity create(Class<? extends Entity> entityClass, World level, PosParse pos, String[] param) {
        return com.periut.retrocommands.api.SummonRegistry.create(entityClass, level, pos, param);
    }
}
