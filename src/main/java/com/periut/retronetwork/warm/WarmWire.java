package com.periut.retronetwork.warm;

import com.periut.retronetwork.modsync.ModSyncNet;

import net.minecraft.block.entity.BlockEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtList;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

/** Entry encoding shared by both sides. An entry is one NBT compound: {@code N} size, {@code S} slots, {@code BE}. */
public final class WarmWire {

	private WarmWire() {}

	/** Item signature of an inventory: id, count and damage of every slot. */
	public static long itemSignature(Inventory inv) {
		long h = inv.size();
		for (int i = 0; i < inv.size(); i++) {
			ItemStack s = inv.getStack(i);
			h = h * 1_000_003L + (s == null ? 0 : (s.itemId * 31L + s.count) * 65_537L + s.getDamage());
		}
		return h;
	}

	/** The entry of a block entity inventory; {@code BE} only for classes with a predictor. */
	public static NbtCompound encode(BlockEntity be) {
		Inventory inv = (Inventory) be;
		NbtCompound root = new NbtCompound();
		root.putShort("N", (short) inv.size());
		NbtList slots = new NbtList();
		for (int i = 0; i < inv.size(); i++) {
			ItemStack s = inv.getStack(i);
			if (s == null) continue;
			NbtCompound t = new NbtCompound();
			t.putShort("Slot", (short) i);
			s.writeNbt(t);
			slots.add(t);
		}
		root.put("S", slots);
		if (RetroWarm.predictor(be.getClass()) != null) {
			NbtCompound full = new NbtCompound();
			be.writeNbt(full);
			root.put("BE", full);
		}
		return root;
	}

	public static byte[] toBytes(NbtCompound nbt) {
		ByteArrayOutputStream b = new ByteArrayOutputStream(256);
		try (DataOutputStream d = new DataOutputStream(b)) {
			NbtIo.write(nbt, d);
		} catch (IOException e) {
			throw new IllegalStateException(e);
		}
		return b.toByteArray();
	}

	public static NbtCompound fromBytes(byte[] bytes) throws IOException {
		return NbtIo.read(new DataInputStream(new ByteArrayInputStream(bytes)));
	}

	/** The slots of an entry, indexed, null for empty; length {@code N}. */
	public static ItemStack[] slots(NbtCompound entry) {
		ItemStack[] out = new ItemStack[Math.max(0, entry.getShort("N"))];
		NbtList list = entry.getList("S");
		for (int i = 0; i < list.size(); i++) {
			NbtCompound t = (NbtCompound) list.get(i);
			int slot = t.getShort("Slot");
			if (slot >= 0 && slot < out.length) out[slot] = new ItemStack(t);
		}
		return out;
	}

	// ---- packet framing ------------------------------------------------------------------------------------

	private static final Deflater DEFLATER = new Deflater(6);
	private static final byte[] BUF = new byte[8192];

	/** Flags byte + body, deflated when that is smaller. Server main thread. */
	public static byte[] frame(byte[] raw) {
		if (raw.length >= 128) {
			Deflater d = DEFLATER;
			d.reset();
			d.setInput(raw);
			d.finish();
			ByteArrayOutputStream out = new ByteArrayOutputStream(raw.length / 3 + 16);
			out.write(1);
			try (DataOutputStream o = new DataOutputStream(out)) {
				ModSyncNet.writeVarInt(o, raw.length);
				while (!d.finished()) {
					int n = d.deflate(BUF);
					o.write(BUF, 0, n);
				}
			} catch (IOException e) {
				throw new IllegalStateException(e);
			}
			if (out.size() < raw.length + 1) return out.toByteArray();
		}
		byte[] plain = new byte[raw.length + 1];
		System.arraycopy(raw, 0, plain, 1, raw.length);
		return plain;
	}

	/** Undoes {@link #frame}. */
	public static byte[] unframe(byte[] data) throws IOException {
		if (data.length == 0) return data;
		if ((data[0] & 1) == 0) {
			byte[] raw = new byte[data.length - 1];
			System.arraycopy(data, 1, raw, 0, raw.length);
			return raw;
		}
		DataInputStream in = new DataInputStream(new ByteArrayInputStream(data, 1, data.length - 1));
		int len = ModSyncNet.readVarInt(in);
		if (len < 0 || len > 1 << 22) throw new IOException("bad warm length " + len);
		int head = data.length - 1 - in.available();
		Inflater inf = new Inflater();
		try {
			inf.setInput(data, 1 + head, data.length - 1 - head);
			byte[] raw = new byte[len];
			int got = 0;
			while (got < len && !inf.finished()) {
				int n = inf.inflate(raw, got, len - got);
				if (n == 0 && (inf.needsInput() || inf.needsDictionary())) break;
				got += n;
			}
			if (got != len) throw new IOException("short warm payload");
			return raw;
		} catch (DataFormatException e) {
			throw new IOException(e);
		} finally {
			inf.end();
		}
	}
}
