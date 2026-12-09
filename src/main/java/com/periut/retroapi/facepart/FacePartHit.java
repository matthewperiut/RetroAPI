package com.periut.retroapi.facepart;

import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;

/** A ray hit on a face part of a {@link FacePartHost} (from {@link RetroFaceParts#raycast}): {@link #facePart} is its side. */
public class FacePartHit extends HitResult {
	public final int facePart;

	public FacePartHit(int x, int y, int z, int side, Vec3d pos, int facePart) {
		super(x, y, z, side, pos);
		this.facePart = facePart;
	}
}
