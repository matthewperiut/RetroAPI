package com.matthewperiut.retrocommands.api;

import net.minecraft.entity.player.PlayerEntity;

/** Old-package {@link com.periut.retrocommands.api.PosParse}; fields x/y/z/valid are inherited. */
public class PosParse extends com.periut.retrocommands.api.PosParse {
    public PosParse(double x, double y, double z) {
        super(x, y, z);
    }

    public PosParse(PlayerEntity player) {
        super(player);
    }

    public PosParse(PlayerEntity player, int start, String[] segments) {
        super(player, start, segments);
    }

    public PosParse(double x, double y, double z, int start, String[] segments) {
        super(x, y, z, start, segments);
    }

    static PosParse of(com.periut.retrocommands.api.PosParse pos) {
        if (pos instanceof PosParse old) return old;
        PosParse old = new PosParse(pos.x, pos.y, pos.z);
        old.valid = pos.valid;
        return old;
    }
}
