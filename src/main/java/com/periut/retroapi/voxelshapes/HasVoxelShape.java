package com.periut.retroapi.voxelshapes;

import net.minecraft.world.World;

/**
 * Implement on a Block to give it a multi-box SELECTION shape: the mouse-over outline,
 * raytracing (you can mine through the gaps), and, unless {@link HasCollisionVoxelShape}
 * is also implemented, entity collision. Return null to fall back to vanilla handling
 * for that position. Ported from matthewperiut/voxelshapes.
 */
public interface HasVoxelShape {
    VoxelShape getVoxelShape(World world, int x, int y, int z);

    /**
     * Client only: the shape drawn as the mouse-over OUTLINE this frame. {@code tickDelta} is the
     * render partial tick (0..1 between the previous and current tick), so a block whose shape moves
     * over time (a piston plate, say) can draw its outline at the same interpolated position as its
     * model. Ray hits and collision still use {@link #getVoxelShape}. Defaults to {@link #getVoxelShape}.
     */
    default VoxelShape getOutlineVoxelShape(World world, int x, int y, int z, float tickDelta) {
        return getVoxelShape(world, x, y, z);
    }
}
