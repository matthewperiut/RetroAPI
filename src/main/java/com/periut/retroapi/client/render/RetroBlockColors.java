package com.periut.retroapi.client.render;

import com.periut.retroapi.state.RetroBlockState;
import net.minecraft.block.Block;
import net.minecraft.world.BlockView;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.color.world.FoliageColors;
import net.minecraft.client.color.world.GrassColors;
import net.minecraft.world.biome.source.BiomeSource;

/**
 * Tint providers for model faces with {@code tintindex >= 0}: the model renderer
 * multiplies the face color by the provider's 0xRRGGBB result.
 *
 * <pre>
 * RetroBlockColors.register(block, (state, world, x, y, z, tintIndex) -> 0x91BD59);
 * RetroBlockColors.register(block, RetroBlockColors.GRASS);   // biome grass color
 * </pre>
 */
public final class RetroBlockColors {

	@FunctionalInterface
	public interface Provider {
		/** world may be null (item form); return 0xRRGGBB. */
		int getColor(RetroBlockState state, BlockView world, int x, int y, int z, int tintIndex);
	}

	/** Biome grass colormap sampling, the way GrassBlock does it. */
	public static final Provider GRASS = (state, world, x, y, z, tintIndex) ->
		sampleColormap(world, x, z, true);

	/** Biome foliage colormap sampling, the way leaves do it. */
	public static final Provider FOLIAGE = (state, world, x, y, z, tintIndex) ->
		sampleColormap(world, x, z, false);

	private static final Map<Block, Provider> PROVIDERS = new HashMap<>();

	private RetroBlockColors() {}

	public static void register(Block block, Provider provider) {
		PROVIDERS.put(block, provider);
	}

	public static Provider get(Block block) {
		return PROVIDERS.get(block);
	}

	/**
	 * The tint a block particle (break, hit or sprint dust) at a position takes. Vanilla multiplies by
	 * {@code block.getColorMultiplier}; a block that leaves that at white but tints its model through a
	 * registered provider would otherwise break into grey dust, so the provider (tint index 0) answers.
	 */
	public static int particleColor(Block block, BlockView world, int x, int y, int z, int vanilla) {
		if (vanilla != 0xFFFFFF || block == null || world == null) {
			return vanilla;
		}
		Provider provider = PROVIDERS.get(block);
		if (provider == null) {
			return vanilla;
		}
		RetroBlockState state = world.getBlockId(x, y, z) == block.id
			? com.periut.retroapi.state.RetroStates.get(world, x, y, z)
			: null;
		if (state == null) {
			state = com.periut.retroapi.state.RetroStates.getDefault(block);
		}
		return provider.getColor(state, world, x, y, z, 0);
	}

	private static int sampleColormap(BlockView world, int x, int z, boolean grass) {
		if (world == null) {
			return 0x48B518;
		}
		BiomeSource source = world.getBiomeSource();
		source.getBiomesInArea(x, z, 1, 1);
		double temperature = source.temperatureMap[0];
		double downfall = source.downfallMap[0];
		return grass
			? GrassColors.getColor(temperature, downfall)
			: FoliageColors.getColor(temperature, downfall);
	}
}
