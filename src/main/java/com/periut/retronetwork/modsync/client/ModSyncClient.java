package com.periut.retronetwork.modsync.client;

import com.periut.retroapi.entrypoint.RetroClientModInitializer;
import com.periut.retroapi.register.blockentity.BlockEntitySyncCodec;
import com.periut.retroapi.register.blockentity.BlockEntitySyncHooks;
import com.periut.retroapi.register.blockentity.BlockEntitySyncRequest;
import com.periut.retroapi.register.blockentity.PendingBlockEntitySync;
import com.periut.retroapi.register.blockentity.RetroSyncedBlockEntity;
import com.periut.retronetwork.modsync.ModSyncNet;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.world.World;
import net.ornithemc.osl.networking.api.client.ClientPlayNetworking;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.zip.DataFormatException;
import java.util.zip.Inflater;

/**
 * Client half of {@link ModSyncNet#BATCH}: applies a tick's block entity states. A changed-tags record is
 * merged onto the NBT this block entity was last given (every received state is remembered through
 * {@link BlockEntitySyncHooks#decoded}); without one (a block entity the client re-created) it asks the
 * server for the chunk's states again, as RetroAPI does for a chunk that arrived without them.
 */
public final class ModSyncClient implements RetroClientModInitializer {

	/** Main thread only. */
	private static final Map<BlockEntity, NbtCompound> LAST = new WeakHashMap<>();

	@Override
	public void initRetroClient() {
		BlockEntitySyncHooks.decoded = LAST::put;
		ClientPlayNetworking.registerLegacyListener(ModSyncNet.BATCH, (ctx, data) -> {
			ctx.ensureOnMainThread();
			World world = ctx.minecraft().world;
			if (world != null) {
				apply(world, data);
			}
		});
		ClientPlayNetworking.registerLegacyListener(ModSyncNet.BATCH_Z, (ctx, data) -> {
			ctx.ensureOnMainThread();
			World world = ctx.minecraft().world;
			if (world != null) {
				apply(world, inflate(data));
			}
		});
	}

	private static final Inflater INFLATER = new Inflater();

	/** Undoes {@code BlockEntitySyncQueue.deflate}. Main thread only. */
	static byte[] inflate(byte[] data) throws IOException {
		DataInputStream in = new DataInputStream(new ByteArrayInputStream(data));
		int len = ModSyncNet.readVarInt(in);
		if (len < 0 || len > 1 << 20) {
			throw new IOException("bad batch length " + len);
		}
		int off = data.length - in.available();
		byte[] raw = new byte[len];
		Inflater inf = INFLATER;
		inf.reset();
		inf.setInput(data, off, data.length - off);
		try {
			int n = 0;
			while (n < len) {
				int k = inf.inflate(raw, n, len - n);
				if (k == 0 && (inf.finished() || inf.needsInput() || inf.needsDictionary())) {
					break;
				}
				n += k;
			}
			if (n != len) {
				throw new IOException("short batch " + n + "/" + len);
			}
		} catch (DataFormatException e) {
			throw new IOException(e);
		}
		return raw;
	}

	static void apply(World world, byte[] data) throws IOException {
		DataInputStream in = new DataInputStream(new ByteArrayInputStream(data));
		int n = ModSyncNet.readVarInt(in);
		Set<Long> resync = null;
		for (int i = 0; i < n; i++) {
			int x = in.readInt();
			int y = in.readShort();
			int z = in.readInt();
			BlockEntity be = world.getBlockEntity(x, y, z);
			if (in.readByte() == 0) {
				byte[] full = new byte[ModSyncNet.readVarInt(in)];
				in.readFully(full);
				if (be == null) {
					PendingBlockEntitySync.stash(x, y, z, full); // the chunk has not landed yet
				} else {
					BlockEntitySyncCodec.decode(be, full);
					world.setBlocksDirty(x, y, z, x, y, z);
				}
				continue;
			}
			int changed = ModSyncNet.readVarInt(in);
			NbtElement[] tags = new NbtElement[changed];
			for (int k = 0; k < changed; k++) {
				tags[k] = NbtElement.readTag(in);
			}
			int removedCount = ModSyncNet.readVarInt(in);
			Set<String> removed = new HashSet<>();
			for (int k = 0; k < removedCount; k++) {
				removed.add(in.readUTF());
			}
			NbtCompound base = be == null ? null : LAST.get(be);
			if (!(be instanceof RetroSyncedBlockEntity synced) || base == null) {
				if (resync == null) {
					resync = new HashSet<>();
				}
				if (resync.add((long) (x >> 4) << 32 | (z >> 4) & 0xFFFFFFFFL)) {
					BlockEntitySyncRequest.request(x >> 4, z >> 4);
				}
				continue;
			}
			// A fresh compound: the old one may be held by whoever read it.
			NbtCompound merged = new NbtCompound();
			for (NbtElement e : base.values()) {
				if (!removed.contains(e.getKey())) {
					merged.put(e.getKey(), e);
				}
			}
			for (NbtElement e : tags) {
				merged.put(e.getKey(), e);
			}
			synced.readSyncNbt(merged);
			synced.onSynced();
			LAST.put(be, merged);
			world.setBlocksDirty(x, y, z, x, y, z);
		}
	}
}
