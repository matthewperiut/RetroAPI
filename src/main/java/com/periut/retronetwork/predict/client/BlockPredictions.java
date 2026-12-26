package com.periut.retronetwork.predict.client;

import com.periut.retroapi.register.blockentity.BlockEntitySyncRequest;
import com.periut.retroapi.register.blockentity.RetroSyncedBlockEntity;
import com.periut.retroapi.storage.RetroBlockData;
import com.periut.retroapi.storage.RetroBlockDataType;
import com.periut.retronetwork.predict.PredictChannels;
import com.periut.retronetwork.predict.PredictConfig;
import com.periut.retronetwork.predict.RetroPredict;

import net.minecraft.block.entity.BlockEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.world.ClientWorld;
import net.minecraft.world.World;
import net.ornithemc.osl.networking.api.client.ClientPlayNetworking;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Predicted block positions: what was there, what the client shows, and the last thing the server said.
 *
 * <p>The server can speak about a position three ways, each tracked on its own:
 * <ul>
 * <li>a block write (BlockUpdate, ChunkDelta and chunk data all call {@code ClientWorld.clearBlockResets});</li>
 * <li>a synced block entity ({@code BlockEntitySyncCodec.decode});</li>
 * <li>a RetroBlockData value ({@code RetroBlockData.applySynced}).</li>
 * </ul>
 * The sweep, run after every packet drain and before any frame, records what the server wrote as a block and
 * puts the predicted block back, so a stale packet never shows. The ack then settles each part: whatever the
 * server sent wins, and every part the server sent nothing about goes back to the snapshot (block id and
 * meta, block entity NBT, RetroBlockData).
 */
public final class BlockPredictions {

	private BlockPredictions() {}

	/** Past this many ticks without an ack the client stops holding the position (vanilla resumes). */
	private static final int TIMEOUT = 70;

	static final class Pred {
		int seq, type, x, y, z;
		int prevId, prevMeta;
		NbtCompound prevBlockEntity;
		/** RetroBlockData keys and values stored here before the prediction (null: none). */
		Map<String, Integer> prevData;
		int predId, predMeta;
		boolean touched, dirty, beTouched, dataTouched;
		int serverId, serverMeta;
		int born;
	}

	private static final Map<Long, Pred> BY_POS = new HashMap<>();
	private static final Map<Integer, List<Pred>> BY_SEQ = new HashMap<>();
	/** True while this class writes the world itself, so its own writes are not taken for server ones. */
	private static boolean applying;
	/** Snapshot taken at the head of breakBlock, committed at its return. */
	private static Pred staged;

	private static long key(int x, int y, int z) {
		return ((long) x & 0x3FFFFFFL) << 38 | ((long) z & 0x3FFFFFFL) << 12 | (y & 0xFFFL);
	}

	static void clear() {
		BY_POS.clear();
		BY_SEQ.clear();
		staged = null;
	}

	/** Is anything at this position still waiting for the server? */
	public static boolean pending(int x, int y, int z) {
		return BY_POS.containsKey(key(x, y, z));
	}

	private static Pred snapshot(World world, int x, int y, int z) {
		Pred p = new Pred();
		p.x = x;
		p.y = y;
		p.z = z;
		p.prevId = world.getBlockId(x, y, z);
		p.prevMeta = world.getBlockMeta(x, y, z);
		BlockEntity be = world.getBlockEntity(x, y, z);
		if (be != null) {
			try {
				NbtCompound nbt = new NbtCompound();
				be.writeNbt(nbt);
				p.prevBlockEntity = nbt;
			} catch (RuntimeException ignored) {
				// A block entity that cannot write itself on the client is simply not restored.
			}
		}
		for (RetroBlockDataType type : RetroBlockData.types()) {
			if (RetroBlockData.has(world, x, y, z, type)) {
				if (p.prevData == null) p.prevData = new HashMap<>(2);
				p.prevData.put(type.getKey(), RetroBlockData.get(world, x, y, z, type));
			}
		}
		p.born = PredictClient.tick;
		return p;
	}

	private static void register(int seq, int type, List<Pred> preds) {
		for (Pred p : preds) {
			p.seq = seq;
			p.type = type;
			Pred old = BY_POS.put(key(p.x, p.y, p.z), p);
			if (old != null) {
				// A newer prediction for the same spot supersedes the older one; keep the oldest "before".
				p.prevId = old.prevId;
				p.prevMeta = old.prevMeta;
				p.prevBlockEntity = old.prevBlockEntity;
				p.prevData = old.prevData;
				List<Pred> list = BY_SEQ.get(old.seq);
				if (list != null) list.remove(old);
			}
		}
		BY_SEQ.put(seq, preds);
	}

	// ------------------------------------------------------------------ break

	/** Head of MultiplayerInteractionManager.breakBlock. */
	public static void beforeBreak(World world, int x, int y, int z) {
		staged = null;
		if (!(world instanceof ClientWorld) || !PredictConfig.on(PredictConfig.PREDICT.breaks) || !PredictClient.serverPredicts()) {
			return;
		}
		if (world.getBlockId(x, y, z) == 0) return;
		staged = snapshot(world, x, y, z);
	}

	/** Return of MultiplayerInteractionManager.breakBlock. */
	public static void afterBreak(World world, boolean result) {
		Pred p = staged;
		staged = null;
		if (p == null || !result) return;
		p.predId = world.getBlockId(p.x, p.y, p.z);
		p.predMeta = world.getBlockMeta(p.x, p.y, p.z);
		final int seq = PredictClient.nextSeq();
		List<Pred> list = new ArrayList<>(1);
		list.add(p);
		register(seq, PredictChannels.BREAK, list);
		ClientPlayNetworking.send(PredictChannels.PREDICT, buffer -> {
			buffer.writeVarInt(PredictChannels.BREAK);
			buffer.writeVarInt(seq);
			buffer.writeInt(p.x);
			buffer.writeInt(p.y);
			buffer.writeInt(p.z);
			buffer.writeVarInt(p.prevId);
		});
		RetroPredict.log("break seq=" + seq + " at " + p.x + "," + p.y + "," + p.z + " id=" + p.prevId);
	}

	// ------------------------------------------------------------------ generic use (RetroPrediction.predict)

	/** True when a mod action on this world would be predicted (RetroNetwork server, enabled). */
	static boolean canPredictUse(World world) {
		return world instanceof ClientWorld && PredictConfig.on(PredictConfig.PREDICT.modActions) && PredictClient.serverPredicts();
	}

	static boolean predictUse(World world, int[][] positions, Runnable action) {
		if (!canPredictUse(world)) {
			return false;
		}
		List<Pred> preds = new ArrayList<>(positions.length);
		for (int[] pos : positions) {
			preds.add(snapshot(world, pos[0], pos[1], pos[2]));
		}
		action.run();
		for (Pred p : preds) {
			p.predId = world.getBlockId(p.x, p.y, p.z);
			p.predMeta = world.getBlockMeta(p.x, p.y, p.z);
			// A block entity or block data change does not re-mesh the chunk by itself.
			world.setBlocksDirty(p.x, p.y, p.z, p.x, p.y, p.z);
		}
		final int seq = PredictClient.nextSeq();
		register(seq, PredictChannels.USE, preds);
		ClientPlayNetworking.send(PredictChannels.PREDICT, buffer -> {
			buffer.writeVarInt(PredictChannels.USE);
			buffer.writeVarInt(seq);
		});
		RetroPredict.log("use seq=" + seq + " positions=" + positions.length
			+ (positions.length > 0 ? " first=" + positions[0][0] + "," + positions[0][1] + "," + positions[0][2] : ""));
		return true;
	}

	// ------------------------------------------------------------------ server writes

	/** Head of ClientWorld.clearBlockResets: a server packet is writing this region. */
	public static void onServerWrite(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
		if (applying || BY_POS.isEmpty()) return;
		for (Pred p : BY_POS.values()) {
			if (p.x >= minX && p.y >= minY && p.z >= minZ && p.x <= maxX && p.y <= maxY && p.z <= maxZ) {
				p.touched = true;
				p.dirty = true;
			}
		}
	}

	/** Head of BlockEntitySyncCodec.decode on the client: the server sent this block entity's state. */
	public static void onBlockEntitySync(int x, int y, int z) {
		if (applying || BY_POS.isEmpty()) return;
		Pred p = BY_POS.get(key(x, y, z));
		if (p != null) p.beTouched = true;
	}

	/** Head of RetroBlockData.applySynced: the server sent a block data value for this position. */
	public static void onBlockDataSync(int x, int y, int z) {
		if (applying || BY_POS.isEmpty()) return;
		Pred p = BY_POS.get(key(x, y, z));
		if (p != null) p.dataTouched = true;
	}

	/** Head of a ClientWorld local write: the player changed a predicted spot again, so stop holding it. */
	public static void onLocalWrite(int x, int y, int z) {
		if (applying || BY_POS.isEmpty()) return;
		Pred p = BY_POS.remove(key(x, y, z));
		if (p != null) {
			List<Pred> list = BY_SEQ.get(p.seq);
			if (list != null) list.remove(p);
			RetroPredict.log("superseded seq=" + p.seq + " at " + x + "," + y + "," + z);
		}
	}

	/** Records what the server wrote to predicted spots and shows the prediction again. */
	static void sweep(ClientWorld world) {
		if (BY_POS.isEmpty()) return;
		for (Pred p : BY_POS.values()) {
			if (!p.dirty) continue;
			p.dirty = false;
			p.serverId = world.getBlockId(p.x, p.y, p.z);
			p.serverMeta = world.getBlockMeta(p.x, p.y, p.z);
			if (p.serverId != p.predId || p.serverMeta != p.predMeta) {
				write(world, p.x, p.y, p.z, p.predId, p.predMeta);
				RetroPredict.log("held seq=" + p.seq + " at " + p.x + "," + p.y + "," + p.z
					+ " (server sent " + p.serverId + ":" + p.serverMeta + ")");
			}
		}
	}

	// ------------------------------------------------------------------ settle

	static void onAck(ClientWorld world, int seq, boolean broken) {
		sweep(world);
		List<Pred> preds = BY_SEQ.remove(seq);
		if (preds == null) return;
		for (Pred p : preds) {
			BY_POS.remove(key(p.x, p.y, p.z), p);
			settle(world, p, broken, false);
		}
	}

	static void tickTimeouts(ClientWorld world) {
		if (BY_SEQ.isEmpty()) return;
		Iterator<Map.Entry<Integer, List<Pred>>> it = BY_SEQ.entrySet().iterator();
		while (it.hasNext()) {
			List<Pred> preds = it.next().getValue();
			if (preds.isEmpty()) {
				it.remove();
				continue;
			}
			if (PredictClient.tick - preds.get(0).born < TIMEOUT) continue;
			it.remove();
			for (Pred p : preds) {
				BY_POS.remove(key(p.x, p.y, p.z), p);
				settle(world, p, false, true);
			}
		}
	}

	private static void settle(ClientWorld world, Pred p, boolean broken, boolean timedOut) {
		int id, meta;
		String outcome;
		boolean anyServerWord = p.touched || p.beTouched || p.dataTouched;
		if (timedOut) {
			// No answer: show what the server last said, otherwise leave vanilla's BlockReset to decide.
			if (!p.touched) {
				RetroPredict.log("timeout seq=" + p.seq + " at " + p.x + "," + p.y + "," + p.z + " (vanilla reset resumes)");
				return;
			}
			id = p.serverId;
			meta = p.serverMeta;
			outcome = "timeout->server";
		} else if (p.type == PredictChannels.BREAK && broken) {
			// Confirmed. A server write equal to the old block is the stale "still there" resend.
			if (p.touched && (p.serverId != p.prevId || p.serverMeta != p.prevMeta)) {
				id = p.serverId;
				meta = p.serverMeta;
				outcome = "confirmed->server";
			} else {
				id = p.predId;
				meta = p.predMeta;
				outcome = "confirmed";
			}
		} else if (p.touched) {
			id = p.serverId;
			meta = p.serverMeta;
			outcome = id == p.predId && meta == p.predMeta ? "confirmed" : "rollback->server";
		} else {
			// The server wrote no block here: its block is still the one from before the prediction.
			id = p.prevId;
			meta = p.prevMeta;
			outcome = anyServerWord ? "confirmed(data)" : "rollback";
		}
		applying = true;
		try {
			boolean rewritten = false;
			if (world.getBlockId(p.x, p.y, p.z) != id || world.getBlockMeta(p.x, p.y, p.z) != meta) {
				rewritten = world.getBlockId(p.x, p.y, p.z) != id;
				world.setBlockWithMetaFromPacket(p.x, p.y, p.z, id, meta);
			}
			world.clearBlockResets(p.x, p.y, p.z, p.x, p.y, p.z);
			boolean restored = false;
			// Block entity: the server's sync wins. Without one, put the snapshot back when the old block is what
			// stays and either the server never wrote the block (no change happened there) or the block was just
			// re-created (a refused break) and lost its data.
			if (!timedOut && !p.beTouched && id == p.prevId && p.prevBlockEntity != null && (!p.touched || rewritten)) {
				BlockEntity be = world.getBlockEntity(p.x, p.y, p.z);
				if (be != null) {
					try {
						be.readNbt(p.prevBlockEntity);
						restored = true;
					} catch (RuntimeException ignored) {
					}
				}
			}
			// Put back, the block has a new block entity: a state the server sent meanwhile went with the last one, and
			// a synced one may keep what it shows out of its NBT (a crystal chest's items). Ask for it again.
			if (rewritten && world.getBlockEntity(p.x, p.y, p.z) instanceof RetroSyncedBlockEntity) {
				BlockEntitySyncRequest.request(p.x >> 4, p.z >> 4);
			}
			// Block data: the server's value wins; untouched values go back to the snapshot.
			if (!timedOut && !p.dataTouched && !(p.type == PredictChannels.BREAK && broken)) {
				restored |= restoreData(world, p);
			}
			if (restored) {
				world.setBlocksDirty(p.x, p.y, p.z, p.x, p.y, p.z);
				if ("confirmed(data)".equals(outcome)) outcome = "rollback(partial)";
			}
		} finally {
			applying = false;
		}
		RetroPredict.log(outcome + " seq=" + p.seq + " at " + p.x + "," + p.y + "," + p.z + " -> " + id + ":" + meta
			+ " after " + (PredictClient.tick - p.born) + "t"
			+ (p.beTouched ? " be" : "") + (p.dataTouched ? " data" : ""));
	}

	/** Puts the snapshot's RetroBlockData back. True when anything changed. */
	private static boolean restoreData(World world, Pred p) {
		boolean changed = false;
		for (RetroBlockDataType type : RetroBlockData.types()) {
			int want = p.prevData == null ? 0 : p.prevData.getOrDefault(type.getKey(), 0);
			if (RetroBlockData.get(world, p.x, p.y, p.z, type) != want) {
				RetroBlockData.set(world, p.x, p.y, p.z, type, want);
				changed = true;
			}
		}
		return changed;
	}

	private static void write(ClientWorld world, int x, int y, int z, int id, int meta) {
		applying = true;
		try {
			world.setBlockWithMetaFromPacket(x, y, z, id, meta);
		} finally {
			applying = false;
		}
	}
}
