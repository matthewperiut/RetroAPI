package net.minecraft.client;

import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import javax.imageio.ImageIO;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public class Screenshot {
	private static DateFormat DATE_FORMAT = new SimpleDateFormat("yyyy-MM-dd_HH.mm.ss");
	private static ByteBuffer pixels;
	private static byte[] colorBuffer;
	private static int[] pixelBuffer;

	public static String take(File gameDir, int width, int height) {
		try {
			File file3 = new File(gameDir, "screenshots");
			file3.mkdir();
			if (pixels == null || pixels.capacity() < width * height) {
				pixels = BufferUtils.createByteBuffer(width * height * 3);
			}

			if (pixelBuffer == null || pixelBuffer.length < width * height * 3) {
				colorBuffer = new byte[width * height * 3];
				pixelBuffer = new int[width * height];
			}

			GL11.glPixelStorei(3333, 1);
			GL11.glPixelStorei(3317, 1);
			((Buffer)pixels).clear();
			GL11.glReadPixels(0, 0, width, height, 6407, 5121, pixels);
			((Buffer)pixels).clear();
			String string = "" + DATE_FORMAT.format(new Date());
			int i = 1;

			File file6;
			while ((file6 = new File(file3, string + (i == 1 ? "" : "_" + i) + ".png")).exists()) {
				i++;
			}

			pixels.get(colorBuffer);

			for (int j = 0; j < width; j++) {
				for (int k = 0; k < height; k++) {
					int l = j + (height - k - 1) * width;
					int m = colorBuffer[l * 3 + 0] & 255;
					int n = colorBuffer[l * 3 + 1] & 255;
					int o = colorBuffer[l * 3 + 2] & 255;
					int p = 0xFF000000 | m << 16 | n << 8 | o;
					pixelBuffer[j + k * width] = p;
				}
			}

			BufferedImage bufferedImage = new BufferedImage(width, height, 1);
			bufferedImage.setRGB(0, 0, width, height, pixelBuffer, 0, width);
			ImageIO.write(bufferedImage, "png", file6);
			return "Saved screenshot as " + file6.getName();
		} catch (Exception exception) {
			exception.printStackTrace();
			return "Failed to save: " + exception;
		}
	}
}
