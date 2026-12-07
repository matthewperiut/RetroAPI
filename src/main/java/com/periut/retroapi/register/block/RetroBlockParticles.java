package com.periut.retroapi.register.block;

import net.minecraft.world.BlockView;

/**
 * A block whose dust should look like what is actually at a position.
 *
 * <p>Beta's {@code BlockParticle} takes its sprite from {@code block.getTexture(0, meta)}: no position, no
 * block entity. A block drawn by its block entity (a wire whose colour lives in the block entity, a pipe, a
 * cable) therefore breaks into the dust of whatever static sprite it happens to have, usually a grey
 * placeholder. Implement this on the {@code Block} and both particle paths ask it instead: the small chips
 * thrown while it is being hit, and the cloud when it breaks.
 *
 * <p>The returned index is a terrain atlas sprite (a {@code RetroTexture.id}, or any vanilla terrain index),
 * the same space {@code getTexture} answers in. The dust is still tinted by the block's
 * {@code getColorMultiplier(world, x, y, z)}, so a block that tints its sprite at render time can override that
 * for the same effect on its particles.
 *
 * <p>The break cloud can arrive after the block (and its block entity) is gone, for example from a server.
 * RetroAPI remembers the last sprite this hook gave for a position while it was being hit, and uses that
 * when the position no longer answers, so an implementation may simply return -1 when its block entity is
 * missing.
 */
public interface RetroBlockParticles {

	/**
	 * The terrain sprite for particles of the block at a position.
	 *
	 * @param side the face the particle belongs to (the face being hit, or a random face for the break cloud)
	 * @param meta the block's metadata at that position (or as it was when it broke)
	 * @return a terrain sprite index, or -1 for the block's own {@code getTexture(0, meta)}
	 */
	int getParticleTexture(BlockView world, int x, int y, int z, int side, int meta);
}
