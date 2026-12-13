package net.minecraft.client.render;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.LoadingDisplay;
import net.minecraft.client.util.ScreenScaler;
import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public class ProgressRenderer implements LoadingDisplay {
	private String stage = "";
	private Minecraft minecraft;
	private String title = "";
	private long lastTime = System.currentTimeMillis();
	private boolean noAbort = false;

	public ProgressRenderer(Minecraft minecraft) {
		this.minecraft = minecraft;
	}

	public void progressStart(String title) {
		this.noAbort = false;
		this.start(title);
	}

	@Override
	public void progressStartNoAbort(String title) {
		this.noAbort = true;
		this.start(this.title);
	}

	public void start(String title) {
		if (!this.minecraft.running) {
			if (!this.noAbort) {
				throw new ProgressRenderError();
			}
		} else {
			this.title = title;
			ScreenScaler screenScaler = new ScreenScaler(this.minecraft.options, this.minecraft.displayWidth, this.minecraft.displayHeight);
			GL11.glClear(256);
			GL11.glMatrixMode(5889);
			GL11.glLoadIdentity();
			GL11.glOrtho(0.0, screenScaler.rawScaledWidth, screenScaler.rawScaledHeight, 0.0, 100.0, 300.0);
			GL11.glMatrixMode(5888);
			GL11.glLoadIdentity();
			GL11.glTranslatef(0.0F, 0.0F, -200.0F);
		}
	}

	@Override
	public void progressStage(String stage) {
		if (!this.minecraft.running) {
			if (!this.noAbort) {
				throw new ProgressRenderError();
			}
		} else {
			this.lastTime = 0L;
			this.stage = stage;
			this.progressStagePercentage(-1);
			this.lastTime = 0L;
		}
	}

	@Override
	public void progressStagePercentage(int percentage) {
		if (!this.minecraft.running) {
			if (!this.noAbort) {
				throw new ProgressRenderError();
			}
		} else {
			long l2 = System.currentTimeMillis();
			if (l2 - this.lastTime >= 20L) {
				this.lastTime = l2;
				ScreenScaler screenScaler = new ScreenScaler(this.minecraft.options, this.minecraft.displayWidth, this.minecraft.displayHeight);
				int i = screenScaler.getScaledWidth();
				int j = screenScaler.getScaledHeight();
				GL11.glClear(256);
				GL11.glMatrixMode(5889);
				GL11.glLoadIdentity();
				GL11.glOrtho(0.0, screenScaler.rawScaledWidth, screenScaler.rawScaledHeight, 0.0, 100.0, 300.0);
				GL11.glMatrixMode(5888);
				GL11.glLoadIdentity();
				GL11.glTranslatef(0.0F, 0.0F, -200.0F);
				GL11.glClear(16640);
				Tessellator tessellator = Tessellator.INSTANCE;
				int k = this.minecraft.textureManager.getTextureId("/gui/background.png");
				GL11.glBindTexture(3553, k);
				float f = 32.0F;
				tessellator.startQuads();
				tessellator.color(4210752);
				tessellator.vertex(0.0, j, 0.0, 0.0, j / f);
				tessellator.vertex(i, j, 0.0, i / f, j / f);
				tessellator.vertex(i, 0.0, 0.0, i / f, 0.0);
				tessellator.vertex(0.0, 0.0, 0.0, 0.0, 0.0);
				tessellator.draw();
				if (percentage >= 0) {
					int l9 = 100;
					int m = 2;
					int n = i / 2 - l9 / 2;
					int o = j / 2 + 16;
					GL11.glDisable(3553);
					tessellator.startQuads();
					tessellator.color(8421504);
					tessellator.vertex(n, o, 0.0);
					tessellator.vertex(n, o + m, 0.0);
					tessellator.vertex(n + l9, o + m, 0.0);
					tessellator.vertex(n + l9, o, 0.0);
					tessellator.color(8454016);
					tessellator.vertex(n, o, 0.0);
					tessellator.vertex(n, o + m, 0.0);
					tessellator.vertex(n + percentage, o + m, 0.0);
					tessellator.vertex(n + percentage, o, 0.0);
					tessellator.draw();
					GL11.glEnable(3553);
				}

				this.minecraft.textRenderer.drawWithShadow(this.title, (i - this.minecraft.textRenderer.getWidth(this.title)) / 2, j / 2 - 4 - 16, 16777215);
				this.minecraft.textRenderer.drawWithShadow(this.stage, (i - this.minecraft.textRenderer.getWidth(this.stage)) / 2, j / 2 - 4 + 8, 16777215);
				Display.update();

				try {
					Thread.yield();
				} catch (Exception var14) {
				}
			}
		}
	}
}
