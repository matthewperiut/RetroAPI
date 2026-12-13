package net.minecraft.client.render.platform;

import java.nio.Buffer;
import java.nio.FloatBuffer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.util.GlAllocationUtils;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public class Lighting {
	private static FloatBuffer BUFFER = GlAllocationUtils.allocateFloatBuffer(16);

	public static void turnOff() {
		GL11.glDisable(2896);
		GL11.glDisable(16384);
		GL11.glDisable(16385);
		GL11.glDisable(2903);
	}

	public static void turnOn() {
		GL11.glEnable(2896);
		GL11.glEnable(16384);
		GL11.glEnable(16385);
		GL11.glEnable(2903);
		GL11.glColorMaterial(1032, 5634);
		float f = 0.4F;
		float g = 0.6F;
		float h = 0.0F;
		Vec3d vec3d = Vec3d.createCached(0.2F, 1.0, -0.7F).normalize();
		GL11.glLight(16384, 4611, getBuffer(vec3d.x, vec3d.y, vec3d.z, 0.0));
		GL11.glLight(16384, 4609, getBuffer(g, g, g, 1.0F));
		GL11.glLight(16384, 4608, getBuffer(0.0F, 0.0F, 0.0F, 1.0F));
		GL11.glLight(16384, 4610, getBuffer(h, h, h, 1.0F));
		vec3d = Vec3d.createCached(-0.2F, 1.0, 0.7F).normalize();
		GL11.glLight(16385, 4611, getBuffer(vec3d.x, vec3d.y, vec3d.z, 0.0));
		GL11.glLight(16385, 4609, getBuffer(g, g, g, 1.0F));
		GL11.glLight(16385, 4608, getBuffer(0.0F, 0.0F, 0.0F, 1.0F));
		GL11.glLight(16385, 4610, getBuffer(h, h, h, 1.0F));
		GL11.glShadeModel(7424);
		GL11.glLightModel(2899, getBuffer(f, f, f, 1.0F));
	}

	private static FloatBuffer getBuffer(double r, double g, double b, double a) {
		return getBuffer((float)r, (float)g, (float)b, (float)a);
	}

	private static FloatBuffer getBuffer(float r, float g, float b, float a) {
		((Buffer)BUFFER).clear();
		BUFFER.put(r).put(g).put(b).put(a);
		((Buffer)BUFFER).flip();
		return BUFFER;
	}
}
