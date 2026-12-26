package com.periut.retroapi.network;

import java.util.Arrays;
import java.util.function.Supplier;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Whether the other end of the connection speaks RetroAPI's extended packet format.
 *
 * <p>RetroAPI widens several vanilla packets (block ids as shorts in the block/multi-block update
 * packets, an extended-blocks tail on the chunk packet, a component blob after every stack in the
 * inventory/slot/dropped-item packets). Beta packets carry no length, so a side that reads the wider
 * format from a peer that wrote the vanilla one drifts out of step with the stream, and the next
 * "packet id" is whatever byte it lands on ({@code Bad packet id 45}, an NBT NullPointerException,
 * or a silent hang on "Downloading terrain").
 *
 * <p>So each side announces itself during login, before any widened packet is sent:
 * <ul>
 * <li>a RetroAPI server adds the {@link #SERVER_MARKER} token to the username field of the login
 * packet it sends back (that field is empty in vanilla and unused by the client; ';'-separated
 * tokens, the same convention StationAPI uses there, so the two coexist);</li>
 * <li>a RetroAPI client ORs {@link #CLIENT_MASK} into the seed field of the login packet it sends
 * (unused by vanilla servers; StationAPI marks the same field with its own mask).</li>
 * </ul>
 * The client reads the vanilla format from any server without the marker, so it can join vanilla,
 * CraftBukkit and Poseidon servers. A RetroAPI server writes the extended format and turns away clients without
 * RetroAPI with a readable message instead of a corrupted stream, unless told otherwise ({@link #refuseVanilla}).
 */
public final class RetroWire {
	private RetroWire() {}

	/** Token a RetroAPI server puts in the login packet's username field. */
	public static final String SERVER_MARKER = "retroapi";

	/** Bits a RetroAPI client sets in the login packet's seed field. */
	public static final long CLIENT_MASK = 0x5265_7472_6F41_5049L; // "RetroAPI"

	/**
	 * Client side: whether the server we are connected to writes the extended format. Set when its
	 * login packet is read, which happens on the network thread before any later packet is read.
	 */
	private static volatile boolean serverExtended = true;

	/**
	 * Server side: set while a packet is written to a client that has no RetroAPI, so that the widened packets are
	 * written as vanilla writes them. Per thread, because one packet object is broadcast to every player.
	 */
	private static final ThreadLocal<Boolean> VANILLA_PEER = new ThreadLocal<>();

	private static volatile Supplier<String> vanillaRefusal = RetroWire::missingModMessage;

	/**
	 * Server side: decides about clients without RetroAPI, which are turned away by default. {@code refusal} gives the
	 * message for the player, or null to let them in, in which case every packet is written to them as vanilla
	 * writes it. Only for a server on which everything a client can meet fits that format: block ids below 256,
	 * nothing the original game does not have or the client does not bring itself.
	 */
	public static void refuseVanilla(Supplier<String> refusal) {
		vanillaRefusal = refusal;
	}

	public static String vanillaRefusal() {
		return vanillaRefusal.get();
	}

	public static boolean writingVanilla() {
		return VANILLA_PEER.get() != null;
	}

	public static void writingVanilla(boolean vanilla) {
		if (vanilla) VANILLA_PEER.set(true);
		else VANILLA_PEER.remove();
	}

	/** True when packet reads should expect RetroAPI's extended format. */
	public static boolean serverExtended() {
		return serverExtended;
	}

	public static void setServerExtended(boolean extended) {
		serverExtended = extended;
	}

	/** Whether a server login packet's username field carries {@link #SERVER_MARKER}. */
	public static boolean hasServerMarker(String username) {
		if (username == null || username.isEmpty()) return false;
		for (String token : username.split(";")) {
			if (SERVER_MARKER.equals(token)) return true;
		}
		return false;
	}

	/** Appends the marker to the server login packet's username field. */
	public static String withServerMarker(String username) {
		String base = username == null ? "" : username;
		if (hasServerMarker(base)) return base;
		if (!base.isEmpty() && !base.endsWith(";")) base += ";";
		return base + SERVER_MARKER + ";";
	}

	/** Whether a client login packet's seed field carries {@link #CLIENT_MASK}. */
	public static boolean hasClientMarker(long seed) {
		return (seed & CLIENT_MASK) == CLIENT_MASK;
	}

	/** Kick message for a client without RetroAPI. Kept under the 100-char disconnect limit. */
	public static String missingModMessage() {
		String version = FabricLoader.getInstance().getModContainer("retroapi")
			.map(mod -> mod.getMetadata().getVersion().getFriendlyString()).orElse("?");
		return "This server needs RetroAPI " + version + " (and its mods) installed on your client.";
	}

	/**
	 * A kick reason as the original client can show it: it reads at most 100 characters (a longer one ends in an error
	 * about string lengths) and draws one line. A first line and then one name per line becomes one sentence; names
	 * that do not fit are counted.
	 */
	public static String vanillaReason(String reason) {
		String[] lines = reason.split("\n");
		for (int kept = lines.length - 1; kept > 0; kept--) {
			int left = lines.length - 1 - kept;
			String text = lines[0] + " " + String.join(", ", Arrays.copyOfRange(lines, 1, kept + 1))
				+ (left == 0 ? "" : " and " + left + " more");
			if (text.length() <= 100) return text;
		}
		String text = String.join(" ", lines);
		return text.length() <= 100 ? text : text.substring(0, 97) + "...";
	}

	/** True for names most beta servers accept (Poseidon/CraftBukkit check this on login). */
	public static boolean isConventionalUsername(String name) {
		return name != null && name.matches("[A-Za-z0-9_]{1,16}");
	}
}
