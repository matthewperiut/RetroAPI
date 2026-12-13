package net.minecraft.client.util;

import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public class GlAllocationUtils {
	private static List<Integer> DISPLAY_LISTS = new ArrayList<>();
	private static List<Integer> TEXTURE_NAMES = new ArrayList<>();

	public static synchronized int generateDisplayLists(int range) {
		int i = GL11.glGenLists(range);
		DISPLAY_LISTS.add(i);
		DISPLAY_LISTS.add(range);
		return i;
	}

	public static synchronized void generateTextureNames(IntBuffer textures) {
		GL11.glGenTextures(textures);

		for (int i = textures.position(); i < textures.limit(); i++) {
			TEXTURE_NAMES.add(textures.get(i));
		}
	}

	public static synchronized void deleteDisplayLists(int index) {
		int i = DISPLAY_LISTS.indexOf(index);
		GL11.glDeleteLists(DISPLAY_LISTS.get(i), DISPLAY_LISTS.get(i + 1));
		DISPLAY_LISTS.remove(i);
		DISPLAY_LISTS.remove(i);
	}

	public static synchronized void clear() {
		for (int i = 0; i < DISPLAY_LISTS.size(); i += 2) {
			GL11.glDeleteLists(DISPLAY_LISTS.get(i), DISPLAY_LISTS.get(i + 1));
		}

		IntBuffer intBuffer = allocateIntBuffer(TEXTURE_NAMES.size());
		((Buffer)intBuffer).flip();
		GL11.glDeleteTextures(intBuffer);

		for (int j = 0; j < TEXTURE_NAMES.size(); j++) {
			intBuffer.put(TEXTURE_NAMES.get(j));
		}

		((Buffer)intBuffer).flip();
		GL11.glDeleteTextures(intBuffer);
		DISPLAY_LISTS.clear();
		TEXTURE_NAMES.clear();
	}

	public static synchronized ByteBuffer allocateByteBuffer(int size) {
		return ByteBuffer.allocateDirect(size).order(ByteOrder.nativeOrder());
	}

	public static IntBuffer allocateIntBuffer(int size) {
		return allocateByteBuffer(size << 2).asIntBuffer();
	}

	public static FloatBuffer allocateFloatBuffer(int size) {
		return allocateByteBuffer(size << 2).asFloatBuffer();
	}
}
