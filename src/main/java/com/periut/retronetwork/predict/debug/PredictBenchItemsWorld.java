package com.periut.retronetwork.predict.debug;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Common half of {@link PredictBenchItems} (no client classes): spawns the items and logs the server's copy. */
public final class PredictBenchItemsWorld {

	private PredictBenchItemsWorld() {}

	public static final boolean SERVER = Boolean.getBoolean("retronetwork.predict.bench.items");
	static final int EVERY = 40, LIFE = 120, COUNT = Integer.getInteger("retronetwork.predict.bench.itemCount", 30);

	private static int serverTicks, spawned;
	private static final List<ItemEntity> SPAWNED = new ArrayList<>();

	/** Top of the highest collision box in the column under the entity, at or below its bottom + 1.5. */
	static double ground(World world, Entity e) {
		int x = MathHelper.floor(e.x), z = MathHelper.floor(e.z);
		for (int y = MathHelper.floor(e.boundingBox.minY + 1.5); y > 0; y--) {
			int id = world.getBlockId(x, y, z);
			if (id == 0 || Block.BLOCKS[id] == null) continue;
			Box b = Block.BLOCKS[id].getCollisionShape(world, x, y, z);
			if (b != null && b.maxY <= e.boundingBox.minY + 1.5) return b.maxY;
		}
		return 0;
	}

	private static int top(World world, int x, int z) {
		int y = 127;
		while (y > 1 && world.getBlockId(x, y, z) == 0) y--;
		return y;
	}

	/** Spawns item {@code k} in front of {@code p} (+z), as Block.dropStack would. */
	static ItemEntity spawn(World world, PlayerEntity p, int k) {
		int kind = k % 3;
		int x = MathHelper.floor(p.x) + (k / 3 % 3 - 1) * 2, z = MathHelper.floor(p.z) + 4 + (k / 9 % 2) * 2;
		int top = top(world, x, z);
		int by = kind == 0 ? top + 5 : top + 1;
		double d = world.random.nextFloat() * 0.7F + 0.15, e = world.random.nextFloat() * 0.7F + 0.15, f = world.random.nextFloat() * 0.7F + 0.15;
		ItemEntity item = new ItemEntity(world, x + d, by + e, z + f, new ItemStack(6, 1, 0));
		item.pickupDelay = 200;
		if (kind == 2) {
			item.velocityX = 0.3 * (k % 2 == 0 ? 1 : -1);
			item.velocityY = 0.1;
			item.velocityZ = 0.12;
		}
		world.spawnEntity(item);
		SPAWNED.add(item);
		System.out.println("[PBENCH] " + String.format(Locale.ROOT, "ISPAWN %d e%d kind=%d %.3f %.3f %.3f top=%d", System.currentTimeMillis(), item.id, kind, item.x, item.y, item.z, top));
		return item;
	}

	/** Server (multiplayer) or the singleplayer world: spawns, traces and removes. */
	static void worldTick(World world, PlayerEntity p, boolean server) {
		if (serverTicks++ % EVERY == 0 && spawned < COUNT) spawn(world, p, spawned++);
		long ms = System.currentTimeMillis();
		for (int i = SPAWNED.size() - 1; i >= 0; i--) {
			ItemEntity it = SPAWNED.get(i);
			if (it.dead || it.itemAge > LIFE) {
				it.markDead();
				SPAWNED.remove(i);
				continue;
			}
			if (server) {
				System.out.printf(Locale.ROOT, "[PBENCH-S] IS %d %d %.4f %.4f %.4f %.4f %b%n", ms, it.id, it.x, it.y, it.boundingBox.minY - ground(world, it), it.velocityY, it.onGround);
			}
		}
	}

	public static void serverTick(List<? extends PlayerEntity> players) {
		if (players.isEmpty()) return;
		PlayerEntity p = players.get(0);
		if (p.world != null) worldTick(p.world, p, true);
	}

}
