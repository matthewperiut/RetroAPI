package com.periut.retroapi.mixin.voxelshapes;

import com.periut.retroapi.voxelshapes.HasCollisionVoxelShape;
import com.periut.retroapi.voxelshapes.HasVoxelShape;
import com.periut.retroapi.voxelshapes.VoxelShape;
import net.minecraft.block.Block;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;

@Mixin(Block.class)
public class BlockVoxelShapeMixin {
    @Inject(method = "addIntersectingBoundingBox(Lnet/minecraft/world/World;IIILnet/minecraft/util/math/Box;Ljava/util/ArrayList;)V", at = @At("HEAD"), cancellable = true)
    private void retroapi$addVoxelShapesToCollision(World world, int x, int y, int z, Box box, ArrayList<Box> boxes, CallbackInfo ci) {
        if (this instanceof HasCollisionVoxelShape hasCollisionVoxelShape) {
            retroapi$addTouching(hasCollisionVoxelShape.getCollisionVoxelShape(world, x, y, z), box, boxes);
            ci.cancel();
        } else if (this instanceof HasVoxelShape hasVoxelShape) {
            retroapi$addTouching(hasVoxelShape.getVoxelShape(world, x, y, z), box, boxes);
            ci.cancel();
        }
    }

    /** Only boxes that touch the query, as vanilla: callers take any box in the list for a collision. */
    @Unique
    private static void retroapi$addTouching(VoxelShape voxelShape, Box box, ArrayList<Box> boxes) {
        if (voxelShape == null) return;
        for (Box part : voxelShape.getOffsetBoxes()) {
            if (box.intersects(part)) boxes.add(part);
        }
    }

    @Inject(method = "raycast(Lnet/minecraft/world/World;IIILnet/minecraft/util/math/Vec3d;Lnet/minecraft/util/math/Vec3d;)Lnet/minecraft/util/hit/HitResult;", at = @At("HEAD"), cancellable = true)
    private void retroapi$allowMineThroughBlock(World world, int x, int y, int z, Vec3d startPos, Vec3d endPos, CallbackInfoReturnable<HitResult> cir) {
        if (this instanceof HasVoxelShape hasVoxelShape) {
            startPos = startPos.add(-x, -y, -z);
            endPos = endPos.add(-x, -y, -z);
            VoxelShape voxelShape = hasVoxelShape.getVoxelShape(world, x, y, z);
            if (voxelShape == null) return;
            // The NEAREST hit over all boxes, not the first box listed: with overlapping boxes the
            // first-listed box can be one the ray only reaches after passing through another.
            HitResult best = null;
            double bestDistance = Double.MAX_VALUE;
            for (Box box : voxelShape.getBoxes()) {
                Vec3d northVec = startPos.interpolateByX(endPos, box.minX);
                Vec3d southVec = startPos.interpolateByX(endPos, box.maxX);
                Vec3d downVec = startPos.interpolateByY(endPos, box.minY);
                Vec3d upVec = startPos.interpolateByY(endPos, box.maxY);
                Vec3d eastVec = startPos.interpolateByZ(endPos, box.minZ);
                Vec3d westVec = startPos.interpolateByZ(endPos, box.maxZ);

                if (!retroapi$containsInYZPlane(box, northVec)) northVec = null;
                if (!retroapi$containsInYZPlane(box, southVec)) southVec = null;
                if (!retroapi$containsInXZPlane(box, downVec)) downVec = null;
                if (!retroapi$containsInXZPlane(box, upVec)) upVec = null;
                if (!retroapi$containsInXYPlane(box, eastVec)) eastVec = null;
                if (!retroapi$containsInXYPlane(box, westVec)) westVec = null;

                Vec3d hitPos = null;
                if (northVec != null && (hitPos == null || startPos.distanceTo(northVec) < startPos.distanceTo(hitPos))) {
                    hitPos = northVec;
                }

                if (southVec != null && (hitPos == null || startPos.distanceTo(southVec) < startPos.distanceTo(hitPos))) {
                    hitPos = southVec;
                }

                if (downVec != null && (hitPos == null || startPos.distanceTo(downVec) < startPos.distanceTo(hitPos))) {
                    hitPos = downVec;
                }

                if (upVec != null && (hitPos == null || startPos.distanceTo(upVec) < startPos.distanceTo(hitPos))) {
                    hitPos = upVec;
                }

                if (eastVec != null && (hitPos == null || startPos.distanceTo(eastVec) < startPos.distanceTo(hitPos))) {
                    hitPos = eastVec;
                }

                if (westVec != null && (hitPos == null || startPos.distanceTo(westVec) < startPos.distanceTo(hitPos))) {
                    hitPos = westVec;
                }

                if (hitPos != null) {
                    byte side = -1;
                    if (hitPos == northVec) side = 4;
                    if (hitPos == southVec) side = 5;
                    if (hitPos == downVec) side = 0;
                    if (hitPos == upVec) side = 1;
                    if (hitPos == eastVec) side = 2;
                    if (hitPos == westVec) side = 3;

                    double distance = startPos.squaredDistanceTo(hitPos);
                    if (distance < bestDistance) {
                        bestDistance = distance;
                        best = new HitResult(x, y, z, side, hitPos.add(x, y, z));
                    }
                }
            }
            cir.setReturnValue(best);
        }
    }

    @Unique
    private boolean retroapi$containsInYZPlane(Box box, Vec3d vec3d) {
        return vec3d != null && vec3d.y >= box.minY && vec3d.y <= box.maxY && vec3d.z >= box.minZ && vec3d.z <= box.maxZ;
    }

    @Unique
    private boolean retroapi$containsInXZPlane(Box box, Vec3d vec3d) {
        return vec3d != null && vec3d.x >= box.minX && vec3d.x <= box.maxX && vec3d.z >= box.minZ && vec3d.z <= box.maxZ;
    }

    @Unique
    private boolean retroapi$containsInXYPlane(Box box, Vec3d vec3d) {
        return vec3d != null && vec3d.x >= box.minX && vec3d.x <= box.maxX && vec3d.y >= box.minY && vec3d.y <= box.maxY;
    }
}
