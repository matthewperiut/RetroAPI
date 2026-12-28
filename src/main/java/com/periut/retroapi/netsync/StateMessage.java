package com.periut.retroapi.netsync;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

/** The wire form of synced state: named byte values, and the delta between two of them. Pure Java. */
public final class StateMessage {
	/** The entry holding the NBT from the class's own write method. */
	public static final String NBT = "n";
	/** Entity id of what this entity rides, of what rides it, and of its (vanilla) owner field; -1 for none. */
	public static final String VEHICLE = "@v", PASSENGER = "@p", OWNER = "@o";

	private StateMessage() {}

	public static byte[] write(Map<String, byte[]> entries) {
		try {
			ByteArrayOutputStream bytes = new ByteArrayOutputStream();
			DataOutputStream out = new DataOutputStream(bytes);
			out.writeInt(entries.size());
			for (Map.Entry<String, byte[]> e : entries.entrySet()) {
				out.writeUTF(e.getKey());
				out.writeInt(e.getValue().length);
				out.write(e.getValue());
			}
			return bytes.toByteArray();
		} catch (IOException e) {
			throw new IllegalStateException(e);
		}
	}

	public static Map<String, byte[]> read(byte[] data) throws IOException {
		DataInputStream in = new DataInputStream(new ByteArrayInputStream(data));
		int count = in.readInt();
		if (count < 0 || count > data.length) throw new IOException("bad entry count " + count);
		Map<String, byte[]> entries = new LinkedHashMap<>();
		for (int i = 0; i < count; i++) {
			String key = in.readUTF();
			int length = in.readInt();
			if (length < 0 || length > data.length) throw new IOException("bad entry length " + length);
			byte[] value = new byte[length];
			in.readFully(value);
			entries.put(key, value);
		}
		return entries;
	}

	/** The entries of {@code now} that {@code before} lacks or holds differently; all of them for a null before. */
	public static Map<String, byte[]> delta(Map<String, byte[]> before, Map<String, byte[]> now) {
		if (before == null) return now;
		Map<String, byte[]> changed = new LinkedHashMap<>();
		for (Map.Entry<String, byte[]> e : now.entrySet()) {
			if (!Arrays.equals(before.get(e.getKey()), e.getValue())) changed.put(e.getKey(), e.getValue());
		}
		return changed;
	}

	public static byte[] ofInt(int value) {
		return new byte[] {(byte) (value >>> 24), (byte) (value >>> 16), (byte) (value >>> 8), (byte) value};
	}

	public static int toInt(byte[] b) {
		return b.length < 4 ? -1 : (b[0] & 255) << 24 | (b[1] & 255) << 16 | (b[2] & 255) << 8 | b[3] & 255;
	}
}
