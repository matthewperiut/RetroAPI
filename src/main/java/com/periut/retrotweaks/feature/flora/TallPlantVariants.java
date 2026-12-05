package com.periut.retrotweaks.feature.flora;

/**
 * The three variants of block 31 - dead shrub, short grass and fern - in one place: their metas and
 * their names.
 *
 * <p>A tall plant is always {@code itemId 31, damage 0/1/2}, on a bare loader and under either API:
 * vanilla's own answer for wool, dye and saplings, needing no registry, and a world stays readable
 * when a mod is removed. {@link com.periut.retrotweaks.mixin.item.TallPlantSubtypesMixin} makes the
 * three metas behave as real subtypes and
 * {@link com.periut.retrotweaks.mixin.item.TallPlantItemNameMixin} names them apart.
 *
 * <p>The identifiers ({@code minecraft:dead_shrub}, {@code :short_grass}, {@code :fern}) live in
 * RetroAPI's own {@code minecraft:} table ({@link com.periut.retroapi.commands.argument.VanillaIds}),
 * which maps a name to an id AND a meta, so {@code /give}, the item argument and the creative search
 * all resolve them without any registered alias item.
 */
public final class TallPlantVariants {

	private TallPlantVariants() {}

	/** Meta 0 of block 31. Named apart from block 32's "Dead Bush", which shares its sprite. */
	public static final int DEAD_SHRUB = 0;
	public static final int SHORT_GRASS = 1;
	public static final int FERN = 2;

	/** Highest meta block 31 has a texture for. Metas above this are not variants at all. */
	public static final int MAX_META = FERN;

	/** Translation keys, indexed by meta. {@code .name} is appended by the lookup, as vanilla does. */
	public static final String[] TRANSLATION_KEYS = {
		"tile.retrotweaks.dead_shrub",
		"tile.retrotweaks.short_grass",
		"tile.retrotweaks.fern",
	};

	/**
	 * English names, indexed by meta, used when nothing has loaded a lang file - see
	 * {@link com.periut.retrotweaks.mixin.client.TallPlantNameShimMixin}. A real
	 * translation always wins over these.
	 */
	public static final String[] NAMES = { "Dead Shrub", "Short Grass", "Fern" };

	/** True when {@code meta} is one of the three real variants. */
	public static boolean isVariant(int meta) {
		return meta >= 0 && meta <= MAX_META;
	}
}
