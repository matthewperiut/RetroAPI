package com.periut.retronetwork.warm.client;

import com.periut.retroapi.entrypoint.RetroClientModInitializer;
import com.periut.retroapi.event.client.ClientTick;
import com.periut.retronetwork.modsync.ModSyncNet;
import com.periut.retronetwork.warm.RetroWarm;
import com.periut.retronetwork.warm.WarmChannels;
import com.periut.retronetwork.warm.WarmConfig;
import com.periut.retronetwork.warm.WarmWire;

import net.minecraft.client.Minecraft;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.world.World;
import net.ornithemc.osl.networking.api.client.ClientPlayNetworking;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;

/** Client half of warm inventories: the hello, the cache, expiry and open-screen simulation. */
public final class WarmClient implements RetroClientModInitializer {

	static int tick;
	private static World lastWorld;
	private static boolean helloSent;
	private static int radius = 6;

	/** Totals since start, for tests. */
	public static long bytesReceived, entriesReceived, packetsReceived;

	@Override
	public void initRetroClient() {
		ClientPlayNetworking.registerLegacyListener(WarmChannels.WARM, (ctx, data) -> {
			final byte[] raw;
			try {
				raw = WarmWire.unframe(data);
			} catch (IOException e) {
				RetroWarm.LOGGER.warn("[RWARM] bad packet: " + e);
				return;
			}
			ctx.ensureOnMainThread();
			packetsReceived++;
			bytesReceived += data.length;
			apply(raw);
		});
		ClientTick.EVENT.register(WarmClient::onTick);
		if (com.periut.retronetwork.warm.debug.WarmBench.ACTIVE) ClientTick.EVENT.register(com.periut.retronetwork.warm.debug.WarmBench::tick);
	}

	public static int tickNow() {
		return tick;
	}

	private static void apply(byte[] raw) {
		if (!WarmConfig.on(WarmConfig.CLIENT.enabled)) return;
		try {
			DataInputStream in = new DataInputStream(new ByteArrayInputStream(raw));
			radius = in.readUnsignedByte();
			int n = ModSyncNet.readVarInt(in);
			for (int i = 0; i < n; i++) {
				int op = in.readUnsignedByte();
				int x = in.readInt(), y = in.readShort(), z = in.readInt();
				if (op == WarmChannels.OP_PUT) {
					int blockId = ModSyncNet.readVarInt(in);
					String gui = in.readUTF();
					byte[] bytes = new byte[ModSyncNet.readVarInt(in)];
					in.readFully(bytes);
					NbtCompound nbt = WarmWire.fromBytes(bytes);
					WarmCache.put(x, y, z, blockId, gui, nbt, tick);
					entriesReceived++;
				} else if (op == WarmChannels.OP_DROP) {
					WarmCache.drop(x, y, z);
				}
			}
		} catch (IOException | RuntimeException e) {
			RetroWarm.LOGGER.warn("[RWARM] could not read a warm packet: " + e);
		}
	}

	private static void onTick(Minecraft mc) {
		tick++;
		World w = mc.world;
		if (w != lastWorld) {
			lastWorld = w;
			WarmCache.clear();
			helloSent = false;
		}
		if (w == null || !w.isRemote) return;
		if (!helloSent && WarmConfig.on(WarmConfig.CLIENT.enabled) && ClientPlayNetworking.isPlayReady(WarmChannels.HELLO)) {
			helloSent = true;
			int keep = WarmConfig.val(WarmConfig.CLIENT.keepSeconds, 30);
			ClientPlayNetworking.send(WarmChannels.HELLO, buffer -> {
				buffer.writeVarInt(WarmChannels.VERSION);
				buffer.writeVarInt(keep);
			});
		}
		WarmCache.tick(mc.player, radius, WarmConfig.val(WarmConfig.CLIENT.keepSeconds, 30) * 20, tick);
		WarmOpen.tickOpen(mc);
	}
}
