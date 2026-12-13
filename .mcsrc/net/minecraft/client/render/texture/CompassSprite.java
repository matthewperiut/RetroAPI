package net.minecraft.client.render.texture;

import java.awt.image.BufferedImage;
import java.io.IOException;
import javax.imageio.ImageIO;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.item.Item;
import net.minecraft.util.math.Vec3i;

@Environment(EnvType.CLIENT)
public class CompassSprite extends DynamicTexture {
	private Minecraft minecraft;
	private int[] compass = new int[256];
	private double angle;
	private double angleDelta;

	public CompassSprite(Minecraft minecraft) {
		super(Item.COMPASS.getTextureId(0));
		this.minecraft = minecraft;
		this.atlas = 1;

		try {
			BufferedImage bufferedImage = ImageIO.read(Minecraft.class.getResource("/gui/items.png"));
			int i = this.sprite % 16 * 16;
			int j = this.sprite / 16 * 16;
			bufferedImage.getRGB(i, j, 16, 16, this.compass, 0, 16);
		} catch (IOException iOException) {
			iOException.printStackTrace();
		}
	}

	@Override
	public void tick() {
		for (int i1 = 0; i1 < 256; i1++) {
			int j = this.compass[i1] >> 24 & 0xFF;
			int k = this.compass[i1] >> 16 & 0xFF;
			int l = this.compass[i1] >> 8 & 0xFF;
			int m = this.compass[i1] >> 0 & 0xFF;
			if (this.anaglyph) {
				int n = (k * 30 + l * 59 + m * 11) / 100;
				int o = (k * 30 + l * 70) / 100;
				int p = (k * 30 + m * 70) / 100;
				k = n;
				l = o;
				m = p;
			}

			this.pixels[i1 * 4 + 0] = (byte)k;
			this.pixels[i1 * 4 + 1] = (byte)l;
			this.pixels[i1 * 4 + 2] = (byte)m;
			this.pixels[i1 * 4 + 3] = (byte)j;
		}

		double d2 = 0.0;
		if (this.minecraft.world != null && this.minecraft.player != null) {
			Vec3i vec3i = this.minecraft.world.getSpawnPos();
			double f8 = vec3i.x - this.minecraft.player.x;
			double h12 = vec3i.z - this.minecraft.player.z;
			d2 = (this.minecraft.player.yaw - 90.0F) * Math.PI / 180.0 - Math.atan2(h12, f8);
			if (this.minecraft.world.dimension.isNether) {
				d2 = Math.random() * (float) Math.PI * 2.0;
			}
		}

		double e6 = d2 - this.angle;

		while (e6 < -Math.PI) {
			e6 += Math.PI * 2;
		}

		while (e6 >= Math.PI) {
			e6 -= Math.PI * 2;
		}

		if (e6 < -1.0) {
			e6 = -1.0;
		}

		if (e6 > 1.0) {
			e6 = 1.0;
		}

		this.angleDelta += e6 * 0.1;
		this.angleDelta *= 0.8;
		this.angle = this.angle + this.angleDelta;
		double g10 = Math.sin(this.angle);
		double i14 = Math.cos(this.angle);

		for (int q = -4; q <= 4; q++) {
			int r = (int)(8.5 + i14 * q * 0.3);
			int t = (int)(7.5 - g10 * q * 0.3 * 0.5);
			int v = t * 16 + r;
			int x = 100;
			int z = 100;
			int b = 100;
			int d29 = 255;
			if (this.anaglyph) {
				int f31 = (x * 30 + z * 59 + b * 11) / 100;
				int h33 = (x * 30 + z * 70) / 100;
				int ij = (x * 30 + b * 70) / 100;
				x = f31;
				z = h33;
				b = ij;
			}

			this.pixels[v * 4 + 0] = (byte)x;
			this.pixels[v * 4 + 1] = (byte)z;
			this.pixels[v * 4 + 2] = (byte)b;
			this.pixels[v * 4 + 3] = (byte)d29;
		}

		for (int var27 = -8; var27 <= 16; var27++) {
			int s = (int)(8.5 + g10 * var27 * 0.3);
			int u = (int)(7.5 + i14 * var27 * 0.3 * 0.5);
			int w = u * 16 + s;
			int y = var27 >= 0 ? 255 : 100;
			int a = var27 >= 0 ? 20 : 100;
			int c = var27 >= 0 ? 20 : 100;
			int e30 = 255;
			if (this.anaglyph) {
				int g32 = (y * 30 + a * 59 + c * 11) / 100;
				int ii = (y * 30 + a * 70) / 100;
				int ik = (y * 30 + c * 70) / 100;
				y = g32;
				a = ii;
				c = ik;
			}

			this.pixels[w * 4 + 0] = (byte)y;
			this.pixels[w * 4 + 1] = (byte)a;
			this.pixels[w * 4 + 2] = (byte)c;
			this.pixels[w * 4 + 3] = (byte)e30;
		}
	}
}
