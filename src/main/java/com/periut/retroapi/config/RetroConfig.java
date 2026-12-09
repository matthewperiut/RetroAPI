package com.periut.retroapi.config;

import com.periut.retroapi.RetroAPI;
import com.periut.retroapi.util.Json;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * One mod's configuration: its option tree, its file, and everything the screen needs to show it.
 *
 * <p>Options are declared as plain annotated fields on a plain object rather than registered one by
 * one - see {@link Opt} and {@link Cat}. A mod hands over the object; this reflects over it, produces
 * the tree, reads {@code config/<id>.json} into it and writes the file back:
 *
 * <pre>{@code
 * public final class MyConfig {
 *     @Opt(name = "Shiny Blocks", desc = "Makes blocks shiny", scope = Scope.WORLD)
 *     public boolean shinyBlocks = true;
 *
 *     @Cat(name = "Sounds", scope = Scope.CLIENT)
 *     public final Sounds sounds = new Sounds();
 * }
 *
 * RetroConfigs.register("mymod", "My Mod", new MyConfig());
 * }</pre>
 *
 * <p>Read the values off the object's fields directly. The field always holds the EFFECTIVE value -
 * the player's choice, unless another mod has taken the feature over ({@link Opt#source()}) or a
 * server is dictating it ({@link Scope#WORLD}).
 *
 * <p>The file is rewritten after every load, so a config from an older version of the mod gains the
 * options it was missing and keeps the ones it had.
 */
public final class RetroConfig {

	private final String id;
	private final String name;
	private final Object root;
	private final ConfigTree.Category tree;
	private final Path file;
	private final boolean freshInstall;
	private Runnable onSaved = () -> { };
	/**
	 * Every pack default ever applied, by dotted path, in JSON form - kept in the file under
	 * {@link #PACK_KEY} so a hand edit away from it can be recognised as the player's choice.
	 */
	private final Map<String, Object> packDefaults = new LinkedHashMap<>();

	/** File key listing the dotted paths of every user-set option. */
	private static final String USER_SET_KEY = "_userSet";
	/** File key holding the pack defaults last written, see {@link #packDefaults}. */
	private static final String PACK_KEY = "_packDefaults";

	RetroConfig(final String id, final String name, final Object root) {
		this.id = id;
		this.name = name;
		this.root = root;
		this.tree = ConfigTree.build(id, name, root);
		this.file = FabricLoader.getInstance().getConfigDir().resolve(id + ".json");
		this.freshInstall = !Files.exists(file);
		load();
	}

	/** The mod id this belongs to, which is also the config file's name. */
	public String id() {
		return id;
	}

	/** What the screen calls it. */
	public String name() {
		return name;
	}

	/** The object whose fields the options are. */
	public Object root() {
		return root;
	}

	/** The reflected tree, which is what the screen walks. */
	public ConfigTree.Category tree() {
		return tree;
	}

	/** True when there was no config file at all when this was registered. */
	public boolean isFreshInstall() {
		return freshInstall;
	}

	/**
	 * Runs after every {@link #save()}, for work that has to follow a value changing rather than
	 * waiting for a restart - rebuilding recipes, recomputing a cached layout, handing a value to
	 * another mod. Optional; most configs need none.
	 */
	public RetroConfig onSaved(final Runnable action) {
		this.onSaved = action == null ? () -> { } : action;
		return this;
	}

	/**
	 * The value the PLAYER chose for the boolean at {@code dottedPath} (e.g.
	 * {@code "bugfixes.grassBlockItemFix"}), ignoring any stand-down - unlike the field itself, which
	 * reads false whenever another installed mod provides the feature.
	 *
	 * <p>For the rare path that is NOT the implementation the stand-down was aimed at, and so must keep
	 * running while the field says otherwise. Anything that would double-apply a feature must read the
	 * field instead.
	 */
	public boolean chosenBoolean(final String dottedPath, final boolean fallback) {
		final ConfigTree.Option option = option(dottedPath);
		return option != null && option.get() instanceof Boolean value ? value : fallback;
	}

	/**
	 * Whether the player has ever chosen the option at {@code dottedPath} themselves: changed it on the
	 * config screen, or edited the file to something other than what was last written for them (or
	 * listed it under {@code "_userSet"} in the file). False for unknown paths.
	 */
	public boolean isUserSet(final String dottedPath) {
		final ConfigTree.Option option = option(dottedPath);
		return option != null && option.isUserSet();
	}

	/**
	 * A modpack's default for one option: it becomes the value unless the player has chosen one
	 * ({@link #isUserSet}), and applying it never marks the option user-set. Saves when the value
	 * changed. Call it every launch; it is what keeps the value the pack's.
	 *
	 * @param value a Boolean/Integer/Float/String, or the enum constant or its name
	 * @return true when the option now holds {@code value} (false: unknown path, bad value, or user-set)
	 */
	public boolean setPackDefault(final String dottedPath, final Object value) {
		final ConfigTree.Option option = option(dottedPath);
		if (option == null) {
			RetroAPI.LOGGER.warn("Pack default for unknown option '{}:{}' ignored", id, dottedPath);
			return false;
		}
		final Object decoded;
		try {
			decoded = ConfigTree.decodeJson(option, value instanceof Enum<?> e ? e.name() : value);
		} catch (final RuntimeException e) {
			RetroAPI.LOGGER.warn("Pack default for '{}:{}' is not a valid value: {}", id, dottedPath, value);
			return false;
		}
		final Object encoded = ConfigTree.encodeJson(option, decoded);
		final boolean recordChanged = !Objects.deepEquals(packDefaults.put(dottedPath, encoded), encoded);
		final boolean valueChanged = option.applyPackDefault(decoded);
		if (valueChanged || recordChanged) {
			save();
		}
		return Objects.deepEquals(option.get(), decoded);
	}

	/** The option at a dotted path, or null. */
	public ConfigTree.Option option(final String dottedPath) {
		final String[] parts = dottedPath.split("\\.");
		ConfigTree.Category category = tree;
		for (int i = 0; i < parts.length - 1; i++) {
			category = ConfigTree.find(category, parts[i]);
			if (category == null) {
				return null;
			}
		}
		return ConfigTree.findOption(category, parts[parts.length - 1]);
	}

	private void load() {
		if (!freshInstall) {
			try {
				final Map<String, Object> json = Json.parseObject(Files.readString(file, StandardCharsets.UTF_8));
				ConfigTree.fromJson(tree, json);
				readUserSet(json);
			} catch (final IOException | RuntimeException e) {
				// A corrupt config must not stop the game booting. Defaults are already in place; the
				// broken file is kept beside the new one so the user can rescue their settings.
				RetroAPI.LOGGER.error("Could not read {}, falling back to defaults", file, e);
				backupBrokenConfig();
			}
		}
		applySuppression();
		save();
	}

	/**
	 * Forces off every option another installed mod already provides, or that needs an optional API
	 * that is not installed, and remembers why - so the screen can explain the greyed-out row instead
	 * of looking broken.
	 */
	public void applySuppression() {
		ConfigTree.forEachOption(tree, option -> option.setSuppressed(ConfigTree.isStoodDownFor(option)));
	}

	public void save() {
		onSaved.run();
		try {
			Files.createDirectories(file.getParent());
			final Map<String, Object> json = ConfigTree.toJson(tree);
			final List<Object> userSet = new ArrayList<>();
			ConfigTree.forEachOption(tree, option -> {
				if (option.isUserSet()) userSet.add(option.path);
			});
			json.put(USER_SET_KEY, userSet);
			if (!packDefaults.isEmpty()) json.put(PACK_KEY, new LinkedHashMap<>(packDefaults));
			Files.writeString(file, Json.write(json), StandardCharsets.UTF_8);
		} catch (final IOException e) {
			RetroAPI.LOGGER.error("Could not write {}", file, e);
		}
	}

	/**
	 * Which loaded options are the player's own. Listed in the file, or - for a file from before the
	 * list existed, or edited by hand - holding something other than what would have been written
	 * without the player (the recorded pack default, else the code default).
	 */
	private void readUserSet(final Map<String, Object> json) {
		final List<String> listed = new ArrayList<>();
		if (json.get(USER_SET_KEY) instanceof List<?> list) {
			for (final Object entry : list) listed.add(String.valueOf(entry));
		}
		if (json.get(PACK_KEY) instanceof Map<?, ?> map) {
			for (final Map.Entry<?, ?> entry : map.entrySet()) packDefaults.put(String.valueOf(entry.getKey()), entry.getValue());
		}
		ConfigTree.forEachOption(tree, option -> {
			if (listed.contains(option.path)) {
				option.markUserSet();
				return;
			}
			Object expected = option.defaultValue;
			if (packDefaults.containsKey(option.path)) {
				try {
					expected = ConfigTree.decodeJson(option, packDefaults.get(option.path));
					option.rememberPackDefault(expected);
				} catch (final RuntimeException ignored) {
					// An unreadable record proves nothing either way; compare with the code default.
				}
			}
			if (!Objects.deepEquals(option.get(), expected)) option.markUserSet();
		});
	}

	private void backupBrokenConfig() {
		try {
			final Path backup = file.resolveSibling(id + ".json.broken");
			Files.move(file, backup, StandardCopyOption.REPLACE_EXISTING);
			RetroAPI.LOGGER.error("Moved the unreadable config to {}", backup);
		} catch (final IOException e) {
			RetroAPI.LOGGER.error("Could not back up the unreadable config", e);
		}
	}
}
