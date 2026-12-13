package net.minecraft.entity;

import java.util.HashMap;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.decoration.painting.PaintingEntity;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.mob.GhastEntity;
import net.minecraft.entity.mob.GiantEntity;
import net.minecraft.entity.mob.MonsterEntity;
import net.minecraft.entity.mob.PigZombieEntity;
import net.minecraft.entity.mob.SkeletonEntity;
import net.minecraft.entity.mob.SlimeEntity;
import net.minecraft.entity.mob.SpiderEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.passive.ChickenEntity;
import net.minecraft.entity.passive.CowEntity;
import net.minecraft.entity.passive.PigEntity;
import net.minecraft.entity.passive.SheepEntity;
import net.minecraft.entity.passive.SquidEntity;
import net.minecraft.entity.passive.WolfEntity;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.entity.projectile.thrown.SnowballEntity;
import net.minecraft.entity.vehicle.BoatEntity;
import net.minecraft.entity.vehicle.MinecartEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.world.World;

public class EntityRegistry {
	public static Map<String, Class<? extends Entity>> idToClass = new HashMap<>();
	public static Map<Class<? extends Entity>, String> classToId = new HashMap<>();
	private static Map<Integer, Class<? extends Entity>> rawIdToClass = new HashMap<>();
	private static Map<Class<? extends Entity>, Integer> classToRawId = new HashMap<>();

	private static void register(Class<? extends Entity> entityClass, String id, int rawId) {
		idToClass.put(id, entityClass);
		classToId.put(entityClass, id);
		rawIdToClass.put(rawId, entityClass);
		classToRawId.put(entityClass, rawId);
	}

	public static Entity create(String id, World world) {
		Object object2 = null;

		try {
			Class class = idToClass.get(id);
			if (class != null) {
				object2 = (Entity)class.getConstructor(World.class).newInstance(world);
			}
		} catch (Exception exception) {
			exception.printStackTrace();
		}

		return (Entity)object2;
	}

	public static Entity getEntityFromNbt(NbtCompound nbt, World world) {
		Object object2 = null;

		try {
			Class class = idToClass.get(nbt.getString("id"));
			if (class != null) {
				object2 = (Entity)class.getConstructor(World.class).newInstance(world);
			}
		} catch (Exception exception) {
			exception.printStackTrace();
		}

		if (object2 != null) {
			((Entity)object2).read(nbt);
		} else {
			System.out.println("Skipping Entity with id " + nbt.getString("id"));
		}

		return (Entity)object2;
	}

	@Environment(EnvType.CLIENT)
	public static Entity create(int rawId, World world) {
		Object object2 = null;

		try {
			Class class = rawIdToClass.get(rawId);
			if (class != null) {
				object2 = (Entity)class.getConstructor(World.class).newInstance(world);
			}
		} catch (Exception exception) {
			exception.printStackTrace();
		}

		if (object2 == null) {
			System.out.println("Skipping Entity with id " + rawId);
		}

		return (Entity)object2;
	}

	public static int getRawId(Entity entity) {
		return classToRawId.get(entity.getClass());
	}

	public static String getId(Entity entity) {
		return classToId.get(entity.getClass());
	}

	static {
		register(ArrowEntity.class, "Arrow", 10);
		register(SnowballEntity.class, "Snowball", 11);
		register(ItemEntity.class, "Item", 1);
		register(PaintingEntity.class, "Painting", 9);
		register(LivingEntity.class, "Mob", 48);
		register(MonsterEntity.class, "Monster", 49);
		register(CreeperEntity.class, "Creeper", 50);
		register(SkeletonEntity.class, "Skeleton", 51);
		register(SpiderEntity.class, "Spider", 52);
		register(GiantEntity.class, "Giant", 53);
		register(ZombieEntity.class, "Zombie", 54);
		register(SlimeEntity.class, "Slime", 55);
		register(GhastEntity.class, "Ghast", 56);
		register(PigZombieEntity.class, "PigZombie", 57);
		register(PigEntity.class, "Pig", 90);
		register(SheepEntity.class, "Sheep", 91);
		register(CowEntity.class, "Cow", 92);
		register(ChickenEntity.class, "Chicken", 93);
		register(SquidEntity.class, "Squid", 94);
		register(WolfEntity.class, "Wolf", 95);
		register(TntEntity.class, "PrimedTnt", 20);
		register(FallingBlockEntity.class, "FallingSand", 21);
		register(MinecartEntity.class, "Minecart", 40);
		register(BoatEntity.class, "Boat", 41);
	}
}
