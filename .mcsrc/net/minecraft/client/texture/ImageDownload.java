package net.minecraft.client.texture;

import java.awt.image.BufferedImage;
import java.net.HttpURLConnection;
import java.net.URL;
import javax.imageio.ImageIO;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class ImageDownload {
	public BufferedImage image;
	public int requestCount = 1;
	public int textureId = -1;
	public boolean uploaded = false;

	public ImageDownload(String url, ImageProcessor textureProcessor) {
		(new Thread() {
			@Override
			public void run() {
				Object object1 = null;

				try {
					URL uRL = new URL(url);
					object1 = (HttpURLConnection)uRL.openConnection();
					object1.setDoInput(true);
					object1.setDoOutput(false);
					object1.connect();
					if (object1.getResponseCode() / 100 != 4) {
						if (textureProcessor == null) {
							ImageDownload.this.image = ImageIO.read(object1.getInputStream());
						} else {
							ImageDownload.this.image = textureProcessor.process(ImageIO.read(object1.getInputStream()));
						}

						return;
					}
				} catch (Exception exception) {
					exception.printStackTrace();
					return;
				} finally {
					object1.disconnect();
				}
			}
		}).start();
	}
}
