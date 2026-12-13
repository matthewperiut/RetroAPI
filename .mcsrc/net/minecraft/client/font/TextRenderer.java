package net.minecraft.client.font;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.Buffer;
import java.nio.IntBuffer;
import javax.imageio.ImageIO;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.texture.TextureManager;
import net.minecraft.client.util.GlAllocationUtils;
import net.minecraft.util.CharacterUtils;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public class TextRenderer {
	public int[] characterWidths = new int[256];
	public int boundTexture = 0;
	private int boundPage;
	private IntBuffer pageBuffer = GlAllocationUtils.allocateIntBuffer(1024);

	public TextRenderer(GameOptions options, String fontPath, TextureManager textureManager) {
		BufferedImage bufferedImage4;
		try {
			bufferedImage4 = ImageIO.read(TextureManager.class.getResourceAsStream(fontPath));
		} catch (IOException iOException) {
			throw new RuntimeException(iOException);
		}

		int i = bufferedImage4.getWidth();
		int j = bufferedImage4.getHeight();
		int[] is = new int[i * j];
		bufferedImage4.getRGB(0, 0, i, j, is, 0, i);

		for (int k = 0; k < 256; k++) {
			int l = k % 16;
			int n = k / 16;

			int q;
			for (q = 7; q >= 0; q--) {
				int t = l * 8 + q;
				int v = 1;

				for (int x = 0; x < 8 && v != 0; x++) {
					int z = (n * 8 + x) * i;
					int b = is[t + z] & 0xFF;
					if (b > 0) {
						v = 0;
					}
				}

				if (v == 0) {
					break;
				}
			}

			if (k == 32) {
				q = 2;
			}

			this.characterWidths[k] = q + 2;
		}

		this.boundTexture = textureManager.load(bufferedImage4);
		this.boundPage = GlAllocationUtils.generateDisplayLists(288);
		Tessellator tessellator = Tessellator.INSTANCE;

		for (int m = 0; m < 256; m++) {
			GL11.glNewList(this.boundPage + m, 4864);
			tessellator.startQuads();
			int o = m % 16 * 8;
			int r = m / 16 * 8;
			float f = 7.99F;
			float g = 0.0F;
			float h = 0.0F;
			tessellator.vertex(0.0, 0.0F + f, 0.0, o / 128.0F + g, (r + f) / 128.0F + h);
			tessellator.vertex(0.0F + f, 0.0F + f, 0.0, (o + f) / 128.0F + g, (r + f) / 128.0F + h);
			tessellator.vertex(0.0F + f, 0.0, 0.0, (o + f) / 128.0F + g, r / 128.0F + h);
			tessellator.vertex(0.0, 0.0, 0.0, o / 128.0F + g, r / 128.0F + h);
			tessellator.draw();
			GL11.glTranslatef(this.characterWidths[m], 0.0F, 0.0F);
			GL11.glEndList();
		}

		for (int var21 = 0; var21 < 32; var21++) {
			int p = (var21 >> 3 & 1) * 85;
			int s = (var21 >> 2 & 1) * 170 + p;
			int u = (var21 >> 1 & 1) * 170 + p;
			int w = (var21 >> 0 & 1) * 170 + p;
			if (var21 == 6) {
				s += 85;
			}

			int y = var21 >= 16 ? 1 : 0;
			if (options.anaglyph3d) {
				int a = (s * 30 + u * 59 + w * 11) / 100;
				int c = (s * 30 + u * 70) / 100;
				int d = (s * 30 + w * 70) / 100;
				s = a;
				u = c;
				w = d;
			}

			if (y != 0) {
				s /= 4;
				u /= 4;
				w /= 4;
			}

			GL11.glNewList(this.boundPage + 256 + var21, 4864);
			GL11.glColor3f(s / 255.0F, u / 255.0F, w / 255.0F);
			GL11.glEndList();
		}
	}

	public void drawWithShadow(String text, int x, int y, int color) {
		this.draw(text, x + 1, y + 1, color, true);
		this.draw(text, x, y, color);
	}

	public void draw(String text, int x, int y, int color) {
		this.draw(text, x, y, color, false);
	}

	public void draw(String text, int x, int y, int color, boolean shadow) {
		if (text != null) {
			if (shadow) {
				int i6 = color & 0xFF000000;
				color = (color & 16579836) >> 2;
				color += i6;
			}

			GL11.glBindTexture(3553, this.boundTexture);
			float f = (color >> 16 & 0xFF) / 255.0F;
			float g = (color >> 8 & 0xFF) / 255.0F;
			float h = (color & 0xFF) / 255.0F;
			float i13 = (color >> 24 & 0xFF) / 255.0F;
			if (i13 == 0.0F) {
				i13 = 1.0F;
			}

			GL11.glColor4f(f, g, h, i13);
			((Buffer)this.pageBuffer).clear();
			GL11.glPushMatrix();
			GL11.glTranslatef(x, y, 0.0F);

			for (int j = 0; j < text.length(); j++) {
				for (; text.length() > j + 1 && text.charAt(j) == 167; j += 2) {
					int k = "0123456789abcdef".indexOf(text.toLowerCase().charAt(j + 1));
					if (k < 0 || k > 15) {
						k = 15;
					}

					this.pageBuffer.put(this.boundPage + 256 + k + (shadow ? 16 : 0));
					if (this.pageBuffer.remaining() == 0) {
						((Buffer)this.pageBuffer).flip();
						GL11.glCallLists(this.pageBuffer);
						((Buffer)this.pageBuffer).clear();
					}
				}

				if (j < text.length()) {
					int l = CharacterUtils.VALID_CHARACTERS.indexOf(text.charAt(j));
					if (l >= 0) {
						this.pageBuffer.put(this.boundPage + l + 32);
					}
				}

				if (this.pageBuffer.remaining() == 0) {
					((Buffer)this.pageBuffer).flip();
					GL11.glCallLists(this.pageBuffer);
					((Buffer)this.pageBuffer).clear();
				}
			}

			((Buffer)this.pageBuffer).flip();
			GL11.glCallLists(this.pageBuffer);
			GL11.glPopMatrix();
		}
	}

	public int getWidth(String text) {
		if (text == null) {
			return 0;
		}

		int i = 0;

		for (int j = 0; j < text.length(); j++) {
			if (text.charAt(j) == 167) {
				j++;
			} else {
				int k = CharacterUtils.VALID_CHARACTERS.indexOf(text.charAt(j));
				if (k >= 0) {
					i += this.characterWidths[k + 32];
				}
			}
		}

		return i;
	}

	public void drawSplit(String text, int x, int y, int width, int color) {
		String[] strings6 = text.split("\n");
		if (strings6.length > 1) {
			for (int i = 0; i < strings6.length; i++) {
				this.drawSplit(strings6[i], x, y, width, color);
				y += this.splitAndGetHeight(strings6[i], width);
			}
		} else {
			String[] strings8 = text.split(" ");
			int j = 0;

			while (j < strings8.length) {
				String string = strings8[j++] + " ";

				while (j < strings8.length && this.getWidth(string + strings8[j]) < width) {
					string = string + strings8[j++] + " ";
				}

				while (this.getWidth(string) > width) {
					int k = 0;

					while (this.getWidth(string.substring(0, k + 1)) <= width) {
						k++;
					}

					if (string.substring(0, k).trim().length() > 0) {
						this.draw(string.substring(0, k), x, y, color);
						y += 8;
					}

					string = string.substring(k);
				}

				if (string.trim().length() > 0) {
					this.draw(string, x, y, color);
					y += 8;
				}
			}
		}
	}

	public int splitAndGetHeight(String text, int width) {
		String[] strings3 = text.split("\n");
		if (strings3.length > 1) {
			int i = 0;

			for (int j = 0; j < strings3.length; j++) {
				i += this.splitAndGetHeight(strings3[j], width);
			}

			return i;
		} else {
			String[] strings5 = text.split(" ");
			int k = 0;
			int l = 0;

			while (k < strings5.length) {
				String string = strings5[k++] + " ";

				while (k < strings5.length && this.getWidth(string + strings5[k]) < width) {
					string = string + strings5[k++] + " ";
				}

				while (this.getWidth(string) > width) {
					int m = 0;

					while (this.getWidth(string.substring(0, m + 1)) <= width) {
						m++;
					}

					if (string.substring(0, m).trim().length() > 0) {
						l += 8;
					}

					string = string.substring(m);
				}

				if (string.trim().length() > 0) {
					l += 8;
				}
			}

			if (l < 8) {
				l += 8;
			}

			return l;
		}
	}
}
