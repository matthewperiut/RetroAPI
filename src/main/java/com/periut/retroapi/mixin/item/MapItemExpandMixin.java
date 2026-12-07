package com.periut.retroapi.mixin.item;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.item.MapItem;
import net.minecraft.item.map.MapState;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * {@code MapItem.update} counts the surface blocks under each map pixel in a {@code new int[256]} indexed
 * by block id, then scans {@code 0..255} for the most common one. A modded block (id &gt;= 256) at the
 * surface throws ArrayIndexOutOfBoundsException every tick a player holds a map over it. Both 256s become
 * one past the highest occupied block id, so the array fits every block that can be in the world while
 * staying small (it is allocated once per pixel).
 */
@Mixin(MapItem.class)
public class MapItemExpandMixin {
	@Unique
	private int retroapi$blockBound = 256;

	@Inject(method = "update", at = @At("HEAD"))
	private void retroapi$measureBlockIds(World world, Entity entity, MapState map, CallbackInfo ci) {
		int top = Block.BLOCKS.length - 1;
		while (top >= 256 && Block.BLOCKS[top] == null) {
			top--;
		}
		retroapi$blockBound = Math.max(256, top + 1);
	}

	@ModifyConstant(method = "update", constant = @Constant(intValue = 256))
	private int retroapi$blockIdBound(int original) {
		return retroapi$blockBound;
	}
}
