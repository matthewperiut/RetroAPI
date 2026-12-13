package net.minecraft.client.particle;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.texture.TextureManager;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public class FootstepParticle extends Particle {
	private int footstepAge = 0;
	private int footstepMaxAge = 0;
	private TextureManager textureManager;

	public FootstepParticle(TextureManager textureManager, World world, double x, double y, double z) {
		super(world, x, y, z, 0.0, 0.0, 0.0);
		this.textureManager = textureManager;
		this.velocityX = this.velocityY = this.velocityZ = 0.0;
		this.footstepMaxAge = 200;
	}

	@Override
	public void render(
		Tessellator tessellator, float partialTicks, float horizontalSize, float verticalSize, float depthSize, float widthOffset, float heightOffset
	) {
		float f = (this.footstepAge + partialTicks) / this.footstepMaxAge;
		f *= f;
		float g = 2.0F - f * 2.0F;
		if (g > 1.0F) {
			g = 1.0F;
		}

		g *= 0.2F;
		GL11.glDisable(2896);
		float h = 0.125F;
		float i = (float)(this.x - xOffset);
		float j = (float)(this.y - yOffset);
		float k = (float)(this.z - zOffset);
		float l = this.world.getLuminance(MathHelper.floor(this.x), MathHelper.floor(this.y), MathHelper.floor(this.z));
		this.textureManager.bindTexture(this.textureManager.getTextureId("/misc/footprint.png"));
		GL11.glEnable(3042);
		GL11.glBlendFunc(770, 771);
		tessellator.startQuads();
		tessellator.color(l, l, l, g);
		tessellator.vertex(i - h, j, k + h, 0.0, 1.0);
		tessellator.vertex(i + h, j, k + h, 1.0, 1.0);
		tessellator.vertex(i + h, j, k - h, 1.0, 0.0);
		tessellator.vertex(i - h, j, k - h, 0.0, 0.0);
		tessellator.draw();
		GL11.glDisable(3042);
		GL11.glEnable(2896);
	}

	@Override
	public void tick() {
		this.footstepAge++;
		if (this.footstepAge == this.footstepMaxAge) {
			this.markDead();
		}
	}

	@Override
	public int getGroup() {
		return 3;
	}
}
