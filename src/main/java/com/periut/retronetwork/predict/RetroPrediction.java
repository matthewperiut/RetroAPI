package com.periut.retronetwork.predict;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;

import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;

/**
 * Public prediction API for mods. Safe to call from common code on either side.
 *
 * <pre>{@code
 * // Code that runs on every side (singleplayer, server, client): the action always runs.
 * RetroPrediction.blocks(world, new int[][] {{x, y, z}}, () -> machine.setFacing(side));
 *
 * // The multiplayer client's branch of an action the server performs (if (!world.isRemote) ... else ...):
 * // runs and reconciles the action only when a RetroNetwork server will answer; otherwise does nothing.
 * if (!world.isRemote) machine.setFacing(side);
 * else RetroPrediction.predict(world, new int[][] {{x, y, z}}, () -> machine.setFacing(side));
 *
 * // In initRetro: correct this entity's position smoothly instead of snapping it to server updates.
 * RetroPrediction.smoothEntity(MyProjectile.class);
 * }</pre>
 *
 * <p>On a RetroNetwork server a prediction snapshots the listed positions first (block id, meta, block entity
 * NBT and RetroBlockData) and sends a barrier. When the server's answer arrives, each position keeps whatever
 * the server sent for it (block update, synced block entity, block data), and anything the server sent
 * nothing about goes back to the snapshot. The action must be deterministic world writes only: no RNG,
 * drops, inventory, energy or EMC changes, and no sound the server also sends to this player.
 *
 * <p>Mods that must also run without RetroNetwork (a standalone RetroAPI has no {@code com.periut.retronetwork})
 * reach these methods reflectively; every signature here is meant to stay stable for that.
 */
public final class RetroPrediction {

	private RetroPrediction() {}

	/** Set by the client entrypoint. */
	public interface ClientHook {
		/** Predicts and returns true, or does nothing and returns false. Never runs the action otherwise. */
		boolean predict(World world, int[][] positions, Runnable action);

		/** Opens a registered RetroAPI GUI now and adopts the server's window when it arrives. */
		boolean openScreen(PlayerEntity player, String guiId);
	}

	public static volatile ClientHook clientHook;

	/** Set by the client entrypoint: spawns a ghost (see {@link #ghost}). */
	public interface GhostHook {
		boolean ghost(Entity entity, double dy);
	}

	public static volatile GhostHook ghostHook;

	private static final Set<Class<? extends Entity>> SMOOTHED = new CopyOnWriteArraySet<>();

	/** Runs {@code action}; on a multiplayer client talking to a RetroNetwork server, as a reconciled prediction. */
	public static void blocks(World world, int[][] positions, Runnable action) {
		if (!predict(world, positions, action)) {
			action.run();
		}
	}

	/**
	 * For the multiplayer client's branch only: runs {@code action} as a prediction and returns true when the
	 * server speaks RetroNetwork and prediction is enabled. Otherwise it does nothing and returns false, so the
	 * client keeps vanilla behaviour (waits for the server).
	 */
	public static boolean predict(World world, int[][] positions, Runnable action) {
		ClientHook hook = clientHook;
		if (hook == null || world == null || !world.isRemote) {
			return false;
		}
		return hook.predict(world, positions, action);
	}

	/**
	 * Client: opens the RetroAPI GUI {@code guiId} (as registered with {@code RetroGuiRegistry}) at once, with
	 * the screen's client-side inventory stand-in, instead of waiting a round trip for the server's
	 * {@code open_gui}. The server still opens its own container; when its open arrives the local screen takes
	 * over the server's window id. Clicks wait until then. Call it only where the server will open exactly this
	 * GUI for this click. Returns false (nothing opened) when disabled, in singleplayer, or another screen is up.
	 */
	public static boolean openScreen(PlayerEntity player, String guiId) {
		ClientHook hook = clientHook;
		if (hook == null || player == null || player.world == null || !player.world.isRemote) {
			return false;
		}
		return hook.openScreen(player, guiId);
	}

	/**
	 * For the multiplayer client's branch of an item use that spawns an entity on the server
	 * ({@code if (!world.isRemote) world.spawnEntity(e); else RetroPrediction.ghost(e, dy);}): shows {@code entity}
	 * in the client world at once, as a client-only ghost, and hands it over to the server's entity of the same
	 * class (and owner) when that spawns. Build it with the constructor the server uses, in the client world.
	 * {@code dy} moves it to where the server's copy starts: a client player's {@code y} is at eye level and its
	 * {@code getEyeHeight()} is 0.12, a server player's are the feet and 1.62, so constructors that start at
	 * {@code y + getEyeHeight()} need {@code (minY + 1.62) - (y + getEyeHeight())}.
	 *
	 * <p>Call it only when the client can tell the use succeeds (ammo, charge, mode and cooldown as the server
	 * sees them): a ghost nobody claims flies on until it times out (40 ticks). The ghost runs its normal client
	 * tick, so the class must keep world changes (blocks, explosions, damage, drops) behind {@code !world.isRemote},
	 * as its client copy of the server's entity already must. Returns false, without spawning, when prediction is
	 * off, in singleplayer and on a server.
	 */
	public static boolean ghost(Entity entity, double dy) {
		GhostHook hook = ghostHook;
		if (hook == null || entity == null || entity.world == null || !entity.world.isRemote) {
			return false;
		}
		return hook.ghost(entity, dy);
	}

	/** Whether position smoothing is on (for mods smoothing their own client-simulated objects). */
	public static boolean smoothing() {
		return PredictConfig.on(PredictConfig.PREDICT.smoothEntities);
	}

	/**
	 * Entities of this class (and subclasses) glide to server position corrections instead of snapping,
	 * while their own client physics keeps running. Only for entities that do not override
	 * {@code setPositionAndAnglesAvoidEntities} themselves (living entities, minecarts and boats lerp already).
	 */
	public static void smoothEntity(Class<? extends Entity> type) {
		SMOOTHED.add(type);
	}

	public static boolean isSmoothed(Entity entity) {
		for (Class<? extends Entity> type : SMOOTHED) {
			if (type.isInstance(entity)) return true;
		}
		return false;
	}
}
