package net.minecraft.item.map;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.world.PersistentState;
import net.minecraft.world.World;

public class MapState extends PersistentState {
	public int centerX;
	public int centerZ;
	public byte dimension;
	public byte scale;
	public byte[] colors = new byte[16384];
	public int inventoryTicks;
	public List<MapState.PlayerUpdateTracker> updateTrackers = new ArrayList<>();
	private Map<PlayerEntity, MapState.PlayerUpdateTracker> updateTrackersByPlayer = new HashMap<>();
	public List<MapState.MapIcon> icons = new ArrayList<>();

	public MapState(String string) {
		super(string);
	}

	@Override
	public void readNbt(NbtCompound nbt) {
		this.dimension = nbt.getByte("dimension");
		this.centerX = nbt.getInt("xCenter");
		this.centerZ = nbt.getInt("zCenter");
		this.scale = nbt.getByte("scale");
		if (this.scale < 0) {
			this.scale = 0;
		}

		if (this.scale > 4) {
			this.scale = 4;
		}

		int i = nbt.getShort("width");
		int j = nbt.getShort("height");
		if (i == 128 && j == 128) {
			this.colors = nbt.getByteArray("colors");
		} else {
			byte[] bs = nbt.getByteArray("colors");
			this.colors = new byte[16384];
			int k = (128 - i) / 2;
			int l = (128 - j) / 2;

			for (int m = 0; m < j; m++) {
				int n = m + l;
				if (n >= 0 || n < 128) {
					for (int o = 0; o < i; o++) {
						int p = o + k;
						if (p >= 0 || p < 128) {
							this.colors[p + n * 128] = bs[o + m * i];
						}
					}
				}
			}
		}
	}

	@Override
	public void writeNbt(NbtCompound nbt) {
		nbt.putByte("dimension", this.dimension);
		nbt.putInt("xCenter", this.centerX);
		nbt.putInt("zCenter", this.centerZ);
		nbt.putByte("scale", this.scale);
		nbt.putShort("width", (short)128);
		nbt.putShort("height", (short)128);
		nbt.putByteArray("colors", this.colors);
	}

	public void update(PlayerEntity player, ItemStack stack) {
		if (!this.updateTrackersByPlayer.containsKey(player)) {
			MapState.PlayerUpdateTracker playerUpdateTracker3 = new MapState.PlayerUpdateTracker(player);
			this.updateTrackersByPlayer.put(player, playerUpdateTracker3);
			this.updateTrackers.add(playerUpdateTracker3);
		}

		this.icons.clear();

		for (int i = 0; i < this.updateTrackers.size(); i++) {
			MapState.PlayerUpdateTracker playerUpdateTracker5 = this.updateTrackers.get(i);
			if (!playerUpdateTracker5.player.dead && playerUpdateTracker5.player.inventory.contains(stack)) {
				float f = (float)(playerUpdateTracker5.player.x - this.centerX) / (1 << this.scale);
				float g = (float)(playerUpdateTracker5.player.z - this.centerZ) / (1 << this.scale);
				int j = 64;
				int k = 64;
				if (f >= -j && g >= -k && f <= j && g <= k) {
					int l = 0;
					int m = (byte)(f * 2.0F + 0.5);
					int n = (byte)(g * 2.0F + 0.5);
					int o = (byte)(player.yaw * 16.0F / 360.0F + 0.5);
					if (this.dimension < 0) {
						int p = this.inventoryTicks / 10;
						o = (byte)(p * p * 34187121 + p * 121 >> 15 & 15);
					}

					if (playerUpdateTracker5.player.dimensionId == this.dimension) {
						this.icons.add(new MapState.MapIcon((byte)l, (byte)m, (byte)n, (byte)o));
					}
				}
			} else {
				this.updateTrackersByPlayer.remove(playerUpdateTracker5.player);
				this.updateTrackers.remove(playerUpdateTracker5);
			}
		}
	}

	@Environment(EnvType.SERVER)
	public byte[] getPlayerMarkerPacket(ItemStack stack, World world, PlayerEntity player) {
		MapState.PlayerUpdateTracker playerUpdateTracker = this.updateTrackersByPlayer.get(player);
		return playerUpdateTracker == null ? null : playerUpdateTracker.getUpdateData(stack);
	}

	public void markDirty(int x, int startZ, int endZ) {
		super.markDirty();

		for (int i = 0; i < this.updateTrackers.size(); i++) {
			MapState.PlayerUpdateTracker playerUpdateTracker = this.updateTrackers.get(i);
			if (playerUpdateTracker.startZ[x] < 0 || playerUpdateTracker.startZ[x] > startZ) {
				playerUpdateTracker.startZ[x] = startZ;
			}

			if (playerUpdateTracker.endZ[x] < 0 || playerUpdateTracker.endZ[x] < endZ) {
				playerUpdateTracker.endZ[x] = endZ;
			}
		}
	}

	@Environment(EnvType.CLIENT)
	public void readUpdateData(byte[] updateData) {
		if (updateData[0] == 0) {
			int i = updateData[1] & 255;
			int k = updateData[2] & 255;

			for (int m = 0; m < updateData.length - 3; m++) {
				this.colors[(m + k) * 128 + i] = updateData[m + 3];
			}

			this.markDirty();
		} else if (updateData[0] == 1) {
			this.icons.clear();

			for (int j = 0; j < (updateData.length - 1) / 3; j++) {
				int l = (byte)(updateData[j * 3 + 1] % 16);
				int n = updateData[j * 3 + 2];
				int o = updateData[j * 3 + 3];
				int p = (byte)(updateData[j * 3 + 1] / 16);
				this.icons.add(new MapState.MapIcon((byte)l, (byte)n, (byte)o, (byte)p));
			}
		}
	}

	public class MapIcon {
		public byte type;
		public byte x;
		public byte z;
		public byte rotation;

		public MapIcon(byte type, byte x, byte z, byte rotation) {
			this.type = (byte)type;
			this.x = (byte)x;
			this.z = (byte)z;
			this.rotation = (byte)rotation;
		}
	}

	public class PlayerUpdateTracker {
		public final PlayerEntity player;
		public int[] startZ = new int[128];
		public int[] endZ = new int[128];
		private int nextDirtyPixel = 0;
		private int colorsUpdateInterval = 0;
		@Environment(EnvType.SERVER)
		private byte[] iconsData;

		public PlayerUpdateTracker(PlayerEntity player) {
			this.player = player;

			for (int i = 0; i < this.startZ.length; i++) {
				this.startZ[i] = 0;
				this.endZ[i] = 127;
			}
		}

		@Environment(EnvType.SERVER)
		public byte[] getUpdateData(ItemStack stack) {
			if (--this.colorsUpdateInterval < 0) {
				this.colorsUpdateInterval = 4;
				byte[] bs = new byte[MapState.this.icons.size() * 3 + 1];
				bs[0] = 1;

				for (int j = 0; j < MapState.this.icons.size(); j++) {
					MapState.MapIcon mapIcon = MapState.this.icons.get(j);
					bs[j * 3 + 1] = (byte)(mapIcon.type + (mapIcon.rotation & 15) * 16);
					bs[j * 3 + 2] = mapIcon.x;
					bs[j * 3 + 3] = mapIcon.z;
				}

				int var9 = true;
				if (this.iconsData != null && this.iconsData.length == bs.length) {
					for (int l = 0; l < bs.length; l++) {
						if (bs[l] != this.iconsData[l]) {
							var9 = false;
							break;
						}
					}
				} else {
					var9 = false;
				}

				if (!var9) {
					this.iconsData = bs;
					return bs;
				}
			}

			for (int i = 0; i < 10; i++) {
				int k = this.nextDirtyPixel * 11 % 128;
				this.nextDirtyPixel++;
				if (this.startZ[k] >= 0) {
					int m = this.endZ[k] - this.startZ[k] + 1;
					int n = this.startZ[k];
					byte[] cs = new byte[m + 3];
					cs[0] = 0;
					cs[1] = (byte)k;
					cs[2] = (byte)n;

					for (int o = 0; o < cs.length - 3; o++) {
						cs[o + 3] = MapState.this.colors[(o + n) * 128 + k];
					}

					this.endZ[k] = -1;
					this.startZ[k] = -1;
					return cs;
				}
			}

			return null;
		}
	}
}
