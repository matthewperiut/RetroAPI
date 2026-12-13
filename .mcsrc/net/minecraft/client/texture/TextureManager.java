package net.minecraft.client.texture;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.render.texture.DynamicTexture;
import net.minecraft.client.resource.pack.TexturePack;
import net.minecraft.client.resource.pack.TexturePacks;
import net.minecraft.client.util.GlAllocationUtils;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public class TextureManager {
	public static boolean MIPMAP = false;
	private HashMap<String, Integer> textures = new HashMap<>();
	private HashMap<String, int[]> colors = new HashMap<>();
	private HashMap<Integer, BufferedImage> images = new HashMap<>();
	private IntBuffer idBuffer = GlAllocationUtils.allocateIntBuffer(1);
	private ByteBuffer imageBuffer = GlAllocationUtils.allocateByteBuffer(1048576);
	private List<DynamicTexture> dynamicTextures = new ArrayList<>();
	private Map<String, ImageDownload> downloadedImages = new HashMap<>();
	private GameOptions gameOptions;
	private boolean clamp = false;
	private boolean blur = false;
	private TexturePacks texturePacks;
	private BufferedImage image = new BufferedImage(64, 64, 2);

	public TextureManager(TexturePacks texturePacks, GameOptions options) {
		this.texturePacks = texturePacks;
		this.gameOptions = options;
		Graphics graphics = this.image.getGraphics();
		graphics.setColor(Color.WHITE);
		graphics.fillRect(0, 0, 64, 64);
		graphics.setColor(Color.BLACK);
		graphics.drawString("missingtex", 1, 10);
		graphics.dispose();
	}

	public int[] getColors(String path) {
		TexturePack texturePack = this.texturePacks.selected;
		int[] is = this.colors.get(path);
		if (is != null) {
			return is;
		}

		try {
			Object object4 = null;
			if (path.startsWith("##")) {
				object4 = this.readColors(this.rescale(this.readImage(texturePack.getResource(path.substring(2)))));
			} else if (path.startsWith("%clamp%")) {
				this.clamp = true;
				object4 = this.readColors(this.readImage(texturePack.getResource(path.substring(7))));
				this.clamp = false;
			} else if (path.startsWith("%blur%")) {
				this.blur = true;
				object4 = this.readColors(this.readImage(texturePack.getResource(path.substring(6))));
				this.blur = false;
			} else {
				InputStream inputStream = texturePack.getResource(path);
				if (inputStream == null) {
					object4 = this.readColors(this.image);
				} else {
					object4 = this.readColors(this.readImage(inputStream));
				}
			}

			this.colors.put(path, (int[])object4);
			return (int[])object4;
		} catch (IOException iOException) {
			iOException.printStackTrace();
			int[] os = this.readColors(this.image);
			this.colors.put(path, os);
			return os;
		}
	}

	private int[] readColors(BufferedImage image) {
		int i = image.getWidth();
		int j = image.getHeight();
		int[] is = new int[i * j];
		image.getRGB(0, 0, i, j, is, 0, i);
		return is;
	}

	private int[] readColors(BufferedImage image, int[] colors) {
		int i = image.getWidth();
		int j = image.getHeight();
		image.getRGB(0, 0, i, j, colors, 0, i);
		return colors;
	}

	public int getTextureId(String path) {
		TexturePack texturePack = this.texturePacks.selected;
		Integer integer = this.textures.get(path);
		if (integer != null) {
			return integer;
		}

		try {
			((Buffer)this.idBuffer).clear();
			GlAllocationUtils.generateTextureNames(this.idBuffer);
			int i = this.idBuffer.get(0);
			if (path.startsWith("##")) {
				this.load(this.rescale(this.readImage(texturePack.getResource(path.substring(2)))), i);
			} else if (path.startsWith("%clamp%")) {
				this.clamp = true;
				this.load(this.readImage(texturePack.getResource(path.substring(7))), i);
				this.clamp = false;
			} else if (path.startsWith("%blur%")) {
				this.blur = true;
				this.load(this.readImage(texturePack.getResource(path.substring(6))), i);
				this.blur = false;
			} else {
				InputStream inputStream = texturePack.getResource(path);
				if (inputStream == null) {
					this.load(this.image, i);
				} else {
					this.load(this.readImage(inputStream), i);
				}
			}

			this.textures.put(path, i);
			return i;
		} catch (IOException iOException) {
			iOException.printStackTrace();
			GlAllocationUtils.generateTextureNames(this.idBuffer);
			int j = this.idBuffer.get(0);
			this.load(this.image, j);
			this.textures.put(path, j);
			return j;
		}
	}

	private BufferedImage rescale(BufferedImage image) {
		int i = image.getWidth() / 16;
		BufferedImage bufferedImage = new BufferedImage(16, image.getHeight() * i, 2);
		Graphics graphics = bufferedImage.getGraphics();

		for (int j = 0; j < i; j++) {
			graphics.drawImage(image, -j * 16, j * image.getHeight(), null);
		}

		graphics.dispose();
		return bufferedImage;
	}

	public int load(BufferedImage image) {
		((Buffer)this.idBuffer).clear();
		GlAllocationUtils.generateTextureNames(this.idBuffer);
		int i = this.idBuffer.get(0);
		this.load(image, i);
		this.images.put(i, image);
		return i;
	}

	public void load(BufferedImage image, int id) {
		GL11.glBindTexture(3553, id);
		if (MIPMAP) {
			GL11.glTexParameteri(3553, 10241, 9986);
			GL11.glTexParameteri(3553, 10240, 9728);
		} else {
			GL11.glTexParameteri(3553, 10241, 9728);
			GL11.glTexParameteri(3553, 10240, 9728);
		}

		if (this.blur) {
			GL11.glTexParameteri(3553, 10241, 9729);
			GL11.glTexParameteri(3553, 10240, 9729);
		}

		if (this.clamp) {
			GL11.glTexParameteri(3553, 10242, 10496);
			GL11.glTexParameteri(3553, 10243, 10496);
		} else {
			GL11.glTexParameteri(3553, 10242, 10497);
			GL11.glTexParameteri(3553, 10243, 10497);
		}

		int i = image.getWidth();
		int j = image.getHeight();
		int[] is = new int[i * j];
		byte[] bs = new byte[i * j * 4];
		image.getRGB(0, 0, i, j, is, 0, i);

		for (int k = 0; k < is.length; k++) {
			int l = is[k] >> 24 & 0xFF;
			int n = is[k] >> 16 & 0xFF;
			int p = is[k] >> 8 & 0xFF;
			int r = is[k] & 0xFF;
			if (this.gameOptions != null && this.gameOptions.anaglyph3d) {
				int t = (n * 30 + p * 59 + r * 11) / 100;
				int v = (n * 30 + p * 70) / 100;
				int x = (n * 30 + r * 70) / 100;
				n = t;
				p = v;
				r = x;
			}

			bs[k * 4 + 0] = (byte)n;
			bs[k * 4 + 1] = (byte)p;
			bs[k * 4 + 2] = (byte)r;
			bs[k * 4 + 3] = (byte)l;
		}

		((Buffer)this.imageBuffer).clear();
		this.imageBuffer.put(bs);
		((Buffer)this.imageBuffer).position(0).limit(bs.length);
		GL11.glTexImage2D(3553, 0, 6408, i, j, 0, 6408, 5121, this.imageBuffer);
		if (MIPMAP) {
			for (int var18 = 1; var18 <= 4; var18++) {
				int m = i >> var18 - 1;
				int o = i >> var18;
				int q = j >> var18;

				for (int s = 0; s < o; s++) {
					for (int u = 0; u < q; u++) {
						int w = this.imageBuffer.getInt((s * 2 + 0 + (u * 2 + 0) * m) * 4);
						int y = this.imageBuffer.getInt((s * 2 + 1 + (u * 2 + 0) * m) * 4);
						int z = this.imageBuffer.getInt((s * 2 + 1 + (u * 2 + 1) * m) * 4);
						int a = this.imageBuffer.getInt((s * 2 + 0 + (u * 2 + 1) * m) * 4);
						int b = this.crispBlend(this.crispBlend(w, y), this.crispBlend(z, a));
						this.imageBuffer.putInt((s + u * o) * 4, b);
					}
				}

				GL11.glTexImage2D(3553, var18, 6408, o, q, 0, 6408, 5121, this.imageBuffer);
			}
		}
	}

	public void bind(int[] colors, int width, int height, int id) {
		GL11.glBindTexture(3553, id);
		if (MIPMAP) {
			GL11.glTexParameteri(3553, 10241, 9986);
			GL11.glTexParameteri(3553, 10240, 9728);
		} else {
			GL11.glTexParameteri(3553, 10241, 9728);
			GL11.glTexParameteri(3553, 10240, 9728);
		}

		if (this.blur) {
			GL11.glTexParameteri(3553, 10241, 9729);
			GL11.glTexParameteri(3553, 10240, 9729);
		}

		if (this.clamp) {
			GL11.glTexParameteri(3553, 10242, 10496);
			GL11.glTexParameteri(3553, 10243, 10496);
		} else {
			GL11.glTexParameteri(3553, 10242, 10497);
			GL11.glTexParameteri(3553, 10243, 10497);
		}

		byte[] bs = new byte[width * height * 4];

		for (int i = 0; i < colors.length; i++) {
			int j = colors[i] >> 24 & 0xFF;
			int k = colors[i] >> 16 & 0xFF;
			int l = colors[i] >> 8 & 0xFF;
			int m = colors[i] & 0xFF;
			if (this.gameOptions != null && this.gameOptions.anaglyph3d) {
				int n = (k * 30 + l * 59 + m * 11) / 100;
				int o = (k * 30 + l * 70) / 100;
				int p = (k * 30 + m * 70) / 100;
				k = n;
				l = o;
				m = p;
			}

			bs[i * 4 + 0] = (byte)k;
			bs[i * 4 + 1] = (byte)l;
			bs[i * 4 + 2] = (byte)m;
			bs[i * 4 + 3] = (byte)j;
		}

		((Buffer)this.imageBuffer).clear();
		this.imageBuffer.put(bs);
		((Buffer)this.imageBuffer).position(0).limit(bs.length);
		GL11.glTexSubImage2D(3553, 0, 0, 0, width, height, 6408, 5121, this.imageBuffer);
	}

	public void delete(int textureId) {
		this.images.remove(textureId);
		((Buffer)this.idBuffer).clear();
		this.idBuffer.put(textureId);
		((Buffer)this.idBuffer).flip();
		GL11.glDeleteTextures(this.idBuffer);
	}

	public int downloadTexture(String url, String backup) {
		ImageDownload imageDownload = this.downloadedImages.get(url);
		if (imageDownload != null && imageDownload.image != null && !imageDownload.uploaded) {
			if (imageDownload.textureId < 0) {
				imageDownload.textureId = this.load(imageDownload.image);
			} else {
				this.load(imageDownload.image, imageDownload.textureId);
			}

			imageDownload.uploaded = true;
		}

		if (imageDownload != null && imageDownload.textureId >= 0) {
			return imageDownload.textureId;
		} else {
			return backup == null ? -1 : this.getTextureId(backup);
		}
	}

	public ImageDownload downloadImage(String url, ImageProcessor processor) {
		ImageDownload imageDownload = this.downloadedImages.get(url);
		if (imageDownload == null) {
			this.downloadedImages.put(url, new ImageDownload(url, processor));
		} else {
			imageDownload.requestCount++;
		}

		return imageDownload;
	}

	public void releaseImage(String url) {
		ImageDownload imageDownload = this.downloadedImages.get(url);
		if (imageDownload != null) {
			imageDownload.requestCount--;
			if (imageDownload.requestCount == 0) {
				if (imageDownload.textureId >= 0) {
					this.delete(imageDownload.textureId);
				}

				this.downloadedImages.remove(url);
			}
		}
	}

	public void addDynamicTexture(DynamicTexture texture) {
		this.dynamicTextures.add(texture);
		texture.tick();
	}

	public void tick() {
		for (int i = 0; i < this.dynamicTextures.size(); i++) {
			DynamicTexture dynamicTexture2 = this.dynamicTextures.get(i);
			dynamicTexture2.anaglyph = this.gameOptions.anaglyph3d;
			dynamicTexture2.tick();
			((Buffer)this.imageBuffer).clear();
			this.imageBuffer.put(dynamicTexture2.pixels);
			((Buffer)this.imageBuffer).position(0).limit(dynamicTexture2.pixels.length);
			dynamicTexture2.bind(this);

			for (int j = 0; j < dynamicTexture2.replicate; j++) {
				for (int l = 0; l < dynamicTexture2.replicate; l++) {
					GL11.glTexSubImage2D(3553, 0, dynamicTexture2.sprite % 16 * 16 + j * 16, dynamicTexture2.sprite / 16 * 16 + l * 16, 16, 16, 6408, 5121, this.imageBuffer);
					if (MIPMAP) {
						for (int n = 1; n <= 4; n++) {
							int p = 16 >> n - 1;
							int r = 16 >> n;

							for (int t = 0; t < r; t++) {
								for (int v = 0; v < r; v++) {
									int x = this.imageBuffer.getInt((t * 2 + 0 + (v * 2 + 0) * p) * 4);
									int z = this.imageBuffer.getInt((t * 2 + 1 + (v * 2 + 0) * p) * 4);
									int b = this.imageBuffer.getInt((t * 2 + 1 + (v * 2 + 1) * p) * 4);
									int d = this.imageBuffer.getInt((t * 2 + 0 + (v * 2 + 1) * p) * 4);
									int e = this.smoothBlend(this.smoothBlend(x, z), this.smoothBlend(b, d));
									this.imageBuffer.putInt((t + v * r) * 4, e);
								}
							}

							GL11.glTexSubImage2D(3553, n, dynamicTexture2.sprite % 16 * r, dynamicTexture2.sprite / 16 * r, r, r, 6408, 5121, this.imageBuffer);
						}
					}
				}
			}
		}

		for (int var15 = 0; var15 < this.dynamicTextures.size(); var15++) {
			DynamicTexture dynamicTexture3 = this.dynamicTextures.get(var15);
			if (dynamicTexture3.copyTo > 0) {
				((Buffer)this.imageBuffer).clear();
				this.imageBuffer.put(dynamicTexture3.pixels);
				((Buffer)this.imageBuffer).position(0).limit(dynamicTexture3.pixels.length);
				GL11.glBindTexture(3553, dynamicTexture3.copyTo);
				GL11.glTexSubImage2D(3553, 0, 0, 0, 16, 16, 6408, 5121, this.imageBuffer);
				if (MIPMAP) {
					for (int k = 1; k <= 4; k++) {
						int m = 16 >> k - 1;
						int o = 16 >> k;

						for (int q = 0; q < o; q++) {
							for (int s = 0; s < o; s++) {
								int u = this.imageBuffer.getInt((q * 2 + 0 + (s * 2 + 0) * m) * 4);
								int w = this.imageBuffer.getInt((q * 2 + 1 + (s * 2 + 0) * m) * 4);
								int y = this.imageBuffer.getInt((q * 2 + 1 + (s * 2 + 1) * m) * 4);
								int a = this.imageBuffer.getInt((q * 2 + 0 + (s * 2 + 1) * m) * 4);
								int c = this.smoothBlend(this.smoothBlend(u, w), this.smoothBlend(y, a));
								this.imageBuffer.putInt((q + s * o) * 4, c);
							}
						}

						GL11.glTexSubImage2D(3553, k, 0, 0, o, o, 6408, 5121, this.imageBuffer);
					}
				}
			}
		}
	}

	private int smoothBlend(int color1, int color2) {
		int i = (color1 & 0xFF000000) >> 24 & 0xFF;
		int j = (color2 & 0xFF000000) >> 24 & 0xFF;
		return (i + j >> 1 << 24) + ((color1 & 16711422) + (color2 & 16711422) >> 1);
	}

	private int crispBlend(int color1, int color2) {
		int i = (color1 & 0xFF000000) >> 24 & 0xFF;
		int j = (color2 & 0xFF000000) >> 24 & 0xFF;
		int k = 255;
		if (i + j == 0) {
			i = 1;
			j = 1;
			k = 0;
		}

		int l = (color1 >> 16 & 0xFF) * i;
		int m = (color1 >> 8 & 0xFF) * i;
		int n = (color1 & 0xFF) * i;
		int o = (color2 >> 16 & 0xFF) * j;
		int p = (color2 >> 8 & 0xFF) * j;
		int q = (color2 & 0xFF) * j;
		int r = (l + o) / (i + j);
		int s = (m + p) / (i + j);
		int t = (n + q) / (i + j);
		return k << 24 | r << 16 | s << 8 | t;
	}

	public void reload() {
		TexturePack texturePack = this.texturePacks.selected;

		for (int i : this.images.keySet()) {
			BufferedImage bufferedImage7 = this.images.get(i);
			this.load(bufferedImage7, i);
		}

		for (ImageDownload imageDownload : this.downloadedImages.values()) {
			imageDownload.uploaded = false;
		}

		for (String string5 : this.textures.keySet()) {
			try {
				BufferedImage bufferedImage11;
				if (string5.startsWith("##")) {
					bufferedImage11 = this.rescale(this.readImage(texturePack.getResource(string5.substring(2))));
				} else if (string5.startsWith("%clamp%")) {
					this.clamp = true;
					bufferedImage11 = this.readImage(texturePack.getResource(string5.substring(7)));
				} else if (string5.startsWith("%blur%")) {
					this.blur = true;
					bufferedImage11 = this.readImage(texturePack.getResource(string5.substring(6)));
				} else {
					bufferedImage11 = this.readImage(texturePack.getResource(string5));
				}

				int j = this.textures.get(string5);
				this.load(bufferedImage11, j);
				this.blur = false;
				this.clamp = false;
			} catch (IOException iOException12) {
				iOException12.printStackTrace();
			}
		}

		for (String string6 : this.colors.keySet()) {
			try {
				BufferedImage bufferedImage17;
				if (string6.startsWith("##")) {
					bufferedImage17 = this.rescale(this.readImage(texturePack.getResource(string6.substring(2))));
				} else if (string6.startsWith("%clamp%")) {
					this.clamp = true;
					bufferedImage17 = this.readImage(texturePack.getResource(string6.substring(7)));
				} else if (string6.startsWith("%blur%")) {
					this.blur = true;
					bufferedImage17 = this.readImage(texturePack.getResource(string6.substring(6)));
				} else {
					bufferedImage17 = this.readImage(texturePack.getResource(string6));
				}

				this.readColors(bufferedImage17, this.colors.get(string6));
				this.blur = false;
				this.clamp = false;
			} catch (IOException iOException18) {
				iOException18.printStackTrace();
			}
		}
	}

	private BufferedImage readImage(InputStream stream) throws IOException {
		BufferedImage bufferedImage = ImageIO.read(stream);
		stream.close();
		return bufferedImage;
	}

	public void bindTexture(int id) {
		if (id >= 0) {
			GL11.glBindTexture(3553, id);
		}
	}
}
