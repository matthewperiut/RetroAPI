package net.minecraft.client.particle;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.Tessellator;
import net.minecraft.world.World;

@Environment(EnvType.CLIENT)
public class PortalParticle extends Particle {
	private float initialScale;
	private double initialX;
	private double initialY;
	private double initialZ;

	public PortalParticle(World world, double d, double e, double f, double g, double h, double i) {
		super(world, d, e, f, g, h, i);
		this.velocityX = g;
		this.velocityY = h;
		this.velocityZ = i;
		this.initialX = this.x = d;
		this.initialY = this.y = e;
		this.initialZ = this.z = f;
		float f8 = this.random.nextFloat() * 0.6F + 0.4F;
		this.initialScale = this.scale = this.random.nextFloat() * 0.2F + 0.5F;
		this.red = this.green = this.blue = 1.0F * f8;
		this.green *= 0.3F;
		this.red *= 0.9F;
		this.maxParticleAge = (int)(Math.random() * 10.0) + 40;
		this.noClip = true;
		this.textureId = (int)(Math.random() * 8.0);
	}

	@Override
	public void render(
		Tessellator tessellator, float partialTicks, float horizontalSize, float verticalSize, float depthSize, float widthOffset, float heightOffset
	) {
		float f = (this.particleAge + partialTicks) / this.maxParticleAge;
		f = 1.0F - f;
		f *= f;
		f = 1.0F - f;
		this.scale = this.initialScale * f;
		super.render(tessellator, partialTicks, horizontalSize, verticalSize, depthSize, widthOffset, heightOffset);
	}

	@Override
	public float getBrightnessAtEyes(float tickDelta) {
		float f = super.getBrightnessAtEyes(tickDelta);
		float g = (float)this.particleAge / this.maxParticleAge;
		g *= g;
		g *= g;
		return f * (1.0F - g) + g;
	}

	@Override
	public void tick() {
		this.prevX = this.x;
		this.prevY = this.y;
		this.prevZ = this.z;
		float f = (float)this.particleAge / this.maxParticleAge;
		float g = f;
		f = -f + f * f * 2.0F;
		f = 1.0F - f;
		this.x = this.initialX + this.velocityX * f;
		this.y = this.initialY + this.velocityY * f + (1.0F - g);
		this.z = this.initialZ + this.velocityZ * f;
		if (this.particleAge++ >= this.maxParticleAge) {
			this.markDead();
		}
	}
}
