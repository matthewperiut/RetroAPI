package net.minecraft.nbt;

import java.io.DataInput;
import java.io.DataInputStream;
import java.io.DataOutput;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

public class NbtIo {
	public static NbtCompound readCompressed(InputStream stream) throws IOException {
		DataInputStream dataInputStream = new DataInputStream(new GZIPInputStream(stream));

		try {
			return read(dataInputStream);
		} finally {
			dataInputStream.close();
		}
	}

	public static void writeCompressed(NbtCompound nbt, OutputStream stream) throws IOException {
		DataOutputStream dataOutputStream = new DataOutputStream(new GZIPOutputStream(stream));

		try {
			write(nbt, dataOutputStream);
		} finally {
			dataOutputStream.close();
		}
	}

	public static NbtCompound read(DataInput stream) throws IOException {
		NbtElement nbtElement = NbtElement.readTag(stream);
		if (nbtElement instanceof NbtCompound) {
			return (NbtCompound)nbtElement;
		} else {
			throw new IOException("Root tag must be a named compound tag");
		}
	}

	public static void write(NbtCompound nbt, DataOutput output) throws IOException {
		NbtElement.writeTag(nbt, output);
	}
}
