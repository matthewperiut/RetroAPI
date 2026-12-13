package com.periut.retronetwork.predict.debug;

import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Collections;

/**
 * Server half of the pipe junction bench, inert unless {@code -Dretronetwork.predict.bench.pipes=<interval>:<speed>}
 * is given. Every {@code interval} ticks, each BuildCraft pipe standing on a gold block gets a new item entering
 * from its west face at {@code speed} blocks per tick (cobblestone, dirt, sand, planks in turn). Every diamond pipe
 * seen gets fixed filters once: east cobblestone, north dirt (sand and planks take the unfiltered south side). Each
 * tick logs every travelling item as {@code [PJS] <epoch ms> <tick> <id> <x> <y> <z> <pipe x> <pipe y> <pipe z>},
 * the reference the client's {@code [PJC]} samples are compared with offline.
 */
public final class PredictBenchPipes {

	private PredictBenchPipes() {}

	private static final String CFG = System.getProperty("retronetwork.predict.bench.pipes");
	public static final boolean ACTIVE = CFG != null;
	private static final int[] KINDS = {4, 3, 12, 5};

	private static boolean broken;
	private static int tick, kind;
	private static final Set<Object> FILTERED = Collections.newSetFromMap(new IdentityHashMap<>());

	public static void tick(List<ServerPlayerEntity> players) {
		if (broken || players.isEmpty()) return;
		String[] f = CFG.split(":");
		int interval = Math.max(1, Integer.parseInt(f[0]));
		float speed = f.length > 1 ? Float.parseFloat(f[1]) : 0.2F;
		tick++;
		Map<World, Boolean> worlds = new IdentityHashMap<>();
		for (ServerPlayerEntity p : players) worlds.put(p.world, true);
		try {
			Class<?> tileCls = Class.forName("buildcraft.transport.TileGenericPipe");
			Class<?> itemCls = Class.forName("buildcraft.api.EntityPassiveItem");
			Class<?> orient = Class.forName("buildcraft.api.Orientations");
			Object xPos = orient.getField("XPos").get(null);
			Field pipeF = tileCls.getField("pipe");
			long ms = System.currentTimeMillis();
			for (World w : worlds.keySet()) {
				for (BlockEntity be : new java.util.ArrayList<>(w.blockEntities)) {
					if (!tileCls.isInstance(be)) continue;
					Object pipe = pipeF.get(be);
					if (pipe == null) continue;
					Object logic = pipe.getClass().getField("logic").get(pipe);
					if (logic.getClass().getName().equals("buildcraft.transport.PipeLogicDiamond") && FILTERED.add(logic)) {
						Method set = logic.getClass().getMethod("setInventorySlotContents", int.class, ItemStack.class);
						set.invoke(logic, ((Enum<?>) xPos).ordinal() * 9, new ItemStack(4, 1, 0));
						set.invoke(logic, ((Enum<?>) orient.getField("ZNeg").get(null)).ordinal() * 9, new ItemStack(3, 1, 0));
						System.out.println("[PJS] diamond filters set at " + be.x + "," + be.y + "," + be.z);
					}
					if (tick % interval == 0 && w.getBlockId(be.x, be.y - 1, be.z) == 41) {
						Object transport = pipe.getClass().getField("transport").get(pipe);
						if (!transport.getClass().getName().equals("buildcraft.transport.PipeTransportItems")) continue;
						Constructor<?> c = itemCls.getConstructor(World.class, double.class, double.class, double.class, ItemStack.class);
						Object item = c.newInstance(w, be.x + 0.0, be.y + 0.25, be.z + 0.5, new ItemStack(KINDS[kind++ % KINDS.length], 1, 0));
						itemCls.getField("speed").setFloat(item, speed);
						transport.getClass().getMethod("entityEntering", itemCls, orient).invoke(transport, item, xPos);
					}
				}
			}
			Map<?, ?> all = (Map<?, ?>) itemCls.getField("allEntities").get(null);
			StringBuilder sb = new StringBuilder();
			for (Object item : all.values()) {
				Object container = itemCls.getField("container").get(item);
				if (!(container instanceof BlockEntity be) || be.world == null || !worlds.containsKey(be.world)) continue;
				sb.setLength(0);
				sb.append("[PJS] ").append(ms).append(' ').append(tick).append(' ').append(itemCls.getField("entityId").getInt(item))
					.append(' ').append(fmt(itemCls.getField("posX").getDouble(item)))
					.append(' ').append(fmt(itemCls.getField("posY").getDouble(item)))
					.append(' ').append(fmt(itemCls.getField("posZ").getDouble(item)))
					.append(' ').append(be.x).append(' ').append(be.y).append(' ').append(be.z);
				System.out.println(sb);
			}
		} catch (ReflectiveOperationException | RuntimeException e) {
			broken = true;
			System.err.println("[PJS] pipe bench failed: " + e);
			e.printStackTrace();
		}
	}

	static String fmt(double d) {
		return String.format(java.util.Locale.ROOT, "%.4f", d);
	}
}
