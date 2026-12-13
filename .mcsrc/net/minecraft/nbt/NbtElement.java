package net.minecraft.nbt;

import java.io.DataInput;
import java.io.DataOutput;
import java.io.IOException;

public abstract class NbtElement {
	private String key = null;

	abstract void write(DataOutput output) throws IOException;

	abstract void read(DataInput input) throws IOException;

	public abstract byte getType();

	public String getKey() {
		return this.key == null ? "" : this.key;
	}

	public NbtElement setKey(String key) {
		this.key = key;
		return this;
	}

	public static NbtElement readTag(DataInput input) throws IOException {
		int i = input.readByte();
		if (i == 0) {
			return new NbtEnd();
		}

		NbtElement nbtElement = createTypeFromId((byte)i);
		nbtElement.key = input.readUTF();
		nbtElement.read(input);
		return nbtElement;
	}

	public static void writeTag(NbtElement element, DataOutput output) throws IOException {
		output.writeByte(element.getType());
		if (element.getType() != 0) {
			output.writeUTF(element.getKey());
			element.write(output);
		}
	}

	public static NbtElement createTypeFromId(byte id) {
		switch (id) {
			case 0:
				return new NbtEnd();
			case 1:
				return new NbtByte();
			case 2:
				return new NbtShort();
			case 3:
				return new NbtInt();
			case 4:
				return new NbtLong();
			case 5:
				return new NbtFloat();
			case 6:
				return new NbtDouble();
			case 7:
				return new NbtByteArray();
			case 8:
				return new NbtString();
			case 9:
				return new NbtList();
			case 10:
				return new NbtCompound();
			default:
				return null;
		}
	}

	public static String getTypeNameFromId(byte id) {
		switch (id) {
			case 0:
				return "TAG_End";
			case 1:
				return "TAG_Byte";
			case 2:
				return "TAG_Short";
			case 3:
				return "TAG_Int";
			case 4:
				return "TAG_Long";
			case 5:
				return "TAG_Float";
			case 6:
				return "TAG_Double";
			case 7:
				return "TAG_Byte_Array";
			case 8:
				return "TAG_String";
			case 9:
				return "TAG_List";
			case 10:
				return "TAG_Compound";
			default:
				return "UNKNOWN";
		}
	}
}
