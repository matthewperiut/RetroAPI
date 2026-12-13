package net.minecraft.world;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.block.BedBlock;
import net.minecraft.block.material.Material;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.ai.pathing.Path;
import net.minecraft.entity.ai.pathing.PathNode;
import net.minecraft.entity.ai.pathing.PathNodeNavigator;
import net.minecraft.entity.mob.SkeletonEntity;
import net.minecraft.entity.mob.SpiderEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.passive.SheepEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.EntitySpawnGroup;

public final class NaturalSpawner {
	private static Set<ChunkPos> mobSpawningChunks = new HashSet<>();
	protected static final Class<? extends LivingEntity>[] MONSTER_TYPE = new Class[]{SpiderEntity.class, ZombieEntity.class, SkeletonEntity.class};

	protected static BlockPos getRandomPosInChunk(World world, int chunkX, int chunkZ) {
		int i = chunkX + world.random.nextInt(16);
		int j = world.random.nextInt(128);
		int k = chunkZ + world.random.nextInt(16);
		return new BlockPos(i, j, k);
	}

	public static final int tick(World world, boolean spawnAnimals, boolean spawnMonsters) {
		if (!spawnAnimals && !spawnMonsters) {
			return 0;
		}

		mobSpawningChunks.clear();

		for (int i3 = 0; i3 < world.players.size(); i3++) {
			PlayerEntity playerEntity = world.players.get(i3);
			int j6 = MathHelper.floor(playerEntity.x / 16.0);
			int k8 = MathHelper.floor(playerEntity.z / 16.0);
			int m10 = 8;

			for (int o = -m10; o <= m10; o++) {
				for (int p = -m10; p <= m10; p++) {
					mobSpawningChunks.add(new ChunkPos(o + j6, p + k8));
				}
			}
		}

		int var35 = 0;
		Vec3i vec3i = world.getSpawnPos();

		for (SpawnGroup spawnGroup : SpawnGroup.values()) {
			if ((!spawnGroup.isPeaceful() || spawnMonsters)
				&& (spawnGroup.isPeaceful() || spawnAnimals)
				&& world.countEntities(spawnGroup.getCreatureClass()) <= spawnGroup.getCapacity() * mobSpawningChunks.size() / 256) {
				label130:
				for (ChunkPos chunkPos : mobSpawningChunks) {
					Biome biome = world.getBiomeSource().getBiome(chunkPos);
					List list = biome.getSpawnableEntities(spawnGroup);
					if (list != null && !list.isEmpty()) {
						int q = 0;

						for (EntitySpawnGroup entitySpawnGroup22 : list) {
							q += entitySpawnGroup22.amount;
						}

						int r = world.random.nextInt(q);
						EntitySpawnGroup entitySpawnGroup23 = (EntitySpawnGroup)list.get(0);

						for (EntitySpawnGroup entitySpawnGroup26 : list) {
							r -= entitySpawnGroup26.amount;
							if (r < 0) {
								entitySpawnGroup23 = entitySpawnGroup26;
								break;
							}
						}

						BlockPos blockPos = getRandomPosInChunk(world, chunkPos.x * 16, chunkPos.z * 16);
						int s = blockPos.x;
						int t = blockPos.y;
						int u = blockPos.z;
						if (!world.shouldSuffocate(s, t, u) && world.getMaterial(s, t, u) == spawnGroup.getSpawnMaterial()) {
							int v = 0;

							for (int w = 0; w < 3; w++) {
								int x = s;
								int y = t;
								int z = u;
								int a = 6;

								for (int b = 0; b < 4; b++) {
									x += world.random.nextInt(a) - world.random.nextInt(a);
									y += world.random.nextInt(1) - world.random.nextInt(1);
									z += world.random.nextInt(a) - world.random.nextInt(a);
									if (isValidSpawnPos(spawnGroup, world, x, y, z)) {
										float f = x + 0.5F;
										float g = y;
										float h = z + 0.5F;
										if (world.getClosestPlayer(f, g, h, 24.0) == null) {
											float i40 = f - vec3i.x;
											float j43 = g - vec3i.y;
											float l46 = h - vec3i.z;
											float m47 = i40 * i40 + j43 * j43 + l46 * l46;
											if (!(m47 < 576.0F)) {
												try {
													livingEntity41 = entitySpawnGroup23.clazz.getConstructor(World.class).newInstance(world);
												} catch (Exception exception) {
													exception.printStackTrace();
													return var35;
												}

												livingEntity41.setPositionAndAnglesKeepPrevAngles(f, g, h, world.random.nextFloat() * 360.0F, 0.0F);
												if (livingEntity41.canSpawn()) {
													v++;
													world.spawnEntity(livingEntity41);
													postSpawnEntity(livingEntity41, world, f, g, h);
													if (v >= livingEntity41.getLimitPerChunk()) {
														continue label130;
													}
												}

												var35 += v;
											}
										}
									}
								}
							}
						}
					}
				}
			}
		}

		return var35;
	}

	private static boolean isValidSpawnPos(SpawnGroup spawnGroup, World world, int x, int y, int z) {
		return spawnGroup.getSpawnMaterial() == Material.WATER
			? world.getMaterial(x, y, z).isFluid() && !world.shouldSuffocate(x, y + 1, z)
			: world.shouldSuffocate(x, y - 1, z) && !world.shouldSuffocate(x, y, z) && !world.getMaterial(x, y, z).isFluid() && !world.shouldSuffocate(x, y + 1, z);
	}

	private static void postSpawnEntity(LivingEntity entity, World world, float x, float y, float z) {
		if (entity instanceof SpiderEntity && world.random.nextInt(100) == 0) {
			SkeletonEntity skeletonEntity = new SkeletonEntity(world);
			skeletonEntity.setPositionAndAnglesKeepPrevAngles(x, y, z, entity.yaw, 0.0F);
			world.spawnEntity(skeletonEntity);
			skeletonEntity.setVehicle(entity);
		} else if (entity instanceof SheepEntity) {
			((SheepEntity)entity).setColor(SheepEntity.generateDefaultColor(world.random));
		}
	}

	public static boolean spawnMonstersAndWakePlayers(World world, List<PlayerEntity> players) {
		int i = 0;
		PathNodeNavigator pathNodeNavigator = new PathNodeNavigator(world);

		for (PlayerEntity playerEntity : players) {
			Class[] classs = MONSTER_TYPE;
			if (classs != null && classs.length != 0) {
				int j = 0;

				for (int k = 0; k < 20 && j == 0; k++) {
					int l = MathHelper.floor(playerEntity.x) + world.random.nextInt(32) - world.random.nextInt(32);
					int m = MathHelper.floor(playerEntity.z) + world.random.nextInt(32) - world.random.nextInt(32);
					int n = MathHelper.floor(playerEntity.y) + world.random.nextInt(16) - world.random.nextInt(16);
					if (n < 1) {
						n = 1;
					} else if (n > 128) {
						n = 128;
					}

					int o = world.random.nextInt(classs.length);
					int p = n;

					while (p > 2 && !world.shouldSuffocate(l, p - 1, m)) {
						p--;
					}

					while (!isValidSpawnPos(SpawnGroup.MONSTER, world, l, p, m) && p < n + 16 && p < 128) {
						p++;
					}

					if (p < n + 16 && p < 128) {
						float f = l + 0.5F;
						float g = p;
						float h = m + 0.5F;

						LivingEntity livingEntity17;
						try {
							livingEntity17 = (LivingEntity)classs[o].getConstructor(World.class).newInstance(world);
						} catch (Exception exception) {
							exception.printStackTrace();
							return (boolean)i;
						}

						livingEntity17.setPositionAndAnglesKeepPrevAngles(f, g, h, world.random.nextFloat() * 360.0F, 0.0F);
						if (livingEntity17.canSpawn()) {
							Path path = pathNodeNavigator.findPath(livingEntity17, playerEntity, 32.0F);
							if (path != null && path.length > 1) {
								PathNode pathNode = path.getEnd();
								if (Math.abs(pathNode.x - playerEntity.x) < 1.5 && Math.abs(pathNode.z - playerEntity.z) < 1.5 && Math.abs(pathNode.y - playerEntity.y) < 1.5) {
									Vec3i vec3i = BedBlock.findWakeUpPosition(
										world, MathHelper.floor(playerEntity.x), MathHelper.floor(playerEntity.y), MathHelper.floor(playerEntity.z), 1
									);
									if (vec3i == null) {
										vec3i = new Vec3i(l, p + 1, m);
									}

									livingEntity17.setPositionAndAnglesKeepPrevAngles(vec3i.x + 0.5F, vec3i.y, vec3i.z + 0.5F, 0.0F, 0.0F);
									world.spawnEntity(livingEntity17);
									postSpawnEntity(livingEntity17, world, vec3i.x + 0.5F, vec3i.y, vec3i.z + 0.5F);
									playerEntity.wakeUp(true, false, false);
									livingEntity17.makeSound();
									i = 1;
									j = 1;
								}
							}
						}
					}
				}
			}
		}

		return (boolean)i;
	}
}
