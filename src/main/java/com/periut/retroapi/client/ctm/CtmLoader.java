package com.periut.retroapi.client.ctm;

import com.periut.retroapi.RetroAPI;
import com.periut.retroapi.client.model.VanillaTextureNames;
import com.periut.retroapi.mixin.client.ctm.ZippedTexturePackAccessor;
import com.periut.retroapi.register.block.RetroTexture;
import com.periut.retroapi.register.block.RetroTextures;
import com.periut.retroapi.registry.BlockRegistration;
import com.periut.retroapi.registry.RetroRegistry;
import com.periut.retroapi.tag.VanillaBlockNames;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resource.pack.TexturePack;
import net.minecraft.client.resource.pack.ZippedTexturePack;
import net.ornithemc.osl.core.api.util.NamespacedIdentifiers;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Finds every connected-texture {@code .properties} file and resolves it into a {@link RetroCtm.Entry}: block
 * names to blocks, tile names to terrain sprites. Runs on the client thread each time the terrain atlas is
 * composited (game load, texture-pack switch), right before the sprites are drawn, so the tile textures it
 * registers are drawn in that same composite.
 *
 * <p>Where files are found, lowest priority first (a later rule for the same block and face wins):
 * <ol>
 *   <li>RetroAPI's own {@code assets/minecraft/retroapi/ctm/} (OptiFine 1.2.5's defaults on its
 *       {@code ctm.png}: glass, glass panes, bookshelves, sandstone);</li>
 *   <li>every other mod's {@code assets/<ns>/optifine/ctm/**} and {@code assets/<ns>/retroapi/ctm/**};</li>
 *   <li>the selected texture pack (zip): the same folders, plus OptiFine 1.2.5's root {@code ctm/} folder.
 *       A pack's {@code /ctm.png} also replaces the built-in sheet, so an HD pack's glass stays HD.</li>
 * </ol>
 *
 * <p>Tiles become ordinary terrain sprites through {@link RetroTextures}, so a connected face is the same
 * quad with a different sprite index; the image comes from {@link #tileImage}.
 */
@Environment(EnvType.CLIENT)
public final class CtmLoader {
	private CtmLoader() {}

	private static final String BUILTIN_SHEET = "/assets/retroapi/ctm/ctm.png";

	/** Tile source key to its sprite, kept across reloads so a reload reuses slots instead of adding more. */
	private static final Map<String, RetroTexture> TILE_TEXTURES = new HashMap<>();
	/** The pixels for each tile sprite, read by AtlasExpander. Replaced on each load. */
	private static volatile Map<RetroTexture, BufferedImage> tileImages = new IdentityHashMap<>();
	private static int tileCounter;

	/** The image for a connected-texture tile sprite, or null if the sprite is not one. */
	public static BufferedImage tileImage(RetroTexture tex) {
		return tileImages.get(tex);
	}

	/** Where a properties file came from, so its relative tile paths can be read. */
	private interface Container {
		InputStream open(String path) throws IOException;
		String key();
	}

	private record Found(int priority, String sortKey, String name, Container dir, String file) {}

	/** (Re)loads every rule. Client thread; called by the atlas compositor before it draws sprites. */
	public static void reload() {
		if (!RetroCtm.SUPPORTED) {
			return;
		}
		long start = System.nanoTime();
		List<Found> found = new ArrayList<>();
		try {
			scanMods(found);
			scanPack(found);
		} catch (Throwable t) {
			RetroAPI.LOGGER.warn("Connected textures: could not scan for rules", t);
		}
		found.sort((a, b) -> a.priority != b.priority ? Integer.compare(a.priority, b.priority) : a.sortKey.compareTo(b.sortKey));

		Map<RetroTexture, BufferedImage> images = new IdentityHashMap<>();
		Map<String, BufferedImage> sheets = new HashMap<>();
		List<RetroCtm.Entry> entries = new ArrayList<>();
		List<RetroEdges.Entry> edges = new ArrayList<>();
		int rejected = 0;
		for (Found f : found) {
			try (InputStream in = f.dir.open(f.file)) {
				if (in == null) continue;
				Properties props = new Properties();
				props.load(in);
				String base = f.file.substring(f.file.lastIndexOf('/') + 1);
				CtmSpec spec = CtmSpec.parse(base.substring(0, base.length() - ".properties".length()), props);
				if (f.sortKey.contains("/retroapi/edges/")) {
					RetroEdges.Entry edge = resolveEdges(spec, props);
					if (edge != null) edges.add(edge);
					else rejected++;
					continue;
				}
				RetroCtm.Entry entry = spec.error == null ? resolve(spec, f, images, sheets) : null;
				if (entry == null) {
					rejected++;
					RetroAPI.LOGGER.debug("Connected textures: skipped {} ({})", f.sortKey, spec.error != null ? spec.error : "nothing it names exists");
					continue;
				}
				entries.add(entry);
			} catch (Exception e) {
				rejected++;
				RetroAPI.LOGGER.warn("Connected textures: could not read {}", f.sortKey, e);
			}
		}
		tileImages = images;
		RetroCtm.setEntries(entries);
		RetroEdges.setEntries(edges);
		RetroAPI.LOGGER.info("Connected textures: {} rule(s), {} edge rule(s) from {} file(s) ({} skipped), {} tile sprite(s), in {} ms",
			entries.size(), edges.size(), found.size(), rejected, images.size(), (System.nanoTime() - start) / 1_000_000L);
	}

	// ------------------------------------------------------------------------------------------- scanning

	private static void scanMods(List<Found> found) {
		for (ModContainer mod : FabricLoader.getInstance().getAllMods()) {
			int priority = RetroCtm.MOD_ID.equals(mod.getMetadata().getId()) ? 0 : 1;
			for (Path root : mod.getRootPaths()) {
				Path assets = root.resolve("assets");
				if (!Files.isDirectory(assets)) continue;
				try (Stream<Path> namespaces = Files.list(assets)) {
					for (Path ns : (Iterable<Path>) namespaces::iterator) {
						for (String sub : new String[]{"retroapi/ctm", "optifine/ctm", "retroapi/edges"}) {
							Path dir = ns.resolve(sub);
							if (!Files.isDirectory(dir)) continue;
							try (Stream<Path> files = Files.walk(dir)) {
								for (Path file : (Iterable<Path>) files::iterator) {
									String name = file.getFileName().toString();
									if (!name.endsWith(".properties")) continue;
									Path parent = file.getParent();
									Container c = new Container() {
										@Override
										public InputStream open(String path) throws IOException {
											if (path.startsWith("/")) {
												Path abs = root.resolve(path.substring(1));
												return Files.isRegularFile(abs) ? Files.newInputStream(abs) : null;
											}
											Path rel = parent.resolve(path);
											return Files.isRegularFile(rel) ? Files.newInputStream(rel) : null;
										}

										@Override
										public String key() {
											return "mod:" + mod.getMetadata().getId() + ":" + root.relativize(parent);
										}
									};
									found.add(new Found(priority, mod.getMetadata().getId() + ":" + root.relativize(file), name, c, name));
								}
							}
						}
					}
				} catch (IOException e) {
					RetroAPI.LOGGER.warn("Connected textures: could not scan mod {}", mod.getMetadata().getId(), e);
				}
			}
		}
	}

	private static TexturePack selectedPack() {
		Object game = FabricLoader.getInstance().getGameInstance();
		if (!(game instanceof Minecraft minecraft) || minecraft.texturePacks == null) return null;
		return minecraft.texturePacks.selected;
	}

	private static void scanPack(List<Found> found) {
		TexturePack pack = selectedPack();
		if (!(pack instanceof ZippedTexturePack)) return;
		ZipFile zip = ((ZippedTexturePackAccessor) pack).retroapi$getZip();
		if (zip == null) return;
		Enumeration<? extends ZipEntry> e = zip.entries();
		while (e.hasMoreElements()) {
			String name = e.nextElement().getName();
			if (!name.endsWith(".properties")) continue;
			boolean modern = name.startsWith("assets/") && (name.contains("/optifine/ctm/") || name.contains("/retroapi/ctm/") || name.contains("/retroapi/edges/"));
			if (!modern && !name.startsWith("ctm/")) continue;
			String dir = name.substring(0, name.lastIndexOf('/') + 1);
			Container c = new Container() {
				@Override
				public InputStream open(String path) throws IOException {
					String full = path.startsWith("/") ? path.substring(1) : dir + path;
					ZipEntry entry = zip.getEntry(full);
					return entry == null ? null : zip.getInputStream(entry);
				}

				@Override
				public String key() {
					return "pack:" + dir;
				}
			};
			found.add(new Found(2, "pack:" + name, name, c, name.substring(dir.length())));
		}
	}

	// ------------------------------------------------------------------------------------------- resolving

	/** An edges file: what it matches (as a connected-texture file would) and its four widths. */
	private static RetroEdges.Entry resolveEdges(CtmSpec spec, Properties props) {
		List<Block> blocks = new ArrayList<>();
		List<Integer> blockMetas = new ArrayList<>();
		resolveBlocks(spec, blocks, blockMetas);
		List<RetroTexture> tiles = new ArrayList<>();
		for (String token : spec.matchTiles) {
			RetroTexture tex = resolveSprite(token);
			if (tex != null) tiles.add(tex);
		}
		if (blocks.isEmpty() && tiles.isEmpty()) return null;
		int all = edge(props, "all", 0);
		int packed = RetroEdges.pack(edge(props, "top", all), edge(props, "bottom", all), edge(props, "left", all), edge(props, "right", all));
		if (packed == 0) return null;
		int[] metas = new int[blockMetas.size()];
		for (int i = 0; i < metas.length; i++) metas[i] = blockMetas.get(i);
		return new RetroEdges.Entry(blocks.toArray(new Block[0]), metas, spec.metadata, spec.faces, tiles.toArray(new RetroTexture[0]), packed);
	}

	private static int edge(Properties props, String key, int fallback) {
		String v = props.getProperty(key);
		return v != null && CtmSpec.isNumber(v.trim()) ? Integer.parseInt(v.trim()) : fallback;
	}

	private static RetroCtm.Entry resolve(CtmSpec spec, Found f, Map<RetroTexture, BufferedImage> images,
			Map<String, BufferedImage> sheets) throws IOException {
		List<Block> blocks = new ArrayList<>();
		List<Integer> blockMetas = new ArrayList<>();
		resolveBlocks(spec, blocks, blockMetas);
		List<RetroTexture> matchTiles = new ArrayList<>();
		for (String token : spec.matchTiles) {
			RetroTexture tex = resolveSprite(token);
			if (tex != null) matchTiles.add(tex);
		}
		return resolveRest(spec, f, images, sheets, blocks, blockMetas, matchTiles);
	}

	private static void resolveBlocks(CtmSpec spec, List<Block> blocks, List<Integer> blockMetas) {
		for (String token : spec.matchBlocks) {
			int metas = 0xFFFF;
			String name = token;
			// name[:meta,meta] or ns:name[:prop=value...]; properties have no beta meaning and are dropped.
			String[] parts = token.split(":");
			List<String> nameParts = new ArrayList<>();
			for (String part : parts) {
				if (part.contains("=")) continue;
				if (!nameParts.isEmpty() && part.matches("[0-9,\\-]+")) {
					metas = 0;
					for (int m : CtmSpec.parseInts(part.replace(',', ' '))) if (m >= 0 && m < 16) metas |= 1 << m;
					continue;
				}
				nameParts.add(part);
			}
			name = String.join(":", nameParts);
			Block block = resolveBlock(name);
			if (block != null) {
				blocks.add(block);
				blockMetas.add(metas);
			}
		}
	}

	private static RetroCtm.Entry resolveRest(CtmSpec spec, Found f, Map<RetroTexture, BufferedImage> images,
			Map<String, BufferedImage> sheets, List<Block> blocks, List<Integer> blockMetas, List<RetroTexture> matchTiles)
			throws IOException {
		if (blocks.isEmpty() && matchTiles.isEmpty()) return null;

		List<Block> connectBlocks = new ArrayList<>();
		for (String token : spec.connectBlocks) {
			Block block = resolveBlock(token);
			if (block != null) connectBlocks.add(block);
		}

		BufferedImage sheet = null;
		if (spec.source != null) {
			sheet = sheets.get(spec.source);
			if (sheet == null) {
				sheet = readSheet(spec.source, f.dir);
				if (sheet == null) {
					RetroAPI.LOGGER.warn("Connected textures: {} names source {}, which is missing", f.sortKey, spec.source);
					return null;
				}
				sheets.put(spec.source, sheet);
			}
		}
		RetroTexture[] tiles = new RetroTexture[spec.tiles.size()];
		for (int i = 0; i < tiles.length; i++) {
			String token = spec.tiles.get(i);
			if (token.equals("<default>") || token.equals("<skip>")) {
				continue;   // null: the face keeps its own sprite
			}
			RetroTexture tex = sheet != null && CtmSpec.isNumber(token)
				? sheetTile(spec.source, sheet, Integer.parseInt(token), images)
				: tile(token, f, images);
			if (tex == null) {
				RetroAPI.LOGGER.warn("Connected textures: {} tile '{}' not found", f.sortKey, token);
				return null;
			}
			tiles[i] = tex;
		}
		int[] metaMasks = new int[blockMetas.size()];
		for (int i = 0; i < metaMasks.length; i++) metaMasks[i] = blockMetas.get(i);
		return new RetroCtm.Entry(spec, blocks.toArray(new Block[0]), metaMasks, matchTiles.toArray(new RetroTexture[0]),
			connectBlocks.toArray(new Block[0]), tiles);
	}

	/** {@code glass}, {@code minecraft:glass}, {@code 20}, {@code mod:block}, or a mod block's bare path ({@code glass_pane}). */
	static Block resolveBlock(String name) {
		name = name.trim().toLowerCase(Locale.ROOT);
		if (name.isEmpty()) return null;
		if (CtmSpec.isNumber(name)) {
			int id = Integer.parseInt(name);
			return id > 0 && id < Block.BLOCKS.length ? Block.BLOCKS[id] : null;
		}
		if (name.equals("thin_glass") || name.equals("minecraft:thin_glass")) name = "glass_pane";
		int colon = name.indexOf(':');
		if (colon < 0 || name.startsWith("minecraft:")) {
			Block vanilla = VanillaBlockNames.resolve(name);
			if (vanilla != null) return vanilla;
		}
		if (colon >= 0 && !name.startsWith("minecraft:")) {
			return RetroRegistry.getBlockByStringId(name);
		}
		// A modern block beta lacks (glass_pane, iron_bars): the mod block of that name, if one is registered.
		String path = colon < 0 ? name : name.substring(colon + 1);
		for (BlockRegistration reg : RetroRegistry.getBlocks()) {
			if (reg.getId().identifier().equals(path)) return reg.getBlock();
		}
		return null;
	}

	/** A sprite by name: {@code #49} (raw index), {@code glass}, {@code minecraft:block/glass}, {@code mod:block/x}. */
	private static RetroTexture resolveSprite(String token) {
		String t = token.trim();
		if (t.startsWith("#") && CtmSpec.isNumber(t.substring(1))) {
			int sprite = Integer.parseInt(t.substring(1));
			return RetroTextures.vanillaTexture(NamespacedIdentifiers.from("minecraft", "sprite_" + sprite), sprite);
		}
		String ns = "minecraft", path = t.toLowerCase(Locale.ROOT);
		int colon = path.indexOf(':');
		if (colon >= 0) {
			ns = path.substring(0, colon);
			path = path.substring(colon + 1);
		}
		if (path.startsWith("textures/")) path = path.substring("textures/".length());
		if (path.endsWith(".png")) path = path.substring(0, path.length() - 4);
		String bare = path.startsWith("block/") ? path.substring(6) : path.startsWith("blocks/") ? path.substring(7) : path;
		if (ns.equals("minecraft")) {
			Integer sprite = VanillaTextureNames.blockSprite(bare);
			if (sprite != null) return RetroTextures.vanillaTexture(NamespacedIdentifiers.from("minecraft", bare), sprite);
		}
		try {
			return RetroTextures.findBlockTexture(NamespacedIdentifiers.from(ns, bare));
		} catch (RuntimeException e) {
			return null;
		}
	}

	private static RetroTexture tile(String token, Found f, Map<RetroTexture, BufferedImage> images) throws IOException {
		boolean named = token.indexOf(':') >= 0 || token.indexOf('/') >= 0 && !token.startsWith("./");
		if (named) {
			RetroTexture sprite = resolveSprite(token);
			if (sprite != null) return sprite;
			// A file under assets: ns:path or path (minecraft), with or without textures/ and .png.
			String ns = "minecraft", path = token;
			int colon = token.indexOf(':');
			if (colon >= 0) {
				ns = token.substring(0, colon);
				path = token.substring(colon + 1);
			}
			if (!path.endsWith(".png")) path += ".png";
			for (String candidate : new String[]{"/assets/" + ns + "/" + path, "/assets/" + ns + "/textures/" + path}) {
				BufferedImage image = read(f.dir, candidate);
				if (image != null) return register("abs:" + candidate, image, images);
			}
			return null;
		}
		String rel = token.startsWith("./") ? token.substring(2) : token;
		if (!rel.endsWith(".png")) rel += ".png";
		BufferedImage image = read(f.dir, rel);
		return image == null ? null : register(f.dir.key() + "/" + rel, image, images);
	}

	private static RetroTexture sheetTile(String source, BufferedImage sheet, int index, Map<RetroTexture, BufferedImage> images) {
		int size = sheet.getWidth() / 16;
		int x = (index % 16) * size, y = (index / 16) * size;
		if (index < 0 || y + size > sheet.getHeight()) return null;
		return register("sheet:" + source + "#" + index, sheet.getSubimage(x, y, size, size), images);
	}

	private static RetroTexture register(String key, BufferedImage image, Map<RetroTexture, BufferedImage> images) {
		RetroTexture tex = TILE_TEXTURES.get(key);
		if (tex == null) {
			tex = RetroTextures.addBlockTextureForAtlas(NamespacedIdentifiers.from(RetroCtm.MOD_ID, "ctm_tile_" + tileCounter++));
			TILE_TEXTURES.put(key, tex);
		}
		images.put(tex, image);
		return tex;
	}

	private static BufferedImage read(Container dir, String path) throws IOException {
		InputStream in = dir.open(path);
		if (in == null && path.startsWith("/")) in = CtmLoader.class.getResourceAsStream(path);
		if (in == null) return null;
		try (InputStream s = in) {
			return ImageIO.read(s);
		}
	}

	/** OptiFine 1.2.5 {@code source}: through the texture pack (a pack's own {@code /ctm.png} wins), else built in. */
	private static BufferedImage readSheet(String source, Container dir) throws IOException {
		String path = source.startsWith("/") ? source : "/" + source;
		TexturePack pack = selectedPack();
		InputStream in = null;
		if (pack instanceof ZippedTexturePack) {
			ZipFile zip = ((ZippedTexturePackAccessor) pack).retroapi$getZip();
			ZipEntry entry = zip == null ? null : zip.getEntry(path.substring(1));
			if (entry != null) in = zip.getInputStream(entry);
		}
		if (in == null) in = dir.open(path);
		if (in == null && path.equals("/ctm.png")) in = CtmLoader.class.getResourceAsStream(BUILTIN_SHEET);
		if (in == null) in = CtmLoader.class.getResourceAsStream(path);
		if (in == null) return null;
		try (InputStream s = in) {
			BufferedImage image = ImageIO.read(s);
			if (image == null || image.getWidth() < 16 || image.getWidth() % 16 != 0) return null;
			// TYPE_INT_ARGB so getSubimage tiles draw the same whatever the PNG's own colour model was.
			BufferedImage argb = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_ARGB);
			argb.getGraphics().drawImage(image, 0, 0, null);
			return argb;
		}
	}
}
