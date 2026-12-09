package com.periut.retroapi.fluid;

import com.periut.retroapi.particle.RetroParticleOptions;
import net.minecraft.block.Block;
import net.minecraft.block.LiquidBlock;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.Map;

/**
 * How a modded liquid looks from inside and around it. A liquid block built on {@code Material.WATER}
 * (or {@code LAVA}) gets all of vanilla's water behaviour - including blue bubbles, white splashes, blue
 * underwater fog and the blue screen overlay. Declare its look once and RetroAPI recolours all of it:
 *
 * <ul>
 *   <li><b>particles</b>: the bubbles/splashes vanilla spawns for an entity entering or moving in the
 *       liquid (entity water entry, drowning, fishing bobber bite, boat wake, arrow/snowball/egg/fireball
 *       trails) get {@link #particleOptions()} - chosen from the liquid block the entity is in, not from
 *       where the particle lands;</li>
 *   <li><b>camera</b>: when the camera's eyes are in the liquid, fog colour/density and the underwater
 *       overlay tint come from here.</li>
 * </ul>
 *
 * <p>Either implement it on your liquid block class (both the still and the flowing block), or attach it
 * to a block you do not own with {@link #register}:
 * <pre>
 * public class OilStillBlock extends StillLiquidBlock implements RetroLiquidAppearance {
 *     public int particleTint() { return 0x1F1A12; }
 *     public float fogDensity() { return 0.4F; }
 *     public float overlayAlpha() { return 0.85F; }
 * }
 * // or
 * RetroLiquidAppearance.register(someBlock, RetroLiquidAppearance.of(0x1F1A12, 0.4F, 0.85F));
 * </pre>
 *
 * <p>Colours are {@code 0xRRGGBB}. Negative values from the {@code float} getters mean "keep vanilla".
 */
public interface RetroLiquidAppearance {

	/** Colour multiplier for the bubbles and splashes this liquid emits around entities. */
	int particleTint();

	/** Underwater fog colour; defaults to {@link #particleTint()}. */
	default int fogColor() {
		return particleTint();
	}

	/** GL_EXP fog density with the eyes in this liquid (vanilla water 0.1, lava 2.0); negative keeps vanilla. */
	default float fogDensity() {
		return -1.0F;
	}

	/** Multiplier for the underwater screen overlay ({@code /misc/water.png}); defaults to {@link #fogColor()}. */
	default int overlayTint() {
		return fogColor();
	}

	/** Opacity of the underwater overlay (vanilla 0.5); negative keeps vanilla. */
	default float overlayAlpha() {
		return -1.0F;
	}

	/** Options applied to the particles this liquid emits; override to add more than the tint. */
	default RetroParticleOptions particleOptions() {
		return RetroParticleOptions.tint(particleTint());
	}

	// ---------------------------------------------------------------- lookup

	/** A plain appearance: one colour for particles/fog/overlay, plus fog density and overlay alpha. */
	static RetroLiquidAppearance of(int tint, float fogDensity, float overlayAlpha) {
		return new RetroLiquidAppearance() {
			@Override public int particleTint() { return tint; }
			@Override public float fogDensity() { return fogDensity; }
			@Override public float overlayAlpha() { return overlayAlpha; }
		};
	}

	/** Attaches an appearance to a block that does not implement this interface itself. */
	static void register(Block block, RetroLiquidAppearance appearance) {
		Registry.BY_BLOCK.put(block, appearance);
	}

	/** The appearance of a block, or null. */
	static RetroLiquidAppearance get(Block block) {
		if (block == null) {
			return null;
		}
		if (block instanceof RetroLiquidAppearance appearance) {
			return appearance;
		}
		return Registry.BY_BLOCK.isEmpty() ? null : Registry.BY_BLOCK.get(block);
	}

	/** The appearance of a block id, or null (air, out of range, or a liquid without one). */
	static RetroLiquidAppearance get(int blockId) {
		return blockId > 0 && blockId < Block.BLOCKS.length ? get(Block.BLOCKS[blockId]) : null;
	}

	/**
	 * The appearance of the liquid the entity's eyes are in, using exactly vanilla's
	 * {@code Entity.isInFluid} test (eye block, below its surface). Null when not in a declared liquid.
	 */
	static RetroLiquidAppearance atEyes(Entity entity) {
		if (entity == null || entity.world == null) {
			return null;
		}
		double eyeY = entity.y + entity.getEyeHeight();
		int x = MathHelper.floor(entity.x);
		int y = MathHelper.floor(eyeY);
		int z = MathHelper.floor(entity.z);
		RetroLiquidAppearance appearance = get(entity.world.getBlockId(x, y, z));
		if (appearance == null) {
			return null;
		}
		float surface = y + 1 - (LiquidBlock.getFluidHeightFromMeta(entity.world.getBlockMeta(x, y, z)) - 0.11111111F);
		return eyeY < surface ? appearance : null;
	}

	/**
	 * The appearance of the liquid at a point (a detached third-person camera), with the same
	 * below-the-surface test as {@link #atEyes}. Null when not in a declared liquid.
	 */
	static RetroLiquidAppearance at(World world, double px, double py, double pz) {
		if (world == null) {
			return null;
		}
		int x = MathHelper.floor(px);
		int y = MathHelper.floor(py);
		int z = MathHelper.floor(pz);
		RetroLiquidAppearance appearance = get(world.getBlockId(x, y, z));
		if (appearance == null) {
			return null;
		}
		float surface = y + 1 - (LiquidBlock.getFluidHeightFromMeta(world.getBlockMeta(x, y, z)) - 0.11111111F);
		return py < surface ? appearance : null;
	}

	/**
	 * The appearance of a declared liquid inside the entity's water-collision box (the box vanilla's
	 * {@code Entity.checkWaterCollisions} scans), falling back to its full bounding box. Null when none.
	 */
	static RetroLiquidAppearance around(Entity entity) {
		if (entity == null || entity.world == null || entity.boundingBox == null) {
			return null;
		}
		Box box = entity.boundingBox;
		RetroLiquidAppearance found = inBox(entity.world,
			box.minX + 0.001, box.minY + 0.4 + 0.001, box.minZ + 0.001,
			box.maxX - 0.001, box.maxY - 0.4 - 0.001, box.maxZ - 0.001);
		return found != null ? found : inBox(entity.world, box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ);
	}

	/** The first declared liquid among the blocks a box touches (same block range as {@code World.isMaterialInBox}). */
	static RetroLiquidAppearance inBox(World world, double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
		int x0 = MathHelper.floor(minX), x1 = MathHelper.floor(maxX + 1.0);
		int y0 = MathHelper.floor(minY), y1 = MathHelper.floor(maxY + 1.0);
		int z0 = MathHelper.floor(minZ), z1 = MathHelper.floor(maxZ + 1.0);
		for (int x = x0; x < x1; x++) {
			for (int y = y0; y < y1; y++) {
				for (int z = z0; z < z1; z++) {
					RetroLiquidAppearance appearance = get(world.getBlockId(x, y, z));
					if (appearance != null) {
						return appearance;
					}
				}
			}
		}
		return null;
	}

	/** Holder for blocks registered via {@link #register}. */
	final class Registry {
		private static final Map<Block, RetroLiquidAppearance> BY_BLOCK = new HashMap<>();

		private Registry() {}
	}
}
