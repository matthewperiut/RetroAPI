package com.periut.retronetwork.predict.client;

import com.periut.retroapi.entity.client.EntitySpawnClient;
import com.periut.retroapi.entity.spawn.RetroHasOwner;
import com.periut.retroapi.minecart.RetroMinecart;
import com.periut.retronetwork.predict.PredictConfig;
import com.periut.retronetwork.predict.RetroPredict;
import com.periut.retronetwork.predict.RetroPrediction;
import com.periut.retronetwork.predict.debug.PredictBench;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.entity.projectile.FishingBobberEntity;
import net.minecraft.entity.projectile.thrown.EggEntity;
import net.minecraft.entity.projectile.thrown.SnowballEntity;
import net.minecraft.entity.vehicle.BoatEntity;
import net.minecraft.entity.vehicle.MinecartEntity;
import net.minecraft.world.ClientWorld;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Projectiles and vehicles the local player creates: shown at once as a client-only ghost, then handed over to
 * the server's entity when its spawn packet arrives, the same way {@link DropPredictions} does for dropped items.
 *
 * <p>Vanilla: arrow, snowball, egg, fishing bobber, minecart and boat (mixins on their items). Mods: any entity a
 * mod passes to {@link RetroPrediction#ghost} (IC2 mining laser, EE2 essences and rings, Balkon's weapons) and
 * RetroAPI minecarts placed by a {@code RetroMinecartItem} (Railcraft); those arrive through RetroAPI's own spawn
 * packet ({@link EntitySpawnClient#spawnListener}) and are matched by class instead of vanilla spawn type.
 *
 * <p>Matching needs no packets of our own, so it works on any server: same type (or class), same owner when the
 * packet names one, a spawn point within {@link #MATCH_DISTANCE} of the ghost's launch path, and among several
 * candidates (scatter laser, blunderbuss, volleys) the one whose launch direction is closest to the server's.
 * A projectile hands over its position and angles (the server's copy is one round trip behind, so later
 * corrections are carried forward like a predicted drop's) and keeps the server's velocity when the packet
 * carried one; a vehicle simply gives way to the server's, which appears where the ghost stood. A ghost that is
 * already gone when its server entity arrives (it hit something, or a bobber was reeled in) takes the server's
 * client copy with it, so the shot is not seen twice. A ghost nobody claims is removed after {@link #TIMEOUT} ticks.
 */
public final class GhostEntities {

	private GhostEntities() {}

	private static final int TIMEOUT = 40;
	private static final double MATCH_DISTANCE = 2.5;
	/** Ticks of the ghost's launch path a spawn point may lie on (the tracker can send the spawn a tick late). */
	private static final int PATH_TICKS = 3;

	public static final int ARROW = 60;
	public static final int SNOWBALL = 61;
	public static final int EGG = 62;
	public static final int FISHING_BOBBER = 90;
	public static final int BOAT = 1;
	public static final int MINECART = 10;
	/** A modded entity, matched by class through RetroAPI's spawn packet. */
	private static final int MOD = -1;

	private static final class Ghost {
		Entity entity;
		int type;
		Class<?> cls;
		int ownerId;
		double originX, originY, originZ;
		double vx, vy, vz;
		int born;
	}

	private static final List<Ghost> GHOSTS = new ArrayList<>();

	/** Client entrypoint: the mod API and RetroAPI's spawn packet. */
	public static void install() {
		RetroPrediction.ghostHook = GhostEntities::ghost;
		EntitySpawnClient.spawnListener = GhostEntities::onModSpawn;
	}

	static void clear() {
		GHOSTS.clear();
	}

	/** Ghosts still waiting for their server entity (bench). */
	public static int pending() {
		return GHOSTS.size();
	}

	private static boolean active(World world) {
		return world instanceof ClientWorld && PredictConfig.on(PredictConfig.PREDICT.ghosts);
	}

	/** Bow, snowball and egg on the multiplayer client, right where the server would spawn its own. */
	public static void onThrow(World world, PlayerEntity user, int type) {
		if (!active(world) || user == null) return;
		Entity e = switch (type) {
			case ARROW -> new ArrowEntity(world, user);
			case SNOWBALL -> new SnowballEntity(world, user);
			case EGG -> new EggEntity(world, user);
			default -> null;
		};
		if (e == null) return;
		// The constructors start at the thrower's eye: on this client that is y + 0.12 with y already at eye
		// level, on the server feet + 1.62. Start where the server's will.
		place(e, eyeFix(user));
		spawn((ClientWorld) world, e, type, user.id);
	}

	/**
	 * Fishing rod cast with no bobber out (the server's own check). The ghost links itself as the player's
	 * {@code fishHook}, which a vanilla client never has (the spawn packet carries no owner); the server's bobber
	 * takes the link over at handoff, so the line is drawn and the next click reels in locally.
	 */
	public static void onCast(World world, PlayerEntity user) {
		if (!active(world) || user == null || user.fishHook != null) return;
		FishingBobberEntity bobber = new FishingBobberEntity(world, user);
		place(bobber, 0.0);
		spawn((ClientWorld) world, bobber, FISHING_BOBBER, user.id);
	}

	/** Minecart (on a rail) and boat placement on the multiplayer client. */
	public static void onPlaceVehicle(World world, int type, int minecartKind, double x, double y, double z) {
		if (!active(world)) return;
		Entity e = type == BOAT ? new BoatEntity(world, x, y, z) : new MinecartEntity(world, x, y, z, minecartKind);
		spawn((ClientWorld) world, e, type == BOAT ? BOAT : MINECART + minecartKind, 0);
	}

	/** {@link RetroPrediction#ghost}: any entity, vanilla or modded. */
	static boolean ghost(Entity e, double dy) {
		if (!active(e.world)) return false;
		place(e, dy);
		int type = typeOf(e);
		Entity owner = e instanceof RetroHasOwner h ? h.getOwner()
			: e instanceof ArrowEntity a ? a.owner
			: e instanceof FishingBobberEntity b ? b.owner : null;
		if (type == MOD && !(e instanceof MinecartEntity)) {
			// Its corrections after handoff are carried forward by the ghost's lead instead of pulling it back.
			RetroPrediction.smoothEntity(e.getClass());
		}
		spawn((ClientWorld) e.world, e, type, owner == null ? 0 : owner.id);
		return true;
	}

	private static int typeOf(Entity e) {
		if (e instanceof RetroMinecart) return MOD;
		if (e instanceof ArrowEntity) return ARROW;
		if (e instanceof SnowballEntity) return SNOWBALL;
		if (e instanceof EggEntity) return EGG;
		if (e instanceof FishingBobberEntity) return FISHING_BOBBER;
		if (e instanceof BoatEntity) return BOAT;
		if (e instanceof MinecartEntity m) return MINECART + m.type;
		return MOD;
	}

	/** How far a client player's {@code y + getEyeHeight()} is below the server's for the same player. */
	public static double eyeFix(PlayerEntity user) {
		return (user.boundingBox.minY + 1.62) - (user.y + user.getEyeHeight());
	}

	private static void place(Entity e, double dy) {
		if (dy != 0.0) e.setPosition(e.x, e.y + dy, e.z);
		e.prevX = e.lastTickX = e.x;
		e.prevY = e.lastTickY = e.y;
		e.prevZ = e.lastTickZ = e.z;
	}

	private static void spawn(ClientWorld world, Entity e, int type, int ownerId) {
		world.spawnEntity(e);
		Ghost g = new Ghost();
		g.entity = e;
		g.type = type;
		g.cls = e.getClass();
		g.ownerId = ownerId;
		g.originX = e.x;
		g.originY = e.y;
		g.originZ = e.z;
		g.vx = e.velocityX;
		g.vy = e.velocityY;
		g.vz = e.velocityZ;
		g.born = PredictClient.tick;
		GHOSTS.add(g);
		String name = type == MOD ? e.getClass().getSimpleName() : Integer.toString(type);
		RetroPredict.log("ghost type=" + name + " id=" + e.id);
		if (PredictBench.ACTIVE) PredictBench.event("ghost type=" + name + " visible (local)");
	}

	/** Tail of ClientNetworkHandler.onEntitySpawn. */
	public static void onEntitySpawn(ClientWorld world, int entityId, int type, int ownerData, double x, double y, double z) {
		if (PredictBench.ACTIVE && (type == ARROW || type == SNOWBALL || type == EGG || type == BOAT || type == FISHING_BOBBER
			|| (type >= 10 && type <= 12))) {
			PredictBench.event("server spawn type=" + type + " e" + entityId);
		}
		if (GHOSTS.isEmpty()) return;
		Entity server = world.getEntity(entityId);
		Ghost match = find(type, null, ownerData, x, y, z, server);
		if (match != null) handOff(world, match, server, entityId, Integer.toString(type));
	}

	/** {@link EntitySpawnClient#spawnListener}: a modded entity from RetroAPI's spawn packet. */
	static void onModSpawn(ClientWorld world, Entity server, int ownerId) {
		if (PredictBench.ACTIVE && !GHOSTS.isEmpty()) {
			PredictBench.event("server spawn type=" + server.getClass().getSimpleName() + " e" + server.id);
		}
		if (GHOSTS.isEmpty()) return;
		Ghost match = find(MOD, server.getClass(), ownerId, server.x, server.y, server.z, server);
		if (match != null) handOff(world, match, server, server.id, server.getClass().getSimpleName());
	}

	private static Ghost find(int type, Class<?> cls, int ownerId, double x, double y, double z, Entity server) {
		double svx = server == null ? 0.0 : server.velocityX, svy = server == null ? 0.0 : server.velocityY,
			svz = server == null ? 0.0 : server.velocityZ;
		double sv = Math.sqrt(svx * svx + svy * svy + svz * svz);
		Ghost best = null;
		double bestScore = Double.MAX_VALUE;
		for (Ghost g : GHOSTS) {
			if (g.type != type || (cls != null && g.cls != cls)) continue;
			if (ownerId > 0 && g.ownerId > 0 && ownerId != g.ownerId) continue;
			if (pathDistance(g, x, y, z) > MATCH_DISTANCE) continue;
			double gv = Math.sqrt(g.vx * g.vx + g.vy * g.vy + g.vz * g.vz);
			// Oldest first when the server's velocity says nothing; otherwise the closest launch direction.
			double score = sv > 1.0E-3 && gv > 1.0E-3 ? 1.0 - (svx * g.vx + svy * g.vy + svz * g.vz) / (sv * gv) : 0.0;
			if (score < bestScore) {
				bestScore = score;
				best = g;
			}
		}
		return best;
	}

	/** Distance from a spawn point to the first {@link #PATH_TICKS} ticks of the ghost's straight launch path. */
	private static double pathDistance(Ghost g, double x, double y, double z) {
		double dx = x - g.originX, dy = y - g.originY, dz = z - g.originZ;
		double lx = g.vx * PATH_TICKS, ly = g.vy * PATH_TICKS, lz = g.vz * PATH_TICKS;
		double len2 = lx * lx + ly * ly + lz * lz;
		double t = len2 < 1.0E-9 ? 0.0 : Math.max(0.0, Math.min(1.0, (dx * lx + dy * ly + dz * lz) / len2));
		return Math.sqrt(sq(dx - lx * t) + sq(dy - ly * t) + sq(dz - lz * t));
	}

	private static void handOff(ClientWorld world, Ghost match, Entity server, int entityId, String name) {
		GHOSTS.remove(match);
		Entity ghost = match.entity;
		int age = PredictClient.tick - match.born;
		boolean vehicle = ghost instanceof MinecartEntity || ghost instanceof BoatEntity;
		if (server != null && !vehicle && ghost.dead) {
			// The ghost already landed (or the bobber was reeled in): the server's copy would replay the shot.
			world.removeEntity(entityId);
			RetroPredict.log("ghost landed type=" + name + " ghost=" + ghost.id + " -> entity " + entityId + " hidden after " + age + "t");
		} else if (server != null && !vehicle) {
			double err = Math.sqrt(sq(server.x - ghost.x) + sq(server.y - ghost.y) + sq(server.z - ghost.z));
			double originErr = pathDistance(match, server.x, server.y, server.z);
			// Ticks the server's copy had already flown when its spawn was sent (it can tick before the tracker).
			double gv2 = sq(match.vx) + sq(match.vy) + sq(match.vz);
			double along = gv2 < 1.0E-9 ? 0.0
				: Math.max(0.0, ((server.x - match.originX) * match.vx + (server.y - match.originY) * match.vy + (server.z - match.originZ) * match.vz) / gv2);
			server.setPosition(ghost.x, ghost.y, ghost.z);
			server.prevX = ghost.prevX;
			server.prevY = ghost.prevY;
			server.prevZ = ghost.prevZ;
			server.lastTickX = ghost.lastTickX;
			server.lastTickY = ghost.lastTickY;
			server.lastTickZ = ghost.lastTickZ;
			// The packet's velocity is the server's own launch (its random spread, not ours); keep it when there
			// was one and it was not clamped by the packet's +-4 range.
			double sv = Math.sqrt(sq(server.velocityX) + sq(server.velocityY) + sq(server.velocityZ));
			if (sv < 1.0E-3 || sv > 3.8) {
				server.velocityX = ghost.velocityX;
				server.velocityY = ghost.velocityY;
				server.velocityZ = ghost.velocityZ;
			}
			server.yaw = ghost.yaw;
			server.pitch = ghost.pitch;
			server.prevYaw = ghost.prevYaw;
			server.prevPitch = ghost.prevPitch;
			if (ghost instanceof FishingBobberEntity g && server instanceof FishingBobberEntity s && g.owner != null) {
				s.owner = g.owner;
				if (g.owner.fishHook == g) g.owner.fishHook = s;
			}
			// The server's later positions trail this copy by the ghost's age, less the tick this copy also moves in
			// the tick it arrives, less any ticks the spawn was already along the path (measured: 0 for every pack
			// projectile at 100 ms). Off by at most a tick of flight, which the smoothing glides away.
			int lead = match.type == MOD ? (int) Math.max(0, Math.round(age - 1 - along)) : Math.max(0, age) + 1;
			EntitySmoothing.setLead(server, lead);
			RetroPredict.log(String.format("ghost handoff type=%s ghost=%d -> entity %d, %.2f blocks ahead after %dt, spawn %.2f off the launch path and %.1ft along it, lead %d",
				name, ghost.id, entityId, err, age, originErr, along, lead));
		} else {
			RetroPredict.log("ghost replaced type=" + name + " ghost=" + ghost.id + " -> entity " + entityId + " after " + age + "t");
		}
		if (PredictBench.ACTIVE) PredictBench.event("ghost handoff type=" + name + " -> e" + entityId + (ghost.dead && !vehicle ? " (landed)" : ""));
		unlink(ghost);
		world.remove(ghost);
	}

	private static void unlink(Entity ghost) {
		if (ghost instanceof FishingBobberEntity b && b.owner != null && b.owner.fishHook == b) b.owner.fishHook = null;
	}

	private static double sq(double v) {
		return v * v;
	}

	static void tick(ClientWorld world) {
		// A bobber the server removed (destroy packet) leaves the link behind; the server has dropped its own.
		Object game = FabricLoader.getInstance().getGameInstance();
		if (game instanceof Minecraft mc && mc.player != null && mc.player.fishHook != null && mc.player.fishHook.dead) {
			mc.player.fishHook = null;
		}
		if (GHOSTS.isEmpty()) return;
		for (Iterator<Ghost> it = GHOSTS.iterator(); it.hasNext(); ) {
			Ghost g = it.next();
			if (PredictClient.tick - g.born > TIMEOUT) {
				it.remove();
				unlink(g.entity);
				world.remove(g.entity);
				RetroPredict.log("ghost timeout type=" + (g.type == MOD ? g.cls.getSimpleName() : g.type) + " ghost=" + g.entity.id);
				if (PredictBench.ACTIVE) PredictBench.event("ghost timeout type=" + (g.type == MOD ? g.cls.getSimpleName() : g.type));
			}
		}
	}
}
