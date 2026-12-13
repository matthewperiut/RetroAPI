package net.minecraft.entity.data;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.Packet;
import net.minecraft.util.math.Vec3i;

public class DataTracker {
	private static final HashMap<Class<?>, Integer> DATA_TYPES = new HashMap<>();
	private final Map<Integer, DataTrackerEntry> entries = new HashMap<>();
	private boolean dirty;

	public void startTracking(int key, Object value) {
		Integer integer = DATA_TYPES.get(value.getClass());
		if (integer == null) {
			throw new IllegalArgumentException("Unknown data type: " + value.getClass());
		}

		if (key > 31) {
			throw new IllegalArgumentException("Data value id is too big with " + key + "! (Max is " + 31 + ")");
		}

		if (this.entries.containsKey(key)) {
			throw new IllegalArgumentException("Duplicate id value for " + key + "!");
		}

		DataTrackerEntry dataTrackerEntry = new DataTrackerEntry(integer, key, value);
		this.entries.put(key, dataTrackerEntry);
	}

	public byte getByte(int id) {
		return (Byte)this.entries.get(id).get();
	}

	public int getInt(int id) {
		return (Integer)this.entries.get(id).get();
	}

	public String getString(int id) {
		return (String)this.entries.get(id).get();
	}

	public void set(int id, Object object) {
		DataTrackerEntry dataTrackerEntry = this.entries.get(id);
		if (!object.equals(dataTrackerEntry.get())) {
			dataTrackerEntry.set(object);
			dataTrackerEntry.setDirty(true);
			this.dirty = true;
		}
	}

	@Environment(EnvType.SERVER)
	public boolean isDirty() {
		return this.dirty;
	}

	public static void writeEntries(List<DataTrackerEntry> entries, DataOutputStream output) throws IOException {
		if (entries != null) {
			for (DataTrackerEntry dataTrackerEntry : entries) {
				writeEntry(output, dataTrackerEntry);
			}
		}

		output.writeByte(127);
	}

	@Environment(EnvType.SERVER)
	public ArrayList<DataTrackerEntry> getDirtyEntries() {
		Object object = null;
		if (this.dirty) {
			for (DataTrackerEntry dataTrackerEntry : this.entries.values()) {
				if (dataTrackerEntry.isDirty()) {
					dataTrackerEntry.setDirty(false);
					if (object == null) {
						object = new ArrayList();
					}

					object.add(dataTrackerEntry);
				}
			}
		}

		this.dirty = false;
		return (ArrayList<DataTrackerEntry>)object;
	}

	public void writeAllEntries(DataOutputStream output) throws IOException {
		for (DataTrackerEntry dataTrackerEntry : this.entries.values()) {
			writeEntry(output, dataTrackerEntry);
		}

		output.writeByte(127);
	}

	private static void writeEntry(DataOutputStream output, DataTrackerEntry entry) throws IOException {
		int i = (entry.getDataTypeId() << 5 | entry.getId() & 31) & 0xFF;
		output.writeByte(i);
		switch (entry.getDataTypeId()) {
			case 0:
				output.writeByte((Byte)entry.get());
				break;
			case 1:
				output.writeShort((Short)entry.get());
				break;
			case 2:
				output.writeInt((Integer)entry.get());
				break;
			case 3:
				output.writeFloat((Float)entry.get());
				break;
			case 4:
				Packet.writeString((String)entry.get(), output);
				break;
			case 5:
				ItemStack itemStack = (ItemStack)entry.get();
				output.writeShort(itemStack.getItem().id);
				output.writeByte(itemStack.count);
				output.writeShort(itemStack.getDamage());
				break;
			case 6:
				Vec3i vec3i = (Vec3i)entry.get();
				output.writeInt(vec3i.x);
				output.writeInt(vec3i.y);
				output.writeInt(vec3i.z);
		}
	}

	public static List<DataTrackerEntry> readEntries(DataInputStream input) throws IOException {
		Object object1 = null;

		for (int i = input.readByte(); i != 127; i = input.readByte()) {
			if (object1 == null) {
				object1 = new ArrayList();
			}

			int j = (i & 224) >> 5;
			int k = i & 31;
			Object object6 = null;
			switch (j) {
				case 0:
					object6 = new DataTrackerEntry(j, k, input.readByte());
					break;
				case 1:
					object6 = new DataTrackerEntry(j, k, input.readShort());
					break;
				case 2:
					object6 = new DataTrackerEntry(j, k, input.readInt());
					break;
				case 3:
					object6 = new DataTrackerEntry(j, k, input.readFloat());
					break;
				case 4:
					object6 = new DataTrackerEntry(j, k, Packet.readString(input, 64));
					break;
				case 5:
					int l = input.readShort();
					int n = input.readByte();
					int p = input.readShort();
					object6 = new DataTrackerEntry(j, k, new ItemStack(l, n, p));
					break;
				case 6:
					int m = input.readInt();
					int o = input.readInt();
					int q = input.readInt();
					object6 = new DataTrackerEntry(j, k, new Vec3i(m, o, q));
			}

			object1.add(object6);
		}

		return (List<DataTrackerEntry>)object1;
	}

	@Environment(EnvType.CLIENT)
	public void writeUpdatedEntries(List<DataTrackerEntry> entries) {
		for (DataTrackerEntry dataTrackerEntry3 : entries) {
			DataTrackerEntry dataTrackerEntry4 = this.entries.get(dataTrackerEntry3.getId());
			if (dataTrackerEntry4 != null) {
				dataTrackerEntry4.set(dataTrackerEntry3.get());
			}
		}
	}

	static {
		DATA_TYPES.put(Byte.class, 0);
		DATA_TYPES.put(Short.class, 1);
		DATA_TYPES.put(Integer.class, 2);
		DATA_TYPES.put(Float.class, 3);
		DATA_TYPES.put(String.class, 4);
		DATA_TYPES.put(ItemStack.class, 5);
		DATA_TYPES.put(Vec3i.class, 6);
	}
}
