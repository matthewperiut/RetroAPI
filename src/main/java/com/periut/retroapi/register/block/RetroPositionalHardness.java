package com.periut.retroapi.register.block;

import com.periut.retroapi.gamemode.RetroGameMode;
import com.periut.retroapi.gamemode.RetroGameModes;
import net.minecraft.block.Block;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.BlockView;

/**
 * A block whose hardness depends on where it is (its block entity or meta), like Forge's
 * {@code getHardness(meta)}. Beta's {@code Block.getHardness(PlayerEntity)} has no position, so RetroAPI's
 * mining hooks (singleplayer, multiplayer client and dedicated server) ask this instead.
 *
 * <pre>{@code
 * class MyBlock extends Block implements RetroPositionalHardness {
 *     public float getHardness(BlockView world, int x, int y, int z) {
 *         return world.getBlockMeta(x, y, z) == 1 ? 3.0F : 0.2F;
 *     }
 * }
 * }</pre>
 */
public interface RetroPositionalHardness {
	/** Hardness at this position, in {@code setHardness} units; negative means unbreakable. */
	float getHardness(BlockView world, int x, int y, int z);

	/**
	 * Breaking progress per tick for {@code block} at a position. Starts from the block's own
	 * {@code getHardness(player)} (so creative instant-break and any override still apply) and rescales it
	 * from the block's base hardness to the positional one.
	 */
	static float breakingDelta(Block block, PlayerEntity player, BlockView world, int x, int y, int z) {
		float delta = block.getHardness(player);
		if (!(block instanceof RetroPositionalHardness positional) || world == null || delta == 0.0F
			|| (player != null && RetroGameModes.get(player) == RetroGameMode.CREATIVE)) {
			return delta;
		}
		float base = block.getHardness();
		float hardness = positional.getHardness(world, x, y, z);
		if (hardness < 0.0F) {
			return 0.0F;
		}
		return base <= 0.0F || hardness == base ? delta : delta * base / hardness;
	}
}
