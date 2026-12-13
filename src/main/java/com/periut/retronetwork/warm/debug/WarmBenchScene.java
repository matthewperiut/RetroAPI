package com.periut.retronetwork.warm.debug;

/** The warm bench's scene, shared by both halves: positions relative to the base, where the player stands. */
final class WarmBenchScene {

	private WarmBenchScene() {}

	static final int[] DOUBLE_A = {2, 0, -1}, DOUBLE_B = {2, 0, 0}, FURNACE = {-2, 0, 0}, FURNACE2 = {-2, 0, -2},
		DISPENSER = {0, 0, 2}, MARKER = {-2, 0, 2}, SINK = {2, 0, 2}, COMPUTER = {0, 0, -2};

	static int[] base() {
		String[] a = System.getProperty("retronetwork.warmbench.base", "200,100,200").split(",");
		return new int[] {Integer.parseInt(a[0].trim()), Integer.parseInt(a[1].trim()), Integer.parseInt(a[2].trim())};
	}
}
