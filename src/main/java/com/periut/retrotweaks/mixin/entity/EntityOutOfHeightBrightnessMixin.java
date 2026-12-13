package com.periut.retrotweaks.mixin.entity;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.periut.retrotweaks.config.Config;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * "Light Entities Outside the World Height". Beta lights an entity (and every particle, which is an
 * entity) only if its bounding box overlaps y 0-127; anywhere else it gets {@code minBrightness}, 0,
 * and draws pitch black - a player towering above y127 or anything in the void. With the option on,
 * the box is clamped into the column for that check and the light is read at the nearest in-world
 * block (y127 above, which is open sky as in modern, y0 below), so it is lit like the column's edge.
 * One array read per call, so nothing is cached.
 */
@Mixin(Entity.class)
public abstract class EntityOutOfHeightBrightnessMixin {

	@WrapOperation(method = "getBrightnessAtEyes",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;isRegionLoaded(IIIIII)Z"))
	private boolean retrotweaks$clampLoadedCheck(World world, int minX, int minY, int minZ, int maxX, int maxY,
			int maxZ, Operation<Boolean> original) {
		if (Config.GRAPHICS.lightOutsideWorldHeight) {
			minY = Math.max(0, Math.min(127, minY));
			maxY = Math.max(0, Math.min(127, maxY));
		}
		return original.call(world, minX, minY, minZ, maxX, maxY, maxZ);
	}

	@ModifyArg(method = "getBrightnessAtEyes",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;getLuminance(III)F"), index = 1)
	private int retrotweaks$clampLightY(int y) {
		return Config.GRAPHICS.lightOutsideWorldHeight ? Math.max(0, Math.min(127, y)) : y;
	}
}
