package net.minecraft.client;

import java.awt.Canvas;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.image.BufferedImage;
import java.io.IOException;
import javax.imageio.ImageIO;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
class LogoCanvas extends Canvas {
	private BufferedImage logo;

	public LogoCanvas() {
		try {
			this.logo = ImageIO.read(CrashReportPanel.class.getResource("/gui/logo.png"));
		} catch (IOException var2) {
		}

		int i = 100;
		this.setPreferredSize(new Dimension(i, i));
		this.setMinimumSize(new Dimension(i, i));
	}

	@Override
	public void paint(Graphics graphics) {
		super.paint(graphics);
		graphics.drawImage(this.logo, this.getWidth() / 2 - this.logo.getWidth() / 2, 32, null);
	}
}
