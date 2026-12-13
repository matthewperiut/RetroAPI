package com.periut.retronetwork.warm.debug;

import com.periut.retronetwork.NetConfig;
import com.periut.retronetwork.warm.RetroWarm;
import com.periut.retronetwork.warm.WarmConfig;
import com.periut.retronetwork.warm.client.WarmCache;
import com.periut.retronetwork.warm.client.WarmClient;
import com.periut.retronetwork.warm.client.WarmOpen;
import com.periut.retronetwork.warm.mixin.client.ScreenKeyInvoker;

import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.FurnaceBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.ConnectScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * Scripted warm inventory test ({@code -Dretronetwork.warmbench=1}, {@code .server=host:port}, {@code .base=x,y,z},
 * {@code .ping=ms}); inert otherwise. Joins as an op, teleports to the scene {@link WarmBenchServer} builds, and
 * logs {@code [WBENCH]} lines: what each screen shows on the frame it opens against what the server's window
 * then holds, the furnace's displayed progress every tick (compare with the server's {@code S} lines by ms),
 * cache expiry, bytes received, and ComputerCraft terminal timings.
 */
public final class WarmBench {

	private WarmBench() {}

	public static final boolean ACTIVE = System.getProperty("retronetwork.warmbench") != null;

	static final int[] DOUBLE_A = WarmBenchScene.DOUBLE_A, DOUBLE_B = WarmBenchScene.DOUBLE_B, FURNACE = WarmBenchScene.FURNACE,
		FURNACE2 = WarmBenchScene.FURNACE2, DISPENSER = WarmBenchScene.DISPENSER, MARKER = WarmBenchScene.MARKER,
		SINK = WarmBenchScene.SINK, COMPUTER = WarmBenchScene.COMPUTER;

	private static final int[] BASE = WarmBenchScene.base();

	private static void log(String s) {
		RetroWarm.LOGGER.info("[WBENCH] " + s);
	}

	private interface Step {
		/** Called every tick from {@code t = 0}; returns true when done. */
		boolean tick(Minecraft mc, int t);
	}

	private static final List<Step> steps = new ArrayList<>();
	private static int stage, wait, index, stepTick;
	private static long bytesMark;
	private static int bytesMarkTick;

	private static int[] pos(int[] rel) {
		return new int[] {BASE[0] + rel[0], BASE[1] + rel[1], BASE[2] + rel[2]};
	}

	private static void cmd(Minecraft mc, String c) {
		mc.player.sendChatMessage(c);
	}

	private static void tp(Minecraft mc, double dx, double dz) {
		cmd(mc, "/teleport " + mc.player.name + " " + (BASE[0] + 0.5 + dx) + " " + BASE[1] + " " + (BASE[2] + 0.5 + dz));
	}

	private static boolean atBase(Minecraft mc) {
		return Math.abs(mc.player.x - (BASE[0] + 0.5)) < 1 && Math.abs(mc.player.z - (BASE[2] + 0.5)) < 1;
	}

	private static void use(Minecraft mc, int[] rel) {
		int[] p = pos(rel);
		mc.interactionManager.interactBlock(mc.player, mc.world, mc.player.inventory.getSelectedItem(), p[0], p[1], p[2], 1);
	}

	private static String slots(ScreenHandler h, int n) {
		StringBuilder b = new StringBuilder();
		int filled = 0;
		for (int i = 0; i < Math.min(n, h.slots.size()); i++) {
			ItemStack s = h.slots.get(i).getStack();
			if (s != null) {
				filled++;
				b.append(i).append('=').append(s.itemId).append('x').append(s.count).append(' ');
			}
		}
		return filled + " filled: " + b.toString().trim();
	}

	private static ScreenHandler handler(Minecraft mc) {
		return mc.currentScreen instanceof HandledScreen hs ? hs.handler : null;
	}

	private static FurnaceBlockEntity furnace(Minecraft mc) {
		ScreenHandler h = handler(mc);
		return h != null && WarmOpen.machineInventory(h, mc.player) instanceof FurnaceBlockEntity f ? f : null;
	}

	private static String furnaceState(FurnaceBlockEntity f) {
		ItemStack in = f.getStack(0), fuel = f.getStack(1), out = f.getStack(2);
		return String.format("cook=%d burn=%d in=%d fuel=%d out=%d", f.cookTime, f.burnTime, in == null ? 0 : in.count,
			fuel == null ? 0 : fuel.count, out == null ? 0 : out.count);
	}

	private static void markBytes() {
		bytesMark = WarmClient.bytesReceived;
		bytesMarkTick = WarmClient.tickNow();
	}

	private static void logBytes(String what) {
		long b = WarmClient.bytesReceived - bytesMark;
		double s = Math.max(1, WarmClient.tickNow() - bytesMarkTick) / 20.0;
		log(String.format("bytes %s: %.1f KB in %.1f s = %.2f KB/s (cache %d entries)", what, b / 1024.0, s, b / 1024.0 / s, WarmCache.size()));
	}

	// ---- one container open, measured --------------------------------------------------------------------

	private static String firstFrame;
	private static long openedAt;
	private static boolean adoptedLogged;

	/** Opens and records the first frame; then logs the adopted window and closes. */
	private static Step openAndCompare(String name, int[] rel, int slotCount) {
		return (mc, t) -> {
			if (t == 0) {
				adoptedLogged = false;
				openedAt = System.nanoTime();
				use(mc, rel);
				ScreenHandler h = handler(mc);
				FurnaceBlockEntity f = furnace(mc);
				firstFrame = h == null ? "no screen" : slots(h, slotCount) + (f != null ? " | " + furnaceState(f) : "");
				log(String.format("%s first frame (0 ms after click, %s): %s", name,
					mc.currentScreen == null ? "none" : mc.currentScreen.getClass().getSimpleName(), firstFrame));
				log(String.format("%s server truth ms=%d", name, System.currentTimeMillis()));
				return false;
			}
			ScreenHandler h = handler(mc);
			if (!adoptedLogged && h != null && h.syncId != 0) {
				adoptedLogged = true;
				log(String.format("%s server window adopted after %.0f ms", name, (System.nanoTime() - openedAt) / 1e6));
			}
			if (t == 30) {
				FurnaceBlockEntity f = furnace(mc);
				String now = h == null ? "no screen" : slots(h, slotCount) + (f != null ? " | " + furnaceState(f) : "");
				String a = firstFrame.split(" \\| ")[0], b = now.split(" \\| ")[0];
				log(String.format("%s after server sync: %s -> slots %s", name, now, a.equals(b) ? "MATCH" : "DIFFER"));
				if (mc.player != null && mc.currentScreen != null) mc.player.closeHandledScreen();
				return true;
			}
			return false;
		};
	}

	/** Baseline: time until the screen shows contents with the cache unused. */
	private static Step openBaseline(String name, int[] rel) {
		return (mc, t) -> {
			if (t == 0) {
				WarmConfig.CLIENT.openFromCache = false;
				openedAt = System.nanoTime();
				use(mc, rel);
				adoptedLogged = false;
				return false;
			}
			ScreenHandler h = handler(mc);
			if (!adoptedLogged && h != null && slots(h, 54).charAt(0) != '0') {
				adoptedLogged = true;
				log(String.format("%s BASELINE (cache off): contents visible after %.0f ms (%d ticks)", name, (System.nanoTime() - openedAt) / 1e6, t));
			}
			if (t == 40) {
				if (!adoptedLogged) log(name + " BASELINE: no contents after 40 ticks");
				WarmConfig.CLIENT.openFromCache = true;
				if (mc.currentScreen != null) mc.player.closeHandledScreen();
				return true;
			}
			return false;
		};
	}

	private static Step waitTicks(int n) {
		return (mc, t) -> t >= n;
	}

	private static Step once(java.util.function.Consumer<Minecraft> a) {
		return (mc, t) -> {
			a.accept(mc);
			return true;
		};
	}

	// ---- ComputerCraft -----------------------------------------------------------------------------------

	private static Object computer(Minecraft mc) {
		int[] p = pos(COMPUTER);
		BlockEntity be = mc.world.getBlockEntity(p[0], p[1], p[2]);
		return be != null && be.getClass().getName().contains("Computer") ? be : null;
	}

	/** {@code [shown, real]} terminal text of the computer (shown includes the predicted overlay). */
	private static String[] terminals(Object be) {
		try {
			Method get = be.getClass().getMethod("getTerminal");
			Object shown = get.invoke(be);
			Field helper = findField(be.getClass(), "m_computer");
			Object h = helper.get(be);
			Object real = findField(h.getClass(), "m_terminal").get(h);
			return new String[] {text(shown), text(real)};
		} catch (ReflectiveOperationException e) {
			return new String[] {"?", "?"};
		}
	}

	private static Field findField(Class<?> c, String name) throws NoSuchFieldException {
		for (Class<?> k = c; k != null; k = k.getSuperclass()) {
			try {
				Field f = k.getDeclaredField(name);
				f.setAccessible(true);
				return f;
			} catch (NoSuchFieldException ignored) {
			}
		}
		throw new NoSuchFieldException(name);
	}

	private static String text(Object terminal) throws ReflectiveOperationException {
		if (terminal == null) return "";
		Method h = terminal.getClass().getMethod("getHeight"), line = terminal.getClass().getMethod("getLine", int.class);
		Method cx = terminal.getClass().getMethod("getCursorX"), cy = terminal.getClass().getMethod("getCursorY");
		int n = (int) h.invoke(terminal);
		StringBuilder b = new StringBuilder();
		for (int i = 0; i < n; i++) {
			String l = ((String) line.invoke(terminal, i)).replaceAll(" +$", "");
			if (!l.isEmpty()) b.append(i).append(':').append(l).append('|');
		}
		return b.append("@").append(cx.invoke(terminal)).append(',').append(cy.invoke(terminal)).toString();
	}

	private static String cursorLine(String terminalText) {
		// The line the cursor is on, from text(): "...|@x,y"
		int at = terminalText.lastIndexOf('@');
		String[] xy = terminalText.substring(at + 1).split(",");
		String prefix = xy[1] + ":";
		for (String l : terminalText.substring(0, at).split("\\|")) if (l.startsWith(prefix)) return l.substring(prefix.length());
		return "";
	}

	private static final class TypeState {
		String expect;
		long typedAt;
		boolean shownLocal, shownServer;
	}

	private static final List<TypeState> typed = new ArrayList<>();
	private static final List<Double> serverLatencies = new ArrayList<>();
	private static final List<Double> localLatencies = new ArrayList<>();

	private static void press(Minecraft mc, char c, int key) {
		if (mc.currentScreen != null) ((ScreenKeyInvoker) mc.currentScreen).retronetwork$keyPressed(c, key);
	}

	private static int keyOf(char c) {
		if (c == ' ') return 57;
		return org.lwjgl.input.Keyboard.getKeyIndex(String.valueOf(Character.toUpperCase(c)));
	}

	/** Types {@code word} one key every 2 ticks into the open terminal; logs local and server visibility per key. */
	private static Step typeWord(String label, String word) {
		return (mc, t) -> {
			Object be = computer(mc);
			if (be == null) return true;
			if (t % 2 == 0 && t / 2 < word.length()) {
				char c = word.charAt(t / 2);
				String before = cursorLine(terminals(be)[0]);
				TypeState s = new TypeState();
				s.typedAt = System.nanoTime();
				press(mc, c, keyOf(c));
				String[] after = terminals(be);
				s.expect = cursorLine(after[0]);
				s.shownLocal = !s.expect.equals(before);
				if (!s.shownLocal) {
					String all = terminals(be)[0];
					int cx = Integer.parseInt(all.substring(all.lastIndexOf('@') + 1).split(",")[0]);
					s.expect = before + " ".repeat(Math.max(0, cx - before.length())) + c;
				}
				if (s.shownLocal) localLatencies.add((System.nanoTime() - s.typedAt) / 1e6);
				typed.add(s);
			}
			String real = cursorLine(terminals(be)[1]);
			for (TypeState s : typed) {
				if (!s.shownServer && real.startsWith(s.expect) && !s.expect.isEmpty()) {
					s.shownServer = true;
					serverLatencies.add((System.nanoTime() - s.typedAt) / 1e6);
				}
			}
			if (t >= word.length() * 2 + 40) {
				String[] tt = terminals(be);
				long local = typed.stream().filter(s -> s.shownLocal).count();
				log(String.format("%s: typed %d keys, %d shown on the frame typed, server echo median %.0f ms; shown==real now: %s; line '%s'",
					label, typed.size(), local, median(serverLatencies), tt[0].equals(tt[1]) ? "YES" : "NO", cursorLine(tt[1])));
				typed.clear();
				serverLatencies.clear();
				localLatencies.clear();
				return true;
			}
			return false;
		};
	}

	private static double median(List<Double> l) {
		if (l.isEmpty()) return -1;
		List<Double> c = new ArrayList<>(l);
		c.sort(Double::compare);
		return c.get(c.size() / 2);
	}

	private static Step key(String label, char c, int key, int waitTicks) {
		return (mc, t) -> {
			Object be = computer(mc);
			if (be == null) return true;
			if (t == 0) {
				openedAt = System.nanoTime();
				firstFrame = terminals(be)[0];
				press(mc, c, key);
				log(label + " pressed; shown now: " + cursorLine(terminals(be)[0]));
				return false;
			}
			if (t >= waitTicks) {
				String[] tt = terminals(be);
				log(String.format("%s after %d ticks: shown==real %s, line '%s'", label, t, tt[0].equals(tt[1]) ? "YES" : "NO", cursorLine(tt[1])));
				return true;
			}
			return false;
		};
	}

	// ---- script ------------------------------------------------------------------------------------------

	private static void build() {
		steps.add(once(mc -> tp(mc, 0, 0)));
		steps.add((mc, t) -> atBase(mc) && t > 5 || t > 200);
		steps.add(once(mc -> markBytes()));
		steps.add(waitTicks(100));
		steps.add(once(mc -> logBytes("arrival burst (scene: chest grid, 2 furnaces, dispenser, 4 chests nearby)")));
		steps.add(once(mc -> markBytes()));
		steps.add(waitTicks(200));
		steps.add(once(mc -> logBytes("idle at the scene, 10 s")));
		steps.add(openAndCompare("double chest", DOUBLE_A, 54));
		steps.add(waitTicks(10));
		steps.add(openAndCompare("dispenser", DISPENSER, 9));
		steps.add(waitTicks(10));
		// Furnace: open, keep open for 45 s logging the displayed state each tick.
		steps.add(openAndCompareKeep("furnace", FURNACE, 900));
		steps.add(waitTicks(10));
		// Loss and dupes: the server moves a diamond from the marker chest every 40 ticks.
		for (int i = 0; i < 3; i++) {
			steps.add(openTakeClose("marker chest #" + (i + 1), MARKER, i));
			steps.add(waitTicks(37));
		}
		// Many chests changing: the server churns 30 chests a tick while hotbar slot 8 is selected.
		steps.add(once(mc -> { markBytes(); mc.player.inventory.selectedSlot = 8; }));
		steps.add(waitTicks(400));
		steps.add(once(mc -> { logBytes("churn: 30 chests changing every tick, 20 s"); mc.player.inventory.selectedSlot = 0; }));
		steps.add(waitTicks(40));
		// Catch-up: away 15 s, back, open the second furnace on the first possible tick.
		steps.add(once(mc -> tp(mc, 20, 0)));
		steps.add(waitTicks(300));
		steps.add(once(mc -> tp(mc, 0, 0)));
		steps.add((mc, t) -> atBase(mc) || t > 200);
		steps.add(openAndCompareKeep("furnace2 catch-up", FURNACE2, 60));
		steps.add(waitTicks(10));
		// Expiry: away 40 s; the furnace's entry must be there at 25 s and gone after 30 s.
		steps.add(once(mc -> tp(mc, 20, 0)));
		steps.add((mc, t) -> {
			int[] p = pos(FURNACE2);
			if (t % 20 == 0 && t > 0) log(String.format("expiry: %d s away, entry %s", t / 20, WarmCache.get(p[0], p[1], p[2]) != null ? "PRESENT" : "gone"));
			return t >= 800;
		});
		steps.add(once(mc -> tp(mc, 0, 0)));
		steps.add((mc, t) -> atBase(mc) && t > 40 || t > 200);
		// Baselines with the cache unused.
		steps.add(openBaseline("double chest", DOUBLE_A));
		steps.add(waitTicks(10));
		steps.add(openBaseline("furnace", FURNACE2));
		steps.add(waitTicks(10));
		// ComputerCraft.
		steps.add((mc, t) -> {
			if (computer(mc) == null) {
				log("computer: none in the scene (ComputerCraft not installed?), skipped");
				index = Integer.MAX_VALUE - 1;
				return true;
			}
			if (t == 0) {
				openedAt = System.nanoTime();
				use(mc, COMPUTER);
				log("computer first frame: screen " + (mc.currentScreen == null ? "none" : mc.currentScreen.getClass().getSimpleName())
					+ ", terminal " + terminals(computer(mc))[0]);
			}
			return t >= 80;
		});
		steps.add(once(mc -> log("computer after boot: " + terminals(computer(mc))[1])));
		steps.add(typeWord("typing 'hello'", "hello"));
		steps.add(key("backspace", '\b', 14, 20));
		steps.add(key("left", (char) 0, 203, 20));
		steps.add(typeWord("typing 'p' mid-line", "p"));
		steps.add(key("enter", '\r', 28, 30));
		steps.add(once(mc -> WarmConfig.CLIENT.terminals = false));
		steps.add(typeWordBaseline("typing 'abc' (prediction off)", "abc"));
		steps.add(once(mc -> WarmConfig.CLIENT.terminals = true));
		steps.add(key("enter", '\r', 28, 30));
		steps.add(once(mc -> { if (mc.currentScreen != null) mc.setScreen(null); }));
		steps.add(once(mc -> log(String.format("totals: %d warm packets, %.1f KB, %d entries", WarmClient.packetsReceived,
			WarmClient.bytesReceived / 1024.0, WarmClient.entriesReceived))));
	}

	private static Step typeWordBaseline(String label, String word) {
		return typeWord(label, word);
	}

	private static Step openAndCompareKeep(String name, int[] rel, int keepTicks) {
		Step open = openAndCompare(name, rel, 3);
		return (mc, t) -> {
			if (t == 0) return open.tick(mc, 0) && false;
			FurnaceBlockEntity f = furnace(mc);
			if (f != null) log(String.format("C %s ms=%d %s", name, System.currentTimeMillis(), furnaceState(f)));
			ScreenHandler h = handler(mc);
			if (!adoptedLogged && h != null && h.syncId != 0) {
				adoptedLogged = true;
				log(String.format("%s server window adopted after %.0f ms", name, (System.nanoTime() - openedAt) / 1e6));
			}
			if (t >= keepTicks) {
				if (mc.currentScreen != null) mc.player.closeHandledScreen();
				return true;
			}
			return false;
		};
	}

	private static Step openTakeClose(String name, int[] rel, int round) {
		Step open = openAndCompare(name, rel, 27);
		return (mc, t) -> {
			if (t == 0) return open.tick(mc, 0) && false;
			ScreenHandler h = handler(mc);
			if (t == 12 && h != null && h.syncId != 0) {
				log(name + " after server sync: " + slots(h, 27));
				// Shift-click the first diamond stack into the player inventory.
				for (int i = 0; i < 27; i++) {
					ItemStack s = h.slots.get(i).getStack();
					if (s != null) {
						int n = s.count;
						mc.interactionManager.clickSlot(h.syncId, i, 0, true, mc.player);
						log(name + " shift-clicked slot " + i + " (" + n + ")");
						break;
					}
				}
			}
			if (t == 25) {
				if (mc.currentScreen != null) mc.player.closeHandledScreen();
				return true;
			}
			return false;
		};
	}

	// ---- driver ------------------------------------------------------------------------------------------

	public static void tick(Minecraft mc) {
		try {
			tick0(mc);
		} catch (Throwable t) {
			RetroWarm.LOGGER.error("[WBENCH] step " + index + " threw", t);
			index++;
			stepTick = 0;
		}
	}

	private static void tick0(Minecraft mc) {
		switch (stage) {
			case 0 -> {
				if (++wait > 40) {
					NetConfig.DEBUG.simulatedPing = Integer.getInteger("retronetwork.warmbench.ping", 100);
					String[] a = System.getProperty("retronetwork.warmbench.server", "localhost:25565").split(":");
					mc.setScreen(new ConnectScreen(mc, a[0], Integer.parseInt(a[1])));
					stage = 1;
					wait = 0;
				}
			}
			case 1 -> {
				if (mc.world != null && mc.world.isRemote && mc.player != null) {
					if (++wait > 140) {
						build();
						log("joined, ping " + NetConfig.DEBUG.simulatedPing + " ms, steps " + steps.size());
						stage = 2;
					}
				} else if (++wait > 20 * 240) {
					log("never got into the world");
					stage = 4;
				}
			}
			case 2 -> {
				if (mc.world == null || mc.player == null) {
					log("lost the world at step " + index);
					stage = 4;
					return;
				}
				if (index >= steps.size()) {
					stage = 3;
					wait = 0;
					return;
				}
				if (steps.get(index).tick(mc, stepTick++)) {
					index++;
					stepTick = 0;
				}
			}
			case 3 -> {
				if (++wait > 40) {
					log("done");
					if (mc.world != null) mc.world.disconnect();
					mc.setWorld(null);
					mc.setScreen(new TitleScreen());
					stage = 4;
					wait = 0;
				}
			}
			case 4 -> {
				if (++wait > 20) {
					stage = 5;
					mc.scheduleStop();
				}
			}
			default -> { }
		}
	}
}
