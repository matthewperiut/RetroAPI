package com.periut.retroapi.client.ctm;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Properties;

/**
 * One connected-texture {@code .properties} file, parsed but not resolved: block and tile names are still
 * strings. Pure Java (no game classes), so the offline self-check can run it. {@link CtmLoader} resolves it
 * into a {@link CtmRule}.
 *
 * <p>The keys are OptiFine's, as Continuity reads them: {@code method, matchBlocks, matchTiles, tiles, faces,
 * connect, innerSeams, metadata, weights, symmetry, width, height}; plus OptiFine 1.2.5's {@code source}
 * (tiles are indices into that 16x16 sheet) and RetroAPI's {@code connectBlocks} (more block names that count
 * as "the same block" for {@code connect=block}, e.g. glass panes joining glass).
 */
public final class CtmSpec {
	public static final int CTM = 1, HORIZONTAL = 2, VERTICAL = 3, HORIZONTAL_VERTICAL = 4, VERTICAL_HORIZONTAL = 5,
		TOP = 6, RANDOM = 7, REPEAT = 8, FIXED = 9;
	public static final int CONNECT_BLOCK = 1, CONNECT_TILE = 2, CONNECT_STATE = 3;
	/** Face bits by vanilla face index: 0 bottom, 1 top, 2 north (-Z), 3 south (+Z), 4 west (-X), 5 east (+X). */
	public static final int FACES_ALL = 0x3F, FACES_SIDES = 0x3C;
	public static final int SYMMETRY_NONE = 1, SYMMETRY_OPPOSITE = 2, SYMMETRY_ALL = 6;

	public final String name;
	public int method;
	/** Raw method name, kept for the "unsupported" log line. */
	public String methodName;
	public final List<String> matchBlocks = new ArrayList<>();
	public final List<String> matchTiles = new ArrayList<>();
	public final List<String> connectBlocks = new ArrayList<>();
	/** Tile references: numbers become their own entry ("0".."46"), names stay as written. */
	public final List<String> tiles = new ArrayList<>();
	public int faces = FACES_ALL;
	/** 0 = not given (the loader picks block or tile from what is matched). */
	public int connect;
	public boolean innerSeams;
	/** Bit per meta 0..15; 0xFFFF when not given. */
	public int metadata = 0xFFFF;
	public int[] weights;
	public int symmetry = SYMMETRY_NONE;
	public int width, height;
	/** OptiFine 1.2.5 sheet ({@code source=/ctm.png}): tiles are its 16x16 grid indices. Null for modern files. */
	public String source;
	/** Why the file was rejected, or null. */
	public String error;

	private CtmSpec(String name) {
		this.name = name;
	}

	/**
	 * Parses a properties file.
	 *
	 * @param fileName the file's name without {@code .properties}; a file that names nothing to match is
	 *                 matched by it, as OptiFine does ({@code block_<name>} or {@code block<id>} = a block,
	 *                 {@code terrain<n>} = a sprite index, anything else = a tile name)
	 */
	public static CtmSpec parse(String fileName, Properties props) {
		CtmSpec spec = new CtmSpec(fileName);
		String method = get(props, "method");
		spec.methodName = method == null ? "ctm" : method;
		spec.method = parseMethod(spec.methodName);
		split(get(props, "matchBlocks"), spec.matchBlocks);
		split(get(props, "matchTiles"), spec.matchTiles);
		split(get(props, "connectBlocks"), spec.connectBlocks);
		spec.source = get(props, "source");
		for (String token : tokens(get(props, "tiles"))) {
			int dash = token.indexOf('-');
			if (dash > 0 && isNumber(token.substring(0, dash)) && isNumber(token.substring(dash + 1))) {
				int from = Integer.parseInt(token.substring(0, dash)), to = Integer.parseInt(token.substring(dash + 1));
				for (int i = from; i <= to; i++) spec.tiles.add(Integer.toString(i));
			} else {
				spec.tiles.add(token);
			}
		}
		String faces = get(props, "faces");
		if (faces != null) {
			spec.faces = 0;
			for (String face : tokens(faces)) spec.faces |= parseFace(face);
		}
		String connect = get(props, "connect");
		if (connect != null) {
			switch (connect.toLowerCase(Locale.ROOT)) {
				case "block" -> spec.connect = CONNECT_BLOCK;
				case "tile" -> spec.connect = CONNECT_TILE;
				case "state" -> spec.connect = CONNECT_STATE;
				default -> spec.connect = 0;
			}
		}
		spec.innerSeams = "true".equalsIgnoreCase(get(props, "innerSeams"));
		String metadata = get(props, "metadata");
		if (metadata != null) {
			int[] metas = parseInts(metadata);
			spec.metadata = 0;
			for (int m : metas) if (m >= 0 && m < 16) spec.metadata |= 1 << m;
		}
		String weights = get(props, "weights");
		if (weights != null) spec.weights = parseInts(weights);
		String symmetry = get(props, "symmetry");
		if ("opposite".equalsIgnoreCase(symmetry)) spec.symmetry = SYMMETRY_OPPOSITE;
		else if ("all".equalsIgnoreCase(symmetry)) spec.symmetry = SYMMETRY_ALL;
		spec.width = parseInt(get(props, "width"));
		spec.height = parseInt(get(props, "height"));

		// Nothing to match: the file name says what (OptiFine's rule).
		if (spec.matchBlocks.isEmpty() && spec.matchTiles.isEmpty()) {
			String n = fileName.toLowerCase(Locale.ROOT);
			if (n.startsWith("block_")) {
				spec.matchBlocks.add(n.substring("block_".length()));
			} else if (n.startsWith("block") && n.length() > 5 && Character.isDigit(n.charAt(5))) {
				spec.matchBlocks.add(leadingNumber(n.substring(5)));
			} else if (n.startsWith("terrain") && n.length() > 7 && Character.isDigit(n.charAt(7))) {
				spec.matchTiles.add("#" + leadingNumber(n.substring(7)));
			} else {
				spec.matchTiles.add(n);
			}
		}
		if (spec.connect == 0) {
			spec.connect = !spec.matchBlocks.isEmpty() ? CONNECT_BLOCK : CONNECT_TILE;
		}
		spec.error = spec.validate();
		return spec;
	}

	/** The fewest tiles a method needs, or -1 if the method is not supported. */
	public static int tilesNeeded(int method) {
		return switch (method) {
			case CTM -> 47;
			case HORIZONTAL, VERTICAL -> 4;
			case HORIZONTAL_VERTICAL, VERTICAL_HORIZONTAL -> 7;
			case TOP, FIXED, RANDOM, REPEAT -> 1;
			default -> -1;
		};
	}

	private String validate() {
		int needed = tilesNeeded(method);
		if (needed < 0) return "unsupported method '" + methodName + "'";
		if (tiles.isEmpty() && source != null) {
			// OptiFine 1.2.5's defaults on its ctm.png sheet.
			String defaults = switch (method) {
				case CTM -> "0-11 16-27 32-43 48-58";
				case HORIZONTAL -> "12-15";
				case TOP -> "66";
				default -> null;
			};
			if (defaults != null) {
				for (String token : tokens(defaults)) {
					int dash = token.indexOf('-');
					int from = Integer.parseInt(dash < 0 ? token : token.substring(0, dash));
					int to = dash < 0 ? from : Integer.parseInt(token.substring(dash + 1));
					for (int i = from; i <= to; i++) tiles.add(Integer.toString(i));
				}
			}
		}
		if (tiles.size() < needed) return "method " + methodName + " needs " + needed + " tiles, has " + tiles.size();
		if (method == REPEAT && (width <= 0 || height <= 0 || tiles.size() < width * height)) {
			return "repeat needs width x height tiles";
		}
		if (method == RANDOM && weights != null && weights.length != tiles.size()) {
			return "weights and tiles differ in count";
		}
		if (faces == 0) return "no faces";
		if (metadata == 0) return "no metadata";
		return null;
	}

	static int parseMethod(String method) {
		return switch (method.trim().toLowerCase(Locale.ROOT)) {
			case "ctm" -> CTM;
			case "horizontal" -> HORIZONTAL;
			case "vertical" -> VERTICAL;
			case "horizontal+vertical", "h+v" -> HORIZONTAL_VERTICAL;
			case "vertical+horizontal", "v+h" -> VERTICAL_HORIZONTAL;
			case "top" -> TOP;
			case "random" -> RANDOM;
			case "repeat", "pattern" -> REPEAT;
			case "fixed", "static" -> FIXED;
			default -> 0;
		};
	}

	static int parseFace(String face) {
		return switch (face.toLowerCase(Locale.ROOT)) {
			case "bottom", "down" -> 1;
			case "top", "up" -> 2;
			case "north" -> 4;
			case "south" -> 8;
			case "west" -> 16;
			case "east" -> 32;
			case "sides" -> FACES_SIDES;
			case "all" -> FACES_ALL;
			default -> 0;
		};
	}

	private static String get(Properties props, String key) {
		String value = props.getProperty(key);
		if (value == null) return null;
		value = value.trim();
		return value.isEmpty() ? null : value;
	}

	private static void split(String value, List<String> into) {
		into.addAll(tokens(value));
	}

	static List<String> tokens(String value) {
		List<String> out = new ArrayList<>();
		if (value == null) return out;
		for (String token : value.split("[\\s,]+")) {
			if (!token.isEmpty()) out.add(token);
		}
		return out;
	}

	/** Numbers and ranges ({@code 0-3 7}); anything else is skipped. */
	static int[] parseInts(String value) {
		List<Integer> list = new ArrayList<>();
		for (String token : tokens(value)) {
			int dash = token.indexOf('-');
			if (dash > 0 && isNumber(token.substring(0, dash)) && isNumber(token.substring(dash + 1))) {
				for (int i = Integer.parseInt(token.substring(0, dash)); i <= Integer.parseInt(token.substring(dash + 1)); i++) list.add(i);
			} else if (isNumber(token)) {
				list.add(Integer.parseInt(token));
			}
		}
		int[] out = new int[list.size()];
		for (int i = 0; i < out.length; i++) out[i] = list.get(i);
		return out;
	}

	private static int parseInt(String value) {
		return value != null && isNumber(value) ? Integer.parseInt(value) : 0;
	}

	static boolean isNumber(String s) {
		if (s.isEmpty() || s.length() > 9) return false;
		for (int i = 0; i < s.length(); i++) if (!Character.isDigit(s.charAt(i))) return false;
		return true;
	}

	private static String leadingNumber(String s) {
		int end = 0;
		while (end < s.length() && Character.isDigit(s.charAt(end))) end++;
		return s.substring(0, end);
	}
}
