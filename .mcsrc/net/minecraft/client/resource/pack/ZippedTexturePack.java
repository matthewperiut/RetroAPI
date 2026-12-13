package net.minecraft.client.resource.pack;

import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import javax.imageio.ImageIO;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public class ZippedTexturePack extends TexturePack {
	private ZipFile zip;
	private int iconId = -1;
	private BufferedImage icon;
	private File file;

	public ZippedTexturePack(File file) throws IOException {
		this.name = file.getName();
		this.file = file;
	}

	private String trim(String line) {
		if (line != null && line.length() > 34) {
			line = line.substring(0, 34);
		}

		return line;
	}

	@Override
	public void load(Minecraft minecraft) {
		Object object2 = null;
		Object object4 = null;

		try {
			object2 = new ZipFile(this.file);

			try {
				object4 = object2.getInputStream(object2.getEntry("pack.txt"));
				BufferedReader bufferedReader = new BufferedReader(new InputStreamReader((InputStream)object4));
				this.descriptionLine1 = this.trim(bufferedReader.readLine());
				this.descriptionLine2 = this.trim(bufferedReader.readLine());
				bufferedReader.close();
				object4.close();
			} catch (Exception object7) {
			}

			try {
				object4 = object2.getInputStream(object2.getEntry("pack.png"));
				this.icon = ImageIO.read((InputStream)object4);
				object4.close();
			} catch (Exception var19) {
			}

			object2.close();
		} catch (Exception exception9) {
			exception9.printStackTrace();
		} finally {
			try {
				object4.close();
			} catch (Exception var18) {
			}

			try {
				object2.close();
			} catch (Exception var17) {
			}
		}
	}

	@Override
	public void unload(Minecraft minecraft) {
		if (this.icon != null) {
			minecraft.textureManager.delete(this.iconId);
		}

		this.close();
	}

	@Override
	public void bindIcon(Minecraft minecraft) {
		if (this.icon != null && this.iconId < 0) {
			this.iconId = minecraft.textureManager.load(this.icon);
		}

		if (this.icon != null) {
			minecraft.textureManager.bindTexture(this.iconId);
		} else {
			GL11.glBindTexture(3553, minecraft.textureManager.getTextureId("/gui/unknown_pack.png"));
		}
	}

	@Override
	public void open() {
		try {
			this.zip = new ZipFile(this.file);
		} catch (Exception var2) {
		}
	}

	@Override
	public void close() {
		try {
			this.zip.close();
		} catch (Exception var2) {
		}

		this.zip = null;
	}

	@Override
	public InputStream getResource(String path) {
		try {
			ZipEntry zipEntry = this.zip.getEntry(path.substring(1));
			if (zipEntry != null) {
				return this.zip.getInputStream(zipEntry);
			}
		} catch (Exception object) {
		}

		return TexturePack.class.getResourceAsStream(path);
	}
}
