package com.periut.retroapi.client.render;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.block.LiquidBlock;
import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

import java.nio.FloatBuffer;

/**
 * Which fluid the CAMERA is in, as modern (1.13+) decides underwater fog and tint, rather than
 * Beta's test of the camera entity's eyes. Only differs in third person: there the camera sits
 * behind (or in front of) the player, so a submerged player seen from above the surface gets no
 * underwater fog, and a camera that dips below the surface does.
 *
 * <p>The position is found by running {@code GameRenderer.applyCameraTransform} on an identity
 * modelview and inverting the result, so every mod that moves the third-person camera (front view,
 * swim eye height, the wall raycast) is accounted for without repeating its maths.
 */
@Environment(EnvType.CLIENT)
public final class CameraSubmersion {
	private static final FloatBuffer MATRIX = BufferUtils.createFloatBuffer(16);

	private static boolean detached;
	private static World world;
	private static double x, y, z;

	private CameraSubmersion() {}

	/**
	 * Recomputes the camera position for this frame.
	 *
	 * @param applyCameraTransform runs the game's camera transform on the current modelview matrix
	 */
	public static void update(Minecraft client, float tickDelta, Runnable applyCameraTransform) {
		LivingEntity camera = client.camera;
		detached = camera != null && client.world != null && client.options.thirdPerson && !camera.isSleeping();
		if (!detached) {
			return;
		}
		GL11.glMatrixMode(GL11.GL_MODELVIEW);
		GL11.glPushMatrix();
		GL11.glLoadIdentity();
		applyCameraTransform.run();
		MATRIX.clear();
		GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, MATRIX);
		GL11.glPopMatrix();
		float[] m = new float[16];
		MATRIX.get(m);
		// Rigid transform: eye origin in world-relative space is -R^T * t (column-major m).
		float tx = m[12], ty = m[13], tz = m[14];
		double ox = -(m[0] * tx + m[1] * ty + m[2] * tz);
		double oy = -(m[4] * tx + m[5] * ty + m[6] * tz);
		double oz = -(m[8] * tx + m[9] * ty + m[10] * tz);
		if (Double.isNaN(ox + oy + oz)) {
			detached = false;
			return;
		}
		world = client.world;
		x = camera.lastTickX + (camera.x - camera.lastTickX) * tickDelta + ox;
		y = camera.lastTickY + (camera.y - camera.lastTickY) * tickDelta + oy;
		z = camera.lastTickZ + (camera.z - camera.lastTickZ) * tickDelta + oz;
	}

	/** True when the camera is detached from the eyes this frame (third person, not sleeping). */
	public static boolean isDetached() {
		return detached;
	}

	/** The camera's world position this frame; only meaningful while {@link #isDetached()}. */
	public static double x() { return x; }
	public static double y() { return y; }
	public static double z() { return z; }

	/**
	 * Whether the camera is below the surface of a fluid of this material. In first person this is
	 * exactly vanilla's {@code entity.isInFluid(material)}; in third person the same block-and-surface
	 * test is made at the camera's own position.
	 */
	public static boolean isIn(LivingEntity entity, Material material) {
		if (!detached) {
			return entity.isInFluid(material);
		}
		int bx = MathHelper.floor(x), by = MathHelper.floor(y), bz = MathHelper.floor(z);
		int id = world.getBlockId(bx, by, bz);
		if (id <= 0 || id >= Block.BLOCKS.length || Block.BLOCKS[id] == null || Block.BLOCKS[id].material != material) {
			return false;
		}
		return y < surface(world, bx, by, bz);
	}

	/** Surface height of the fluid in this block, the same formula as {@code Entity.isInFluid}. */
	public static float surface(World world, int bx, int by, int bz) {
		return by + 1 - (LiquidBlock.getFluidHeightFromMeta(world.getBlockMeta(bx, by, bz)) - 0.11111111F);
	}
}
