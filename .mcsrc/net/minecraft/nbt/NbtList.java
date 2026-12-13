package net.minecraft.nbt;

import java.io.DataInput;
import java.io.DataOutput;
import java.util.ArrayList;
import java.util.List;

public class NbtList extends NbtElement {
	private List<NbtElement> value = new ArrayList<>();
	private byte type;

	@Override
	void write(DataOutput output) {
		if (this.value.size() > 0) {
			this.type = this.value.get(0).getType();
		} else {
			this.type = 1;
		}

		output.writeByte(this.type);
		output.writeInt(this.value.size());

		for (int i = 0; i < this.value.size(); i++) {
			this.value.get(i).write(output);
		}
	}

	@Override
	void read(DataInput input) {
		this.type = input.readByte();
		int i = input.readInt();
		this.value = new ArrayList<>();

		for (int j = 0; j < i; j++) {
			NbtElement nbtElement = NbtElement.createTypeFromId(this.type);
			nbtElement.read(input);
			this.value.add(nbtElement);
		}
	}

	@Override
	public byte getType() {
		return 9;
	}

	@Override
	public String toString() {
		return "" + this.value.size() + " entries of type " + NbtElement.getTypeNameFromId(this.type);
	}

	public void add(NbtElement element) {
		this.type = element.getType();
		this.value.add(element);
	}

	public NbtElement get(int index) {
		return this.value.get(index);
	}

	public int size() {
		return this.value.size();
	}
}
