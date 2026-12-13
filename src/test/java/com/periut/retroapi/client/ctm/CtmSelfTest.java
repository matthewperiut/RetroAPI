package com.periut.retroapi.client.ctm;

import java.util.HashSet;
import java.util.List;
import java.util.Properties;
import java.util.Set;

import static com.periut.retroapi.client.ctm.CtmTable.*;

/**
 * Offline check of connected textures' pure parts: the neighbour-mask to tile table (OptiFine's 47-tile
 * numbering) and the {@code .properties} parsing. Plain {@code main}, no game.
 */
public final class CtmSelfTest {
	private static int checks;

	private static void check(String name, boolean ok) {
		checks++;
		if (!ok) {
			System.err.println("FAIL: " + name);
			System.exit(1);
		}
	}

	private static CtmSpec spec(String file, String... kv) {
		Properties p = new Properties();
		for (int i = 0; i + 1 < kv.length; i += 2) p.setProperty(kv[i], kv[i + 1]);
		return CtmSpec.parse(file, p);
	}

	public static void main(String[] args) {
		// --- the 47-tile table
		check("alone", ctm(0) == 0);
		check("left only", ctm(LEFT) == 3);
		check("right only", ctm(RIGHT) == 1);
		check("left+right", ctm(LEFT | RIGHT) == 2);
		check("down only", ctm(DOWN) == 12);
		check("up only", ctm(UP) == 36);
		check("down+up", ctm(DOWN | UP) == 24);
		check("all edges, no corners", ctm(LEFT | RIGHT | DOWN | UP) == 46);
		check("all edges and corners", ctm(0xFF) == 26);
		check("right+down, corner open", ctm(RIGHT | DOWN) == 4);
		check("right+down, corner joined", ctm(RIGHT | DOWN | DOWN_RIGHT) == 13);
		check("three edges, both corners", ctm(LEFT | RIGHT | DOWN | DOWN_LEFT | DOWN_RIGHT) == 14);
		check("three edges, no corners", ctm(LEFT | RIGHT | DOWN) == 7);
		check("all edges, one corner missing", ctm(0xFF & ~UP_LEFT) == 45);
		Set<Integer> seen = new HashSet<>();
		for (int mask = 0; mask < 256; mask++) {
			int tile = ctm(mask);
			check("tile in range for " + mask, tile >= 0 && tile <= 46);
			seen.add(tile);
			// A corner only counts when both edges beside it connect.
			int effective = mask & 0x0F;
			if ((mask & UP) != 0 && (mask & LEFT) != 0) effective |= mask & UP_LEFT;
			if ((mask & UP) != 0 && (mask & RIGHT) != 0) effective |= mask & UP_RIGHT;
			if ((mask & DOWN) != 0 && (mask & LEFT) != 0) effective |= mask & DOWN_LEFT;
			if ((mask & DOWN) != 0 && (mask & RIGHT) != 0) effective |= mask & DOWN_RIGHT;
			check("stray corner ignored for " + mask, ctm(mask) == ctm(effective));
		}
		check("all 47 tiles reachable", seen.size() == 47);

		// --- horizontal / vertical
		check("line alone", line(false, false) == 3);
		check("line middle", line(true, true) == 1);
		check("line right end", line(true, false) == 2);
		check("line left end", line(false, true) == 0);

		// --- properties
		CtmSpec glass = spec("glass", "matchBlocks", "glass", "method", "ctm", "tiles", "0-46");
		check("glass valid", glass.error == null);
		check("glass method", glass.method == CtmSpec.CTM);
		check("glass tiles", glass.tiles.size() == 47 && glass.tiles.get(46).equals("46"));
		check("glass faces", glass.faces == CtmSpec.FACES_ALL);
		check("glass connect", glass.connect == CtmSpec.CONNECT_BLOCK);
		check("glass blocks", glass.matchBlocks.equals(List.of("glass")));

		CtmSpec faces = spec("x", "matchBlocks", "stone", "method", "fixed", "tiles", "a", "faces", "top bottom north");
		check("faces mask", faces.faces == (1 | 2 | 4) && faces.error == null);
		check("sides mask", spec("x", "method", "fixed", "tiles", "a", "faces", "sides").faces == 0x3C);
		check("east/west", spec("x", "method", "fixed", "tiles", "a", "faces", "west,east").faces == (16 | 32));

		CtmSpec meta = spec("x", "matchBlocks", "wool", "method", "fixed", "tiles", "a", "metadata", "1 3-4");
		check("metadata bits", meta.metadata == ((1 << 1) | (1 << 3) | (1 << 4)));

		CtmSpec named = spec("x", "matchBlocks", "glass", "method", "horizontal", "tiles", "0-1 <default> ./end");
		check("tile names kept", named.tiles.equals(List.of("0", "1", "<default>", "./end")) && named.error == null);

		check("implied block_", spec("block_glass", "method", "fixed", "tiles", "a").matchBlocks.equals(List.of("glass")));
		check("implied legacy block id", spec("block20a", "method", "fixed", "tiles", "a").matchBlocks.equals(List.of("20")));
		CtmSpec terrain = spec("terrain192", "method", "fixed", "tiles", "a");
		check("implied legacy terrain", terrain.matchTiles.equals(List.of("#192")) && terrain.connect == CtmSpec.CONNECT_TILE);
		CtmSpec tileName = spec("sandstone", "method", "top", "tiles", "a");
		check("implied tile name", tileName.matchTiles.equals(List.of("sandstone")) && tileName.connect == CtmSpec.CONNECT_TILE);

		check("connect=state", spec("x", "matchBlocks", "a", "method", "fixed", "tiles", "a", "connect", "state").connect == CtmSpec.CONNECT_STATE);
		check("innerSeams", spec("x", "matchBlocks", "a", "method", "fixed", "tiles", "a", "innerSeams", "true").innerSeams);
		check("h+v", spec("x", "matchBlocks", "a", "method", "horizontal+vertical", "tiles", "0-6").method == CtmSpec.HORIZONTAL_VERTICAL);
		check("h+v needs 7", spec("x", "matchBlocks", "a", "method", "horizontal+vertical", "tiles", "0-5").error != null);
		check("horizontal needs 4", spec("x", "matchBlocks", "a", "method", "horizontal", "tiles", "0-2").error != null);
		check("ctm needs 47", spec("x", "matchBlocks", "a", "method", "ctm", "tiles", "0-45").error != null);
		check("ctm_compact unsupported", spec("x", "matchBlocks", "a", "method", "ctm_compact", "tiles", "0-4").error != null);
		check("overlay unsupported", spec("x", "matchBlocks", "a", "method", "overlay", "tiles", "0-16").error != null);
		CtmSpec repeat = spec("x", "matchBlocks", "a", "method", "repeat", "tiles", "0-3", "width", "2", "height", "2");
		check("repeat", repeat.error == null && repeat.width == 2 && repeat.height == 2);
		check("repeat size", spec("x", "matchBlocks", "a", "method", "repeat", "tiles", "0-2", "width", "2", "height", "2").error != null);
		CtmSpec random = spec("x", "matchBlocks", "a", "method", "random", "tiles", "0-2", "weights", "1 2 3", "symmetry", "opposite");
		check("random", random.error == null && random.weights.length == 3 && random.symmetry == CtmSpec.SYMMETRY_OPPOSITE);
		check("weights mismatch", spec("x", "matchBlocks", "a", "method", "random", "tiles", "0-2", "weights", "1 2").error != null);

		// OptiFine 1.2.5 sheet defaults
		CtmSpec legacy = spec("glass", "matchBlocks", "glass", "source", "/ctm.png");
		check("legacy ctm defaults", legacy.error == null && legacy.tiles.size() == 47 && legacy.tiles.get(12).equals("16")
			&& legacy.tiles.get(46).equals("58"));
		CtmSpec legacyH = spec("bookshelf", "matchBlocks", "bookshelf", "method", "horizontal", "source", "/ctm.png");
		check("legacy horizontal defaults", legacyH.tiles.equals(List.of("12", "13", "14", "15")));
		check("legacy top default", spec("s", "matchBlocks", "sandstone", "method", "top", "source", "/ctm.png").tiles.equals(List.of("66")));
		check("connectBlocks", spec("p", "matchBlocks", "glass_pane", "connectBlocks", "glass", "method", "fixed", "tiles", "a")
			.connectBlocks.equals(List.of("glass")));

		System.out.println("CtmSelfTest: " + checks + " checks passed");
	}
}
