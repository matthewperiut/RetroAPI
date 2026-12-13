package com.periut.retronetwork.debug;

import com.periut.retronetwork.NetConfig;
import com.periut.retronetwork.RetroNetwork;

import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerInteractBlockC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerInteractEntityC2SPacket;
import net.minecraft.network.packet.s2c.play.BlockUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityStatusS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.ItemEntitySpawnS2CPacket;

import java.time.Instant;

/**
 * "Packet Timing Log": one {@code [RNET]} line per stage of the packets that carry player actions and their
 * answers, with a wall-clock microsecond timestamp so a client log and a server log on the same machine can
 * be lined up. Stages:
 * <pre>
 *   IN  client input (logged by whoever performs the action)
 *   Q   queued       Connection.sendPacket
 *   W   written      into the connection's 5 KB buffer, writer thread
 *   F   flushed      bytes handed to the socket
 *   R   received     reader thread parsed it
 *   P   processed    applied on the main thread (tag says from where: tick / frame / between-ticks)
 * </pre>
 * Off by default; {@code -Dretronetwork.trace=true} forces it on.
 */
public final class NetTrace {

	private NetTrace() {}

	public static volatile boolean enabled;

	/** Client render frames so far; set by the client frame hook. */
	public static volatile long frame;

	/** Where a P stage is being applied from; main thread only. */
	public static String applySite = "tick";

	private static final boolean FORCED = Boolean.getBoolean("retronetwork.trace");

	public static void refresh() {
		enabled = FORCED || Boolean.TRUE.equals(NetConfig.DEBUG.timingLog);
	}

	public static boolean traced(Packet packet) {
		if (!enabled) return false;
		int id = packet.getRawId();
		if (id == 250) return pingKey(packet) != null;
		return id == 7 || id == 14 || id == 15 || id == 18 || id == 21 || id == 28 || id == 38 || id == 52 || id == 53;
	}

	public static long micros() {
		Instant now = Instant.now();
		return now.getEpochSecond() * 1_000_000L + now.getNano() / 1000;
	}

	/**
	 * The ping channels' payloads ({@code list_probe}/{@code list_echo}, {@code stats_ping}/{@code stats_pong}) all
	 * start with the sender's nanoTime stamp, so request and answer share a key: {@code <channel>#<stamp>}.
	 */
	public static String pingKey(Packet packet) {
		if (!(packet instanceof net.ornithemc.osl.networking.impl.access.CustomPayloadPacketAccess p)) return null;
		String path = p.osl$networking$getChannel().toString();
		if (!path.startsWith("retronetwork:") || !(path.endsWith("_probe") || path.endsWith("_echo") || path.endsWith("_ping") || path.endsWith("_pong"))) return null;
		byte[] d = p.osl$networking$getData();
		if (d == null || d.length < 8) return null;
		long stamp = 0;
		for (int i = 0; i < 8; i++) stamp = stamp << 8 | (d[i] & 0xFF);
		return path.substring(13) + "#" + stamp;
	}

	/** A ping handler ran (stage H): {@code channel} without namespace, {@code stamp} the payload's first long. */
	public static void handled(boolean serverSide, String channel, long stamp) {
		if (enabled) log("H", serverSide, "250 " + channel + "#" + stamp);
	}

	public static String key(Packet packet) {
		if (packet.getRawId() == 250) {
			String k = pingKey(packet);
			return k != null ? k : "-";
		}
		if (packet instanceof PlayerActionC2SPacket p) return "a" + p.action + "@" + p.x + "," + p.y + "," + p.z;
		if (packet instanceof BlockUpdateS2CPacket p) return "@" + p.x + "," + p.y + "," + p.z + "=" + p.blockRawId;
		if (packet instanceof ItemEntitySpawnS2CPacket p) return "e" + p.id;
		if (packet instanceof PlayerInteractEntityC2SPacket p) return "t" + p.entityId + (p.isLeftClick != 0 ? "hit" : "use");
		if (packet instanceof EntityStatusS2CPacket p) return "e" + p.id + "s" + p.status;
		if (packet instanceof EntityVelocityUpdateS2CPacket p) return "e" + p.id;
		if (packet instanceof PlayerInteractBlockC2SPacket p) return "@" + p.x + "," + p.y + "," + p.z;
		return "-";
	}

	/** {@code conn} tells connections apart in the log (a broadcast is queued once per player). */
	public static void stage(String stage, boolean serverSide, Packet packet, Object conn) {
		log(stage, serverSide, packet.getRawId() + " " + key(packet) + " c" + Integer.toHexString(System.identityHashCode(conn)));
	}

	public static void log(String stage, boolean serverSide, String what) {
		RetroNetwork.LOGGER.info("[RNET] {} {} {} {} f={} {} {}", micros(), serverSide ? "S" : "C", stage, what, frame,
			Thread.currentThread().getName().replace(' ', '_'), stage.equals("P") ? applySite : "");
	}
}
