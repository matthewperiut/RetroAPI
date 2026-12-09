package com.periut.retroapi.gamemode;

import com.periut.retroapi.entity.spawnegg.SpawnEggItem;
import com.periut.retroapi.entity.spawnegg.SpawnEggs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityRegistry;
import net.minecraft.entity.decoration.painting.PaintingEntity;
import net.minecraft.entity.vehicle.BoatEntity;
import net.minecraft.entity.vehicle.MinecartEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import java.lang.reflect.Field;
import java.util.List;

/**
 * What creative pick-block gives for an entity, as modern does: a minecart, boat or painting gives its
 * item; a mob gives its spawn egg - RetroAPI's own ({@link SpawnEggs}), else the StationAPI
 * {@code spawneggs} mod's when it is installed. Null when there is nothing to give.
 */
public final class PickedEntityItems {
	private PickedEntityItems() {
	}

	public static ItemStack of(final Entity entity) {
		if (entity == null) {
			return null;
		}
		if (entity instanceof PickableEntity pickable) {
			return pickable.getPickedStack();
		}
		if (entity instanceof MinecartEntity cart) {
			return switch (cart.type) {
				case 1 -> new ItemStack(Item.CHEST_MINECART);
				case 2 -> new ItemStack(Item.FURNACE_MINECART);
				default -> new ItemStack(Item.MINECART);
			};
		}
		if (entity instanceof BoatEntity) {
			return new ItemStack(Item.BOAT);
		}
		if (entity instanceof PaintingEntity) {
			return new ItemStack(Item.PAINTING);
		}

		final String id = EntityRegistry.getId(entity);
		if (id == null) {
			return null;
		}
		for (final Item egg : SpawnEggs.all()) {
			if (egg instanceof SpawnEggItem spawnEgg && id.equals(spawnEgg.getEntityId())) {
				return new ItemStack(egg);
			}
		}
		return spawnEggsMod(id);
	}

	/** DanyGames2014's Spawn Eggs (StationAPI): one item per entity id, {@code SpawnEggs.spawnEggs}. */
	private static ItemStack spawnEggsMod(final String id) {
		try {
			final Class<?> mod = Class.forName("net.danygames2014.spawneggs.SpawnEggs");
			final List<?> eggs = (List<?>) mod.getField("spawnEggs").get(null);
			if (eggs == null) {
				return null;
			}
			for (final Object egg : eggs) {
				final Field entity = egg.getClass().getField("spawnedEntity");
				if (egg instanceof Item item && id.equals(entity.get(egg))) {
					return new ItemStack(item);
				}
			}
		} catch (ReflectiveOperationException | LinkageError | ClassCastException ignored) {
			// Not installed, or a different version: no egg.
		}
		return null;
	}
}
