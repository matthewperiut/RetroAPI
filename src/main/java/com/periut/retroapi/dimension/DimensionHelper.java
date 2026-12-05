package com.periut.retroapi.dimension;

import com.periut.retroapi.RetroAPI;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.dimension.PortalForcer;
import net.ornithemc.osl.core.api.util.NamespacedIdentifier;

/**
 * Moves a player between the overworld and a registered modded dimension: vanilla's hard-coded
 * overworld&lt;-&gt;nether teleport, generalised over a destination identifier, a coordinate scale and
 * a {@link PortalForcer}.
 *
 * <p>Environment-neutral: it references only common classes, and delegates the actual move to a
 * {@link DimensionTeleporter} registered per environment ({@code ClientTeleporter} /
 * {@code ServerTeleporter}), so neither side ever loads the other's classes.
 *
 * <p>Two teleporter slots rather than one because an integrated server runs BOTH entrypoints in one
 * JVM; a single field would let whichever ran last clobber the other and route server players
 * through the client back end (which casts to client-only classes) or vice versa.
 *
 * <p>Like vanilla, {@link #switchDimension} flips between the destination and the overworld: a player
 * already in the destination is sent back to the overworld.
 */
public final class DimensionHelper {
	private DimensionHelper() {}

	/** Set from {@code RetroAPIClient.initClient()}. May be null on a dedicated server. */
	private static DimensionTeleporter clientTeleporter;
	/** Set from {@code RetroAPIServer.initServer()}. May be null on a pure client. */
	private static DimensionTeleporter serverTeleporter;

	/** Registered once from {@code RetroAPIClient}. */
	public static void setClientTeleporter(DimensionTeleporter teleporter) {
		DimensionHelper.clientTeleporter = teleporter;
	}

	/** Registered once from {@code RetroAPIServer}. */
	public static void setServerTeleporter(DimensionTeleporter teleporter) {
		DimensionHelper.serverTeleporter = teleporter;
	}

	/**
	 * Back-compat shim for the old single-teleporter API: registers the teleporter for both sides,
	 * which in a single-sided context (the only place the old API was valid) behaves the same.
	 *
	 * @deprecated use {@link #setClientTeleporter} / {@link #setServerTeleporter} instead.
	 */
	@Deprecated
	public static void setTeleporter(DimensionTeleporter teleporter) {
		DimensionHelper.clientTeleporter = teleporter;
		DimensionHelper.serverTeleporter = teleporter;
	}

	/**
	 * Compared by NAME, never {@code instanceof ServerPlayerEntity}: that class is physically absent
	 * from a split client jar, and a class ref in this common class's constant pool risks
	 * {@code NoClassDefFoundError} there. A String literal bakes in no class ref.
	 */
	private static final String SERVER_PLAYER_CLASS_NAME = "net.minecraft.entity.player.ServerPlayerEntity";

	/**
	 * Picks the teleporter matching this player's side without loading any server-only class.
	 *
	 * <p>A non-remote world is server-authoritative, so prefer {@code serverTeleporter} when set;
	 * otherwise fall back to whichever teleporter exists, so a single-sided install never no-ops:
	 * <ul>
	 *   <li>Dedicated or integrated server: a {@code ServerPlayerEntity} in a non-remote world =&gt; server.</li>
	 *   <li>Vanilla single-player: only the client slot is set; the {@code ClientPlayerEntity}'s local
	 *       world is also non-remote, and the client fallback is what makes this case work.</li>
	 *   <li>Networked client: vanilla's {@code !isRemote} guard means the client redirect never fires.</li>
	 * </ul>
	 *
	 * <p>A real server player must NEVER run the client back end (it casts the game instance to
	 * {@code Minecraft} and mutates client state). If one arrives while no server teleporter is
	 * registered (e.g. an in-process server booted without OSL {@code server-init}), warn and return
	 * null so the transition no-ops.
	 */
	private static DimensionTeleporter selectTeleporter(PlayerEntity player) {
		boolean serverAuthoritative = (player.world != null) && !player.world.isRemote;
		if (serverAuthoritative && serverTeleporter != null) {
			return serverTeleporter;
		}
		if (serverAuthoritative && SERVER_PLAYER_CLASS_NAME.equals(player.getClass().getName())) {
			RetroAPI.LOGGER.warn(
				"switchDimension: a server player reached the dimension change but no serverTeleporter is "
				+ "registered (RetroAPIServer.initServer did not run in this JVM - e.g. an integrated "
				+ "MinecraftServer booted without firing OSL 'server-init'). Refusing to run the CLIENT "
				+ "teleporter for a server player; transition skipped.");
			return null;
		}
		return clientTeleporter != null ? clientTeleporter : serverTeleporter;
	}

	/**
	 * Move a player to an explicit dimension serial id - a vanilla one ({@code -1}/{@code 0}/{@code 1})
	 * or a registered modded one.
	 *
	 * <p>Unlike {@link #switchDimension}, which reproduces vanilla's portal behaviour of flipping
	 * between a destination and the overworld, this goes exactly where it is told. That is what a
	 * command needs: {@code /teleport ... minecraft:overworld} run from the overworld must stay put,
	 * not bounce to the nether.
	 */
	public static void switchToDimensionId(PlayerEntity player, int target, double scale, PortalForcer travelAgent) {
		if (player.dimensionId == target) {
			return;
		}
		DimensionTeleporter teleporter = selectTeleporter(player);
		if (teleporter == null) {
			RetroAPI.LOGGER.warn("switchToDimensionId: no DimensionTeleporter registered for this environment");
			return;
		}
		if (scale <= 0.0) scale = 1.0;
		// Same convention as switchDimension: leaving the overworld divides, returning to it multiplies.
		double coordFactor = (target == RetroDimensionRegistry.OVERWORLD_ID) ? scale : (1.0 / scale);
		teleporter.teleport(player, target, target, coordFactor, travelAgent);
	}

	public static void switchDimension(PlayerEntity player, NamespacedIdentifier destination, double scale, PortalForcer travelAgent) {
		DimensionRegistration reg = RetroDimensionRegistry.getByIdentifier(destination);
		if (reg == null) {
			RetroAPI.LOGGER.warn("switchDimension: no registered dimension {}", destination);
			return;
		}
		DimensionTeleporter teleporter = selectTeleporter(player);
		if (teleporter == null) {
			RetroAPI.LOGGER.warn("switchDimension: no DimensionTeleporter registered for this environment");
			return;
		}
		if (scale <= 0.0) scale = 1.0;
		int destId = reg.getSerialId();
		// Flip between the destination and the overworld (mirrors vanilla nether<->overworld).
		int target = (player.dimensionId == destId) ? RetroDimensionRegistry.OVERWORLD_ID : destId;
		boolean entering = (target == destId);
		// Vanilla scales nether coords by /8 entering, *8 leaving; scale==1 (the default) is identity.
		double coordFactor = entering ? (1.0 / scale) : scale;

		teleporter.teleport(player, target, destId, coordFactor, travelAgent);
	}
}
