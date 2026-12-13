package net.minecraft.item;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.block.MapColor;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.map.MapState;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.MapUpdateS2CPacket;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;

public class MapItem extends NetworkSyncedItem {
	protected MapItem(int i) {
		super(i);
		this.setMaxCount(1);
	}

	@Environment(EnvType.CLIENT)
	public static MapState getMapState(short mapId, World world) {
		String string = "map_" + mapId;
		MapState mapState = world.getOrCreateState(MapState.class, "map_" + mapId);
		if (mapState == null) {
			int i = world.getIdCount("map");
			string = "map_" + i;
			mapState = new MapState(string);
			world.setState(string, mapState);
		}

		return mapState;
	}

	public MapState getSavedMapState(ItemStack stack, World world) {
		String string = "map_" + stack.getDamage();
		MapState mapState = world.getOrCreateState(MapState.class, "map_" + stack.getDamage());
		if (mapState == null) {
			stack.setDamage(world.getIdCount("map"));
			string = "map_" + stack.getDamage();
			mapState = new MapState(string);
			mapState.centerX = world.getProperties().getSpawnX();
			mapState.centerZ = world.getProperties().getSpawnZ();
			mapState.scale = 3;
			mapState.dimension = (byte)world.dimension.id;
			mapState.markDirty();
			world.setState(string, mapState);
		}

		return mapState;
	}

	public void update(World world, Entity entity, MapState map) {
		if (world.dimension.id == map.dimension) {
			int i = 128;
			int j = 128;
			int k = 1 << map.scale;
			int l = map.centerX;
			int m = map.centerZ;
			int n = MathHelper.floor(entity.x - l) / k + i / 2;
			int o = MathHelper.floor(entity.z - m) / k + j / 2;
			int p = 128 / k;
			if (world.dimension.hasCeiling) {
				p /= 2;
			}

			map.inventoryTicks++;

			for (int q = n - p + 1; q < n + p; q++) {
				if ((q & 15) == (map.inventoryTicks & 15)) {
					int r = 255;
					int s = 0;
					double d15 = 0.0;

					for (int t = o - p - 1; t < o + p; t++) {
						if (q >= 0 && t >= -1 && q < i && t < j) {
							int u = q - n;
							int v = t - o;
							int w = u * u + v * v > (p - 2) * (p - 2) ? 1 : 0;
							int x = (l / k + q - i / 2) * k;
							int y = (m / k + t - j / 2) * k;
							int z = 0;
							int a = 0;
							int b = 0;
							int[] is25 = new int[256];
							Chunk chunk = world.getChunkFromPos(x, y);
							int c = x & 15;
							int d28 = y & 15;
							int e29 = 0;
							double e30 = 0.0;
							if (world.dimension.hasCeiling) {
								int f31 = x + y * 231871;
								f31 = f31 * f31 * 31287121 + f31 * 11;
								if ((f31 >> 20 & 1) == 0) {
									is25[Block.DIRT.id] = is25[Block.DIRT.id] + 10;
								} else {
									is25[Block.STONE.id] = is25[Block.STONE.id] + 10;
								}

								e30 = 100.0;
							} else {
								for (int g = 0; g < k; g++) {
									for (int h = 0; h < k; h++) {
										int ij = chunk.getHeight(g + c, h + d28) + 1;
										int il = 0;
										if (ij > 1) {
											int im = 0;

											do {
												var52 = true;
												il = chunk.getBlockId(g + c, ij - 1, h + d28);
												if (il == 0) {
													var52 = false;
												} else if (ij > 0 && il > 0 && Block.BLOCKS[il].material.mapColor == MapColor.CLEAR) {
													var52 = false;
												}

												if (!var52) {
													ij--;
													il = chunk.getBlockId(g + c, ij - 1, h + d28);
												}
											} while (!var52);

											if (il != 0 && Block.BLOCKS[il].material.isFluid()) {
												int io = ij - 1;
												int iq = 0;

												do {
													iq = chunk.getBlockId(g + c, io--, h + d28);
													e29++;
												} while (io > 0 && iq != 0 && Block.BLOCKS[iq].material.isFluid());
											}
										}

										e30 += (double)ij / (k * k);
										is25[il]++;
									}
								}
							}

							e29 /= k * k;
							z /= k * k;
							a /= k * k;
							b /= k * k;
							int var47 = 0;
							int ii = 0;

							for (int ik = 0; ik < 256; ik++) {
								if (is25[ik] > var47) {
									ii = ik;
									var47 = is25[ik];
								}
							}

							double f37 = (e30 - d15) * 4.0 / (k + 4) + ((q + t & 1) - 0.5) * 0.4;
							int in = 1;
							if (f37 > 0.6) {
								in = 2;
							}

							if (f37 < -0.6) {
								in = 0;
							}

							int ip = 0;
							if (ii > 0) {
								MapColor mapColor = Block.BLOCKS[ii].material.mapColor;
								if (mapColor == MapColor.BLUE) {
									f37 = e29 * 0.1 + (q + t & 1) * 0.2;
									in = 1;
									if (f37 < 0.5) {
										in = 2;
									}

									if (f37 > 0.9) {
										in = 0;
									}
								}

								ip = mapColor.id;
							}

							d15 = e30;
							if (t >= 0 && u * u + v * v < p * p && (w == 0 || (q + t & 1) != 0)) {
								int ir = map.colors[q + t * i];
								int is46 = (byte)(ip * 4 + in);
								if (ir != is46) {
									if (r > t) {
										r = t;
									}

									if (s < t) {
										s = t;
									}

									map.colors[q + t * i] = (byte)is46;
								}
							}
						}
					}

					if (r <= s) {
						map.markDirty(q, r, s);
					}
				}
			}
		}
	}

	@Override
	public void inventoryTick(ItemStack stack, World world, Entity entity, int slot, boolean selected) {
		if (!world.isRemote) {
			MapState mapState = this.getSavedMapState(stack, world);
			if (entity instanceof PlayerEntity) {
				PlayerEntity playerEntity = (PlayerEntity)entity;
				mapState.update(playerEntity, stack);
			}

			if (selected) {
				this.update(world, entity, mapState);
			}
		}
	}

	@Override
	public void onCraft(ItemStack stack, World world, PlayerEntity player) {
		stack.setDamage(world.getIdCount("map"));
		String string = "map_" + stack.getDamage();
		MapState mapState = new MapState(string);
		world.setState(string, mapState);
		mapState.centerX = MathHelper.floor(player.x);
		mapState.centerZ = MathHelper.floor(player.z);
		mapState.scale = 3;
		mapState.dimension = (byte)world.dimension.id;
		mapState.markDirty();
	}

	@Environment(EnvType.SERVER)
	@Override
	public Packet getUpdatePacket(ItemStack stack, World world, PlayerEntity player) {
		byte[] bs = this.getSavedMapState(stack, world).getPlayerMarkerPacket(stack, world, player);
		return bs == null ? null : new MapUpdateS2CPacket((short)Item.MAP.id, (short)stack.getDamage(), bs);
	}
}
