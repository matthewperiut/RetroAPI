package net.minecraft.client;

import java.awt.Component;
import java.nio.Buffer;
import java.nio.IntBuffer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.util.GlAllocationUtils;
import org.lwjgl.LWJGLException;
import org.lwjgl.input.Cursor;

@Environment(EnvType.CLIENT)
public class Mouse {
	private Component parent;
	private Cursor cursor;
	public int deltaX;
	public int deltaY;
	private int unused = 10;

	public Mouse(Component parent) {
		this.parent = parent;
		IntBuffer intBuffer2 = GlAllocationUtils.allocateIntBuffer(1);
		intBuffer2.put(0);
		((Buffer)intBuffer2).flip();
		IntBuffer intBuffer3 = GlAllocationUtils.allocateIntBuffer(1024);

		try {
			this.cursor = new Cursor(32, 32, 16, 16, 1, intBuffer3, intBuffer2);
		} catch (LWJGLException lWJGLException) {
			lWJGLException.printStackTrace();
		}
	}

	public void lockCursor() {
		org.lwjgl.input.Mouse.setGrabbed(true);
		this.deltaX = 0;
		this.deltaY = 0;
	}

	public void unlockCursor() {
		org.lwjgl.input.Mouse.setCursorPosition(this.parent.getWidth() / 2, this.parent.getHeight() / 2);
		org.lwjgl.input.Mouse.setGrabbed(false);
	}

	public void poll() {
		this.deltaX = org.lwjgl.input.Mouse.getDX();
		this.deltaY = org.lwjgl.input.Mouse.getDY();
	}
}
