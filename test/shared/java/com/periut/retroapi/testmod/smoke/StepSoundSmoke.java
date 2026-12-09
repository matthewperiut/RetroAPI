package com.periut.retroapi.testmod.smoke;

import com.periut.retroapi.gamemode.RetroGameModes;
import com.periut.retroapi.testmod.TestMod;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.Block;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerInteractionManager;
import net.minecraft.world.ServerWorld;
import net.minecraft.world.event.listener.GameEventListener;

/**
 * Footsteps follow Minecraft 1.0.0 (ReleaseStepSoundMixin). A detached server player is walked across
 * a small test course built above spawn with {@code Entity.move}, and every step sound the world
 * plays is recorded. Server-only: it names ServerPlayerEntity.
 */
public final class StepSoundSmoke {
	private StepSoundSmoke() {
	}

	private static final String NAME = "RetroStepTester";
	private static final double SPEED = 0.2;

	/** Step sounds per tick of the current walk. */
	private static final List<String> HEARD = new ArrayList<>();

	static void run() {
		if (!(FabricLoader.getInstance().getGameInstance() instanceof MinecraftServer server)
			|| server.worlds == null || server.worlds.length == 0) {
			throw new IllegalStateException("no server world");
		}
		ServerWorld world = server.worlds[0];
		int bx = world.getSpawnPos().x;
		int by = 110;
		int bz = world.getSpawnPos().z;

		// Clear the course, then lay one 30-block lane per case along +x.
		for (int x = -2; x < 34; x++) {
			for (int y = -3; y < 12; y++) {
				for (int z = 0; z < 16; z++) {
					world.setBlockWithoutNotifyingNeighbors(bx + x, by + y, bz + z, 0, 0);
				}
			}
		}
		for (int x = -1; x < 32; x++) {
			world.setBlockWithoutNotifyingNeighbors(bx + x, by, bz, Block.STONE.id, 0);         // lane 0: stone
			world.setBlockWithoutNotifyingNeighbors(bx + x, by, bz + 2, Block.STONE.id, 0);     // lane 2: snow layer on stone
			world.setBlockWithoutNotifyingNeighbors(bx + x, by + 1, bz + 2, Block.SNOW.id, 0);
			world.setBlockWithoutNotifyingNeighbors(bx + x, by - 1, bz + 4, Block.FENCE.id, 0); // lane 4: stone floor on fences
			world.setBlockWithoutNotifyingNeighbors(bx + x, by, bz + 4, Block.STONE.id, 0);
			world.setBlockWithoutNotifyingNeighbors(bx + x, by, bz + 6, Block.FENCE.id, 0);     // lane 6: walking along fence tops
			world.setBlockWithoutNotifyingNeighbors(bx + x, by, bz + 8, Block.WATER.id, 0);     // lane 8: still water
		}
		// A ladder column on a stone wall, lane 10.
		for (int y = 1; y < 8; y++) {
			world.setBlockWithoutNotifyingNeighbors(bx, by + y, bz + 11, Block.STONE.id, 0);
			world.setBlockWithoutNotifyingNeighbors(bx, by + y, bz + 10, Block.LADDER.id, 2);
		}
		world.setBlockWithoutNotifyingNeighbors(bx, by, bz + 10, Block.STONE.id, 0);

		ServerPlayerEntity player = new ServerPlayerEntity(server, world, NAME,
			new ServerPlayerInteractionManager(world));
		Recorder.active = true;
		world.addEventListener(new Recorder());
		List<String> report = new ArrayList<>();
		FAILURES.clear();
		try {
			// 1. Walking on stone: one step.stone every 1/0.6 blocks.
			int walk = walk(world, player, bx, by + 1, bz, 30, false);
			report.add("walk stone 30 ticks: " + walk + " " + HEARD);
			expect(walk >= 3 && only("step.stone"), "walking on stone", walk);

			// 2. Sneaking on the ground: silent (both versions).
			int sneak = walk(world, player, bx, by + 1, bz, 30, true);
			report.add("sneak stone: " + sneak);
			expect(sneak == 0, "sneaking", sneak);

			// 3. Snow layer on top of the stone: the snow layer's sound (cloth) wins.
			int snow = walk(world, player, bx, by + 1, bz + 2, 30, false);
			report.add("walk snow layer: " + snow + " " + HEARD);
			expect(snow >= 3 && only("step.cloth"), "snow layer", snow);

			// 4. A floor laid on fences sounds like the floor in 1.0 (beta: wood, from the fence).
			int floorOnFence = walk(world, player, bx, by + 1, bz + 4, 30, false);
			report.add("walk stone over fence: " + floorOnFence + " " + HEARD);
			expect(floorOnFence >= 3 && only("step.stone"), "floor laid on fences", floorOnFence);

			// 5. On a fence's 1.5-high top the block underfoot is air, so the fence below is heard.
			int fenceTop = walk(world, player, bx, by + 1.5, bz + 6, 30, false);
			report.add("walk fence tops: " + fenceTop + " " + HEARD);
			expect(fenceTop >= 3 && only("step.wood"), "fence tops", fenceTop);

			// 6. Over a liquid: silent.
			int water = walkLevel(world, player, bx, by + 1, bz + 8, 30);
			report.add("over water: " + water);
			expect(water == 0, "over water", water);

			// 7. Climbing a ladder covers no horizontal distance: silent.
			int ladder = climb(world, player, bx + 0.5, by + 1, bz + 10.5, 30);
			report.add("ladder climb: " + ladder);
			expect(ladder == 0, "ladder", ladder);

			// 8. Creative flight skimming the floor: silent while flying...
			RetroGameModes.setMayFly(NAME, true);
			RetroGameModes.setFlying(NAME, true);
			int flying = walk(world, player, bx, by + 1, bz, 30, false);
			for (int i = 0; i < 70; i++) {
				Recorder.count = 0;
				place(player, bx, by + 1, bz);
				player.move(SPEED, -0.08, 0.0);
				flying += Recorder.count;
				Recorder.count = 0;
			}
			report.add("flying low over stone: " + flying);
			expect(flying == 0, "flying", flying);
			// ...and landing owes exactly one step, not a burst for every block flown.
			RetroGameModes.setFlying(NAME, false);
			int afterFlight = continueWalk(world, player, 5);
			report.add("first 5 ticks after flight: " + afterFlight + " per tick " + HEARD);
			expect(landed(afterFlight), "first steps after landing from flight", afterFlight);
			RetroGameModes.setMayFly(NAME, false);

			// 9. The same for distance covered in the air without flight (a jump or a fall).
			place(player, bx, by + 6, bz);
			for (int i = 0; i < 100; i++) {
				player.move(SPEED, 0.0, 0.0);
			}
			place(player, bx, by + 1, bz);
			int afterAir = continueWalk(world, player, 5);
			report.add("first 5 ticks after 20 blocks airborne: " + afterAir + " per tick " + HEARD);
			expect(landed(afterAir), "first steps after landing from the air", afterAir);
		} finally {
			// removeEventListener is client-only in beta; a disarmed recorder costs nothing.
			Recorder.active = false;
			for (String line : report) {
				TestMod.LOGGER.info("[smoke] [steps] {}", line);
			}
		}
		if (!FAILURES.isEmpty()) {
			throw new IllegalStateException(String.join("; ", FAILURES));
		}
	}

	// --- driving ------------------------------------------------------------------------------------

	private static void place(PlayerEntity player, double x, double feetY, double z) {
		player.setPositionAndAngles(x + 0.5, feetY + player.standingEyeHeight, z + 0.5, 0.0F, 0.0F);
		player.velocityX = player.velocityY = player.velocityZ = 0.0;
	}

	/** One move straight down so onGround is true before the walk begins, as it is for a player standing. */
	private static void settle(PlayerEntity player) {
		player.move(0.0, -0.08, 0.0);
	}

	/** Walks {@code ticks} moves along +x at walking speed, with gravity holding the player down. */
	private static int walk(ServerWorld world, PlayerEntity player, double x, double feetY, double z,
			int ticks, boolean sneaking) {
		place(player, x, feetY, z);
		player.setSneaking(sneaking);
		settle(player);
		HEARD.clear();
		int n = continueWalk(world, player, ticks);
		player.setSneaking(false);
		return n;
	}

	private static int continueWalk(ServerWorld world, PlayerEntity player, int ticks) {
		HEARD.clear();
		int total = 0;
		for (int i = 0; i < ticks; i++) {
			int before = total;
			Recorder.count = 0;
			player.move(SPEED, -0.08, 0.0);
			total += Recorder.count;
			HEARD.add(Recorder.last == null || total == before ? "-" : Recorder.last);
		}
		return total;
	}

	/** Along +x with no vertical movement: hovering just over a surface that cannot be stood on. */
	private static int walkLevel(ServerWorld world, PlayerEntity player, double x, double feetY, double z, int ticks) {
		place(player, x, feetY, z);
		int total = 0;
		for (int i = 0; i < ticks; i++) {
			Recorder.count = 0;
			player.move(SPEED, 0.0, 0.0);
			total += Recorder.count;
		}
		return total;
	}

	private static int climb(ServerWorld world, PlayerEntity player, double x, double feetY, double z, int ticks) {
		player.setPositionAndAngles(x, feetY + player.standingEyeHeight, z, 0.0F, 0.0F);
		int total = 0;
		for (int i = 0; i < ticks; i++) {
			Recorder.count = 0;
			player.move(0.0, 0.15, 0.0);
			total += Recorder.count;
		}
		return total;
	}

	/** One step on the first tick after touching down, and at most one ordinary step after it (beta: one per tick). */
	private static boolean landed(int count) {
		return !HEARD.isEmpty() && !HEARD.get(0).equals("-") && count <= 2;
	}

	private static boolean only(String sound) {
		for (String s : HEARD) {
			if (!s.equals("-") && !s.equals(sound)) {
				return false;
			}
		}
		return true;
	}

	/** Every case runs even after one fails, so a report shows the whole picture. */
	private static final List<String> FAILURES = new ArrayList<>();

	private static void expect(boolean ok, String what, int count) {
		if (!ok) {
			FAILURES.add(what + ": " + count + " step sound(s), heard " + HEARD);
		}
	}

	/** Records step sounds; ignores everything else a world reports. */
	private static final class Recorder implements GameEventListener {
		static int count;
		static String last;
		static boolean active;

		@Override
		public void playSound(String sound, double x, double y, double z, float volume, float pitch) {
			if (active && sound != null && sound.startsWith("step.")) {
				count++;
				last = sound;
			}
		}

		@Override public void blockUpdate(int x, int y, int z) {}
		@Override public void setBlocksDirty(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {}
		@Override public void addParticle(String particle, double x, double y, double z, double vx, double vy, double vz) {}
		@Override public void notifyEntityAdded(Entity entity) {}
		@Override public void notifyEntityRemoved(Entity entity) {}
		@Override public void notifyAmbientDarknessChanged() {}
		@Override public void playStreaming(String stream, int x, int y, int z) {}
		@Override public void updateBlockEntity(int x, int y, int z, BlockEntity blockEntity) {}
		@Override public void worldEvent(PlayerEntity player, int event, int x, int y, int z, int data) {}
	}
}
