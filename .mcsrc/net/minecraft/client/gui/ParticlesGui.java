package net.minecraft.client.gui;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public class ParticlesGui extends DrawContext {
	private List<GuiParticle> particles = new ArrayList<>();
	private Minecraft minecraft;

	public ParticlesGui(Minecraft minecraft) {
		this.minecraft = minecraft;
	}

	public void tick() {
		for (int i = 0; i < this.particles.size(); i++) {
			GuiParticle guiParticle = this.particles.get(i);
			guiParticle.tickColor();
			guiParticle.tickPosition(this);
			if (guiParticle.removed) {
				this.particles.remove(i--);
			}
		}
	}

	public void render(float tickDelta) {
		this.minecraft.textureManager.bindTexture(this.minecraft.textureManager.getTextureId("/gui/particles.png"));

		for (int i2 = 0; i2 < this.particles.size(); i2++) {
			GuiParticle guiParticle = this.particles.get(i2);
			int j = (int)(guiParticle.lastX + (guiParticle.x - guiParticle.lastX) * tickDelta - 4.0);
			int k = (int)(guiParticle.lastY + (guiParticle.y - guiParticle.lastY) * tickDelta - 4.0);
			float f = (float)(guiParticle.lastA + (guiParticle.a - guiParticle.lastA) * tickDelta);
			float g = (float)(guiParticle.lastR + (guiParticle.r - guiParticle.lastR) * tickDelta);
			float h = (float)(guiParticle.lastG + (guiParticle.g - guiParticle.lastG) * tickDelta);
			float i9 = (float)(guiParticle.lastB + (guiParticle.b - guiParticle.lastB) * tickDelta);
			GL11.glColor4f(g, h, i9, f);
			this.drawTexture(j, k, 40, 0, 8, 8);
		}
	}
}
