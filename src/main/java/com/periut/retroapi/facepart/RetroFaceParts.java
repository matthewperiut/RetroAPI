package com.periut.retroapi.facepart;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Supplier;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

/**
 * Face parts: one mod's parts (RedPower covers) on another mod's block entities (BuildCraft pipes), with
 * neither depending on the other. The part mod {@link #register registers} a {@link FacePartType} by id and,
 * on the client, a renderer ({@code facepart.client.RetroFacePartRenderers}); the host mod implements
 * {@link FacePartHost} and calls the helpers here from its block. See {@code docs/face_parts.md}.
 *
 * <p>Placing a part is the part mod's own item calling {@link #add}. Breaking only a part (rather than the
 * host) is also the part mod's job, from its break hook, through {@link #remove} with the {@link FacePartHit}
 * the player is looking at; this API only supplies the pieces.
 */
public final class RetroFaceParts {
	private static final Map<String, FacePartType> TYPES = new ConcurrentHashMap<>();
	private static final List<LooseFacePartHolder> HOLDERS = new CopyOnWriteArrayList<>();
	private static final List<Pending> PENDING = new ArrayList<>();

	/** Client only: the crosshair target, for {@link #outline}. Set by RetroAPI's client init. */
	public static Supplier<HitResult> clientTarget = () -> null;

	private RetroFaceParts() {
	}

	/** Registers a part type under an id such as {@code "mymod:cover"} (saved with every part, keep it stable). */
	public static void register(String id, FacePartType type) {
		if (TYPES.putIfAbsent(id, type) != null) {
			throw new IllegalArgumentException("Face part type already registered: " + id);
		}
	}

	public static FacePartType get(String id) {
		return id == null ? null : TYPES.get(id);
	}

	/** The host at a position, or null. */
	public static FacePartHost hostAt(BlockView view, int x, int y, int z) {
		return view != null && view.getBlockEntity(x, y, z) instanceof FacePartHost h ? h : null;
	}

	/** The side of block 1 that faces the adjacent block 2, or -1 when they are not neighbours. */
	public static int sideTowards(int x1, int y1, int z1, int x2, int y2, int z2) {
		int dx = x2 - x1, dy = y2 - y1, dz = z2 - z1;
		if (Math.abs(dx) + Math.abs(dy) + Math.abs(dz) != 1) {
			return -1;
		}
		return dy < 0 ? 0 : dy > 0 ? 1 : dz < 0 ? 2 : dz > 0 ? 3 : dx < 0 ? 4 : 5;
	}

	/** True when a host at x, y, z has a solid (non-hollow) part on {@code side}. */
	public static boolean isFaceBlocked(BlockView view, int x, int y, int z, int side) {
		FacePartHost h = hostAt(view, x, y, z);
		return h != null && h.getFaceParts().blocks(side);
	}

	/** True when a host at block 1 has a solid part on its face towards the adjacent block 2. */
	public static boolean isFaceBlocked(BlockView view, int x1, int y1, int z1, int x2, int y2, int z2) {
		int side = sideTowards(x1, y1, z1, x2, y2, z2);
		return side >= 0 && isFaceBlocked(view, x1, y1, z1, side);
	}

	/** Whether {@code type} could go on {@code side} of the host at a position (free slot, host agrees). */
	public static boolean canAdd(BlockView view, int x, int y, int z, int side, String type, NbtCompound data) {
		FacePartHost h = hostAt(view, x, y, z);
		FacePartType t = get(type);
		return h != null && t != null && side >= 0 && side < 6 && !h.getFaceParts().has(side)
			&& h.canHoldFacePart(side, t.isHollow(side, data));
	}

	/** Adds a part (server or singleplayer) and tells the host; false when it cannot go there. */
	public static boolean add(World world, int x, int y, int z, int side, String type, NbtCompound data) {
		if (!canAdd(world, x, y, z, side, type, data)) {
			return false;
		}
		FacePartHost h = hostAt(world, x, y, z);
		h.getFaceParts().put(side, type, data);
		h.onFacePartsChanged();
		return true;
	}

	/** Removes a part, dropping its items when {@code drop} (server side), and tells the host. False when empty. */
	public static boolean remove(World world, int x, int y, int z, int side, boolean drop) {
		FacePartHost h = hostAt(world, x, y, z);
		if (h == null || !h.getFaceParts().has(side)) {
			return false;
		}
		List<ItemStack> drops = h.getFaceParts().drops(side);
		h.getFaceParts().remove(side);
		if (drop && !world.isRemote) {
			for (ItemStack s : drops) {
				dropStack(world, x, y, z, s);
			}
		}
		h.onFacePartsChanged();
		return true;
	}

	/**
	 * Takes every part off the host at a position (server side) and empties it. Call from the host block's
	 * {@code onBreak}, while the block entity is still there. When the host goes to air (broken) and a
	 * {@link LooseFacePartHolder} takes the parts, they stay in the space as that holder's block, as RedPower
	 * covers stay when a wire in them is broken; anything else is dropped.
	 */
	public static void dropAll(World world, int x, int y, int z) {
		FacePartHost h = hostAt(world, x, y, z);
		if (h == null || world.isRemote) {
			return;
		}
		FaceParts parts = h.getFaceParts();
		if (!HOLDERS.isEmpty() && !parts.isEmpty()) {
			// onBreak runs inside the block set: settle once it is done (afterSetBlock).
			for (Pending p : PENDING) {
				dropRest(p.world, p.x, p.y, p.z, p.parts, 0);
			}
			PENDING.clear();
			PENDING.add(new Pending(world, x, y, z, copy(parts)));
			for (int side = 0; side < 6; side++) {
				parts.remove(side);
			}
			return;
		}
		for (int side = 0; side < 6; side++) {
			for (ItemStack s : parts.drops(side)) {
				dropStack(world, x, y, z, s);
			}
			parts.remove(side);
		}
	}

	/** Vanilla's {@code Block.dropStack}. */
	public static void dropStack(World world, int x, int y, int z, ItemStack stack) {
		if (world.isRemote || stack == null) {
			return;
		}
		float f = 0.7F;
		double dx = world.random.nextFloat() * f + (1.0F - f) * 0.5;
		double dy = world.random.nextFloat() * f + (1.0F - f) * 0.5;
		double dz = world.random.nextFloat() * f + (1.0F - f) * 0.5;
		ItemEntity e = new ItemEntity(world, x + dx, y + dy, z + dz, stack);
		e.pickupDelay = 10;
		world.spawnEntity(e);
	}

	// ------------------------------------------------------------------ geometry, for the host block

	/**
	 * The nearer of {@code hostHit} (the host's own trace, may be null) and the host's parts along src-dest.
	 * A part hit comes back as a {@link FacePartHit}. Call from the host block's {@code raycast}.
	 */
	public static HitResult raycast(World world, int x, int y, int z, Vec3d src, Vec3d dest, HitResult hostHit) {
		FacePartHost h = hostAt(world, x, y, z);
		if (h == null || h.getFaceParts().isEmpty()) {
			return hostHit;
		}
		HitResult best = hostHit;
		double bestD = hostHit == null ? Double.MAX_VALUE : hostHit.pos.squaredDistanceTo(src);
		for (int side = 0; side < 6; side++) {
			for (float[] b : h.getFaceParts().boxes(side)) {
				HitResult hit = Box.create(x + b[0], y + b[1], z + b[2], x + b[3], y + b[4], z + b[5]).raycast(src, dest);
				if (hit != null) {
					double d = hit.pos.squaredDistanceTo(src);
					if (d < bestD) {
						bestD = d;
						best = new FacePartHit(x, y, z, hit.side, hit.pos, side);
					}
				}
			}
		}
		return best;
	}

	/** Adds the parts' boxes that touch {@code query} to {@code out}. Call from {@code addIntersectingBoundingBox}. */
	public static void addCollisionBoxes(World world, int x, int y, int z, Box query, List<Box> out) {
		FacePartHost h = hostAt(world, x, y, z);
		if (h == null) {
			return;
		}
		for (int side = 0; side < 6; side++) {
			for (float[] b : h.getFaceParts().boxes(side)) {
				Box box = Box.createCached(x + b[0], y + b[1], z + b[2], x + b[3], y + b[4], z + b[5]);
				if (query.intersects(box)) {
					out.add(box);
				}
			}
		}
	}

	/**
	 * Client: the outline (world coordinates) of the part under the crosshair at this position, or null when
	 * the crosshair is not on one. Return it from the host block's {@code getBoundingBox(World, x, y, z)}.
	 */
	public static Box outline(World world, int x, int y, int z) {
		HitResult hit = clientTarget.get();
		if (!(hit instanceof FacePartHit fh) || hit.blockX != x || hit.blockY != y || hit.blockZ != z) {
			return null;
		}
		FacePartHost h = hostAt(world, x, y, z);
		if (h == null) {
			return null;
		}
		float[][] boxes = h.getFaceParts().boxes(fh.facePart);
		if (boxes.length == 0) {
			return null;
		}
		double[] u = {1, 1, 1, 0, 0, 0};
		for (float[] b : boxes) {
			for (int a = 0; a < 3; a++) {
				u[a] = Math.min(u[a], b[a]);
				u[a + 3] = Math.max(u[a + 3], b[a + 3]);
			}
		}
		return Box.createCached(x + u[0], y + u[1], z + u[2], x + u[3], y + u[4], z + u[5]);
	}

	// ------------------------------------------------------------------ player interaction

	/** What the player looks at, from the eyes, 5 blocks (beta's reach); works for server players too. */
	public static HitResult trace(PlayerEntity player) {
		Vec3d look = player.getLookVector(1.0F);
		double ey = player.y + 1.62 - player.standingEyeHeight;
		Vec3d src = Vec3d.createCached(player.x, ey, player.z);
		Vec3d dest = Vec3d.createCached(player.x + look.x * 5.0, ey + look.y * 5.0, player.z + look.z * 5.0);
		return player.world.raycast(src, dest);
	}

	/** The face part hit the player is looking at, or null. */
	public static FacePartHit targeted(PlayerEntity player) {
		if (player == null || player.world == null) {
			return null;
		}
		HitResult hit = trace(player);
		if (!(hit instanceof FacePartHit fh)) {
			return null;
		}
		FacePartHost h = hostAt(player.world, fh.blockX, fh.blockY, fh.blockZ);
		return h != null && h.getFaceParts().getTypeObject(fh.facePart) != null ? fh : null;
	}

	/**
	 * Breaking speed of the part the player is digging, or negative when it is not a part (use the block's
	 * own). Call from the host block's {@code getHardness(PlayerEntity)}.
	 */
	public static float partHardness(PlayerEntity player) {
		FacePartHit fh = targeted(player);
		if (fh == null) {
			return -1.0F;
		}
		FaceParts parts = hostAt(player.world, fh.blockX, fh.blockY, fh.blockZ).getFaceParts();
		return parts.getTypeObject(fh.facePart).getHardness(player, fh.facePart, parts.getData(fh.facePart));
	}

	/** Right-click on a part of the host at x, y, z. True when the part handled it. Call first in the host's {@code onUse}. */
	public static boolean use(World world, int x, int y, int z, PlayerEntity player) {
		FacePartHit fh = targeted(player);
		if (fh == null || fh.blockX != x || fh.blockY != y || fh.blockZ != z) {
			return false;
		}
		FacePartHost h = hostAt(world, x, y, z);
		return h.getFaceParts().getTypeObject(fh.facePart).onUse(world, x, y, z, h, fh.facePart, player);
	}

	/** True when {@code stack} places some registered part type: a host's own right-click should let it through. */
	public static boolean isPartItem(ItemStack stack) {
		if (stack == null) {
			return false;
		}
		for (FacePartType t : TYPES.values()) {
			if (t.isPlacementItem(stack)) {
				return true;
			}
		}
		return false;
	}

	// ------------------------------------------------------------------ loose parts (a block of parts only)

	/** Registers a part mod's parts-only block; see {@link LooseFacePartHolder}. */
	public static void registerLooseHolder(LooseFacePartHolder holder) {
		HOLDERS.add(holder);
	}

	/** The holder whose block at a position holds only movable parts, or null. */
	public static LooseFacePartHolder looseHolderAt(BlockView view, int x, int y, int z) {
		for (LooseFacePartHolder h : HOLDERS) {
			if (h.read(view, x, y, z) != null) {
				return h;
			}
		}
		return null;
	}

	/** {@code ItemStack.useOnBlock} with the click position the item should see. */
	@FunctionalInterface
	public interface PlaceCall {
		boolean place(int x, int y, int z);
	}

	/**
	 * Internal (RetroAPI's {@code ItemStack.useOnBlock} wrapper). A {@link FacePartHostItem} aimed at a block of
	 * loose parts goes into that block: the parts come off it quietly, the item places its host, and the parts
	 * move onto the host (leftovers drop; if the item placed nothing, the loose block is put back). The target is
	 * the block in front of the clicked face, or the clicked block itself when that holds loose parts and the
	 * click landed inside it (on a part's inner face), as RedPower places wires into covers.
	 */
	public static boolean useHostItem(ItemStack stack, PlayerEntity player, World world, int x, int y, int z, int side, PlaceCall call) {
		if (HOLDERS.isEmpty() || stack == null || !(stack.getItem() instanceof FacePartHostItem) || side < 0 || side > 5) {
			return call.place(x, y, z);
		}
		int ox = side == 4 ? -1 : side == 5 ? 1 : 0;
		int oy = side == 0 ? -1 : side == 1 ? 1 : 0;
		int oz = side == 2 ? -1 : side == 3 ? 1 : 0;
		int tx = x + ox, ty = y + oy, tz = z + oz;
		LooseFacePartHolder h = null;
		if (player != null && clickedInside(player, x, y, z, side) && (h = looseHolderAt(world, x, y, z)) != null) {
			tx = x;
			ty = y;
			tz = z;
		} else {
			h = looseHolderAt(world, tx, ty, tz);
		}
		if (h == null) {
			return call.place(x, y, z);
		}
		int cx = tx - ox, cy = ty - oy, cz = tz - oz;
		if (world.isRemote) {
			// A multiplayer client only aims there; the server moves the parts and syncs.
			return call.place(cx, cy, cz);
		}
		FaceParts parts = h.read(world, tx, ty, tz);
		h.clear(world, tx, ty, tz);
		boolean result = false;
		try {
			result = call.place(cx, cy, cz);
		} finally {
			int moved = 0;
			FacePartHost host = hostAt(world, tx, ty, tz);
			if (host != null) {
				moved = moveOnto(host, parts);
			} else if (world.getBlockId(tx, ty, tz) == 0) {
				moved = h.place(world, tx, ty, tz, parts);
			}
			dropRest(world, tx, ty, tz, parts, moved);
		}
		return result;
	}

	/** Puts every part the host will take onto it; returns the mask of those moved. */
	private static int moveOnto(FacePartHost host, FaceParts parts) {
		int moved = 0;
		FaceParts own = host.getFaceParts();
		for (int side = 0; side < 6; side++) {
			FacePartType t = parts.getTypeObject(side);
			if (t != null && !own.has(side) && host.canHoldFacePart(side, t.isHollow(side, parts.getData(side)))
				&& own.put(side, parts.getType(side), parts.getData(side))) {
				moved |= 1 << side;
			}
		}
		if (moved != 0) {
			host.onFacePartsChanged();
		}
		return moved;
	}

	private static void dropRest(World world, int x, int y, int z, FaceParts parts, int kept) {
		for (int side = 0; side < 6; side++) {
			if (parts.has(side) && (kept & 1 << side) == 0) {
				for (ItemStack s : parts.drops(side)) {
					dropStack(world, x, y, z, s);
				}
			}
		}
	}

	/** True when the player's crosshair is on block x, y, z, face {@code side}, strictly inside the block. */
	private static boolean clickedInside(PlayerEntity player, int x, int y, int z, int side) {
		if (player.world == null) {
			return false;
		}
		HitResult hit = trace(player);
		if (hit == null || hit.pos == null || hit.blockX != x || hit.blockY != y || hit.blockZ != z || hit.side != side) {
			return false;
		}
		double d = switch (side) {
			case 0 -> hit.pos.y - y;
			case 1 -> y + 1 - hit.pos.y;
			case 2 -> hit.pos.z - z;
			case 3 -> z + 1 - hit.pos.z;
			case 4 -> hit.pos.x - x;
			default -> x + 1 - hit.pos.x;
		};
		return d > 1.0E-3;
	}

	private static FaceParts copy(FaceParts parts) {
		NbtCompound nbt = new NbtCompound();
		parts.writeNbt(nbt);
		FaceParts out = new FaceParts();
		out.readNbt(nbt);
		return out;
	}

	private record Pending(World world, int x, int y, int z, FaceParts parts) {
	}

	/** Internal (RetroAPI's World mixin): settles the parts of a host broken at x, y, z by {@link #dropAll}. */
	public static void afterSetBlock(World world, int x, int y, int z) {
		if (PENDING.isEmpty()) {
			return;
		}
		Pending p = null;
		for (int i = 0; i < PENDING.size(); i++) {
			Pending q = PENDING.get(i);
			if (q.world == world && q.x == x && q.y == y && q.z == z) {
				p = PENDING.remove(i);
				break;
			}
		}
		if (p == null) {
			return;
		}
		int kept = 0;
		if (world.getBlockId(x, y, z) == 0) {
			for (LooseFacePartHolder h : HOLDERS) {
				FaceParts rest = new FaceParts();
				for (int side = 0; side < 6; side++) {
					if (p.parts.has(side) && (kept & 1 << side) == 0) {
						rest.put(side, p.parts.getType(side), p.parts.getData(side));
					}
				}
				if (rest.isEmpty() || world.getBlockId(x, y, z) != 0) {
					break;
				}
				kept |= h.place(world, x, y, z, rest);
			}
		}
		dropRest(world, x, y, z, p.parts, kept);
	}
}
