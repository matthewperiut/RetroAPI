package net.minecraft.nbt;

import java.io.DataInput;
import java.io.DataOutput;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

public class NbtCompound extends NbtElement {
	private Map<String, NbtElement> entries = new HashMap<>();

	@Override
	void write(DataOutput output) {
		for (NbtElement nbtElement : this.entries.values()) {
			NbtElement.writeTag(nbtElement, output);
		}

		output.writeByte(0);
	}

	@Override
	void read(DataInput input) {
		this.entries.clear();

		NbtElement nbtElement;
		while ((nbtElement = NbtElement.readTag(input)).getType() != 0) {
			this.entries.put(nbtElement.getKey(), nbtElement);
		}
	}

	public Collection<NbtElement> values() {
		return this.entries.values();
	}

	@Override
	public byte getType() {
		return 10;
	}

	public void put(String key, NbtElement value) {
		this.entries.put(key, value.setKey(key));
	}

	public void putByte(String key, byte value) {
		this.entries.put(key, new NbtByte((byte)value).setKey(key));
	}

	public void putShort(String key, short value) {
		this.entries.put(key, new NbtShort((short)value).setKey(key));
	}

	public void putInt(String key, int value) {
		this.entries.put(key, new NbtInt(value).setKey(key));
	}

	public void putLong(String key, long value) {
		this.entries.put(key, new NbtLong(value).setKey(key));
	}

	public void putFloat(String key, float value) {
		this.entries.put(key, new NbtFloat(value).setKey(key));
	}

	public void putDouble(String key, double value) {
		this.entries.put(key, new NbtDouble(value).setKey(key));
	}

	public void putString(String key, String value) {
		this.entries.put(key, new NbtString(value).setKey(key));
	}

	public void putByteArray(String key, byte[] value) {
		this.entries.put(key, new NbtByteArray(value).setKey(key));
	}

	public void put(String key, NbtCompound value) {
		this.entries.put(key, value.setKey(key));
	}

	public void putBoolean(String key, boolean value) {
		this.putByte(key, (byte)(value ? 1 : 0));
	}

	public boolean contains(String key) {
		return this.entries.containsKey(key);
	}

	public byte getByte(String key) {
		return !this.entries.containsKey(key) ? 0 : ((NbtByte)this.entries.get(key)).value;
	}

	public short getShort(String key) {
		return !this.entries.containsKey(key) ? 0 : ((NbtShort)this.entries.get(key)).value;
	}

	public int getInt(String key) {
		return !this.entries.containsKey(key) ? 0 : ((NbtInt)this.entries.get(key)).value;
	}

	public long getLong(String key) {
		return !this.entries.containsKey(key) ? 0L : ((NbtLong)this.entries.get(key)).value;
	}

	public float getFloat(String key) {
		return !this.entries.containsKey(key) ? 0.0F : ((NbtFloat)this.entries.get(key)).value;
	}

	public double getDouble(String key) {
		return !this.entries.containsKey(key) ? 0.0 : ((NbtDouble)this.entries.get(key)).value;
	}

	public String getString(String key) {
		return !this.entries.containsKey(key) ? "" : ((NbtString)this.entries.get(key)).value;
	}

	public byte[] getByteArray(String key) {
		return !this.entries.containsKey(key) ? new byte[0] : ((NbtByteArray)this.entries.get(key)).value;
	}

	public NbtCompound getCompound(String key) {
		return !this.entries.containsKey(key) ? new NbtCompound() : (NbtCompound)this.entries.get(key);
	}

	public NbtList getList(String key) {
		return !this.entries.containsKey(key) ? new NbtList() : (NbtList)this.entries.get(key);
	}

	public boolean getBoolean(String key) {
		return this.getByte(key) != 0;
	}

	@Override
	public String toString() {
		return "" + this.entries.size() + " entries";
	}
}
