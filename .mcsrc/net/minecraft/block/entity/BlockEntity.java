package net.minecraft.block.entity;

import java.util.HashMap;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.packet.Packet;
import net.minecraft.world.World;
import net.ornithemc.osl.blockstates.impl.block.entity.BlockEntityExtensionImpl;

public class BlockEntity implements BlockEntityExtensionImpl {
	private static Map<String, Class<? extends BlockEntity>> idToClass = new HashMap<>();
	private static Map<Class<? extends BlockEntity>, String> classToId = new HashMap<>();
	public World world;
	public int x;
	public int y;
	public int z;
	protected boolean removed;

	private static void create(Class<? extends BlockEntity> blockEntityClass, String id) {
		if (classToId.containsKey(id)) {
			throw new IllegalArgumentException("Duplicate id: " + id);
		}

		idToClass.put(id, blockEntityClass);
		classToId.put(blockEntityClass, id);
	}

	public void readNbt(NbtCompound nbt) {
		this.x = nbt.getInt("x");
		this.y = nbt.getInt("y");
		this.z = nbt.getInt("z");
	}

	public void writeNbt(NbtCompound nbt) {
		String string = classToId.get(this.getClass());
		if (string == null) {
			throw new RuntimeException(this.getClass() + " is missing a mapping! This is a bug!");
		}

		nbt.putString("id", string);
		nbt.putInt("x", this.x);
		nbt.putInt("y", this.y);
		nbt.putInt("z", this.z);
	}

	public void tick() {
	}

	public static BlockEntity createFromNbt(NbtCompound nbt) {
		Object object1 = null;

		try {
			Class class = idToClass.get(nbt.getString("id"));
			if (class != null) {
				object1 = (BlockEntity)class.newInstance();
			}
		} catch (Exception exception) {
			exception.printStackTrace();
		}

		if (object1 != null) {
			((BlockEntity)object1).readNbt(nbt);
		} else {
			System.out.println("Skipping TileEntity with id " + nbt.getString("id"));
		}

		return (BlockEntity)object1;
	}

	public int getPushedBlockData() {
		return this.world.getBlockMeta(this.x, this.y, this.z);
	}

	public void markDirty() {
		if (this.world != null) {
			this.world.updateBlockEntity(this.x, this.y, this.z, this);
		}
	}

	@Environment(EnvType.CLIENT)
	public double distanceFrom(double x, double y, double z) {
		double d = this.x + 0.5 - x;
		double e = this.y + 0.5 - y;
		double f = this.z + 0.5 - z;
		return d * d + e * e + f * f;
	}

	@Environment(EnvType.CLIENT)
	public Block getBlock() {
		return Block.BLOCKS[this.world.getBlockId(this.x, this.y, this.z)];
	}

	@Environment(EnvType.SERVER)
	public Packet createUpdatePacket() {
		return null;
	}

	public boolean isRemoved() {
		return this.removed;
	}

	public void markRemoved() {
		this.removed = true;
	}

	public void cancelRemoval() {
		this.removed = false;
	}

	static {
		create(FurnaceBlockEntity.class, "Furnace");
		create(ChestBlockEntity.class, "Chest");
		create(JukeboxBlockEntity.class, "RecordPlayer");
		create(DispenserBlockEntity.class, "Trap");
		create(SignBlockEntity.class, "Sign");
		create(MobSpawnerBlockEntity.class, "MobSpawner");
		create(NoteBlockBlockEntity.class, "Music");
		create(PistonBlockEntity.class, "Piston");
	}
}
