package com.periut.retroapi.netsync;

import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.TntEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.FallingBlockEntity;
import net.minecraft.entity.WaterCreatureEntity;
import net.minecraft.entity.decoration.painting.PaintingEntity;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.entity.projectile.FireballEntity;
import net.minecraft.entity.projectile.FishingBobberEntity;
import net.minecraft.entity.projectile.thrown.EggEntity;
import net.minecraft.entity.projectile.thrown.SnowballEntity;
import net.minecraft.entity.vehicle.BoatEntity;
import net.minecraft.entity.vehicle.MinecartEntity;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

/** Tracking distance, interval and velocity by kind of entity: what vanilla uses for the closest kind. */
public record TrackingDefaults(int distance, int period, boolean velocity) {

	public static TrackingDefaults of(Class<? extends Entity> type) {
		if (WaterCreatureEntity.class.isAssignableFrom(type)) return new TrackingDefaults(160, 3, true);
		if (LivingEntity.class.isAssignableFrom(type)) return new TrackingDefaults(160, 3, false);
		if (ArrowEntity.class.isAssignableFrom(type)) return new TrackingDefaults(64, 20, false);
		if (FireballEntity.class.isAssignableFrom(type)) return new TrackingDefaults(64, 10, false);
		if (FishingBobberEntity.class.isAssignableFrom(type)) return new TrackingDefaults(64, 5, true);
		if (SnowballEntity.class.isAssignableFrom(type) || EggEntity.class.isAssignableFrom(type)) {
			return new TrackingDefaults(64, 10, true);
		}
		if (ItemEntity.class.isAssignableFrom(type)) return new TrackingDefaults(64, 20, true);
		if (MinecartEntity.class.isAssignableFrom(type) || BoatEntity.class.isAssignableFrom(type)) {
			return new TrackingDefaults(160, 5, true);
		}
		if (TntEntity.class.isAssignableFrom(type)) return new TrackingDefaults(160, 10, true);
		if (FallingBlockEntity.class.isAssignableFrom(type)) return new TrackingDefaults(160, 20, true);
		if (PaintingEntity.class.isAssignableFrom(type)) return new TrackingDefaults(160, Integer.MAX_VALUE, false);
		// A projectile of the mod's own: a plain Entity that remembers who threw it.
		if (holdsLivingEntity(type)) return new TrackingDefaults(64, 3, true);
		return new TrackingDefaults(160, 3, true);
	}

	private static boolean holdsLivingEntity(Class<?> type) {
		try {
			for (Class<?> c = type; c != null && c != Entity.class; c = c.getSuperclass()) {
				for (Field field : c.getDeclaredFields()) {
					if (!Modifier.isStatic(field.getModifiers()) && LivingEntity.class.isAssignableFrom(field.getType())) {
						return true;
					}
				}
			}
		} catch (LinkageError | RuntimeException missing) {
			// a field of a type that is not on this side
		}
		return false;
	}
}
