package net.minecraft.client.particle;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.Tessellator;
import net.minecraft.world.World;

@Environment(EnvType.CLIENT)
public class FlameParticle extends Particle {
	private float initialScale;

	public FlameParticle(World world, double d, double e, double f, double g, double h, double i) {
		super(world, d, e, f, g, h, i);
		this.velocityX = this.velocityX * 0.01F + g;
		this.velocityY = this.velocityY * 0.01F + h;
		this.velocityZ = this.velocityZ * 0.01F + i;
		d += (this.random.nextFloat() - this.random.nextFloat()) * 0.05F;
		e += (this.random.nextFloat() - this.random.nextFloat()) * 0.05F;
		f += (this.random.nextFloat() - this.random.nextFloat()) * 0.05F;
		this.initialScale = this.scale;
		this.red = this.green = this.blue = 1.0F;
		this.maxParticleAge = (int)(8.0 / (Math.random() * 0.8 + 0.2)) + 4;
		this.noClip = true;
		this.textureId = 48;
	}

	@Override
	public void render(
		Tessellator tessellator, float partialTicks, float horizontalSize, float verticalSize, float depthSize, float widthOffset, float heightOffset
	) {
		float f = (this.particleAge + partialTicks) / this.maxParticleAge;
		this.scale = this.initialScale * (1.0F - f * f * 0.5F);
		super.render(tessellator, partialTicks, horizontalSize, verticalSize, depthSize, widthOffset, heightOffset);
	}

	@Override
	public float getBrightnessAtEyes(float tickDelta) {
		float f = (this.particleAge + tickDelta) / this.maxParticleAge;
		if (f < 0.0F) {
			f = 0.0F;
		}

		if (f > 1.0F) {
			f = 1.0F;
		}

		float g = super.getBrightnessAtEyes(tickDelta);
		return g * f + (1.0F - f);
	}

	@Override
	public void tick() {
		this.prevX = this.x;
		this.prevY = this.y;
		this.prevZ = this.z;
		if (this.particleAge++ >= this.maxParticleAge) {
			this.markDead();
		}

		this.move(this.velocityX, this.velocityY, this.velocityZ);
		this.velocityX *= 0.96F;
		this.velocityY *= 0.96F;
		this.velocityZ *= 0.96F;
		if (this.onGround) {
			this.velocityX *= 0.7F;
			this.velocityZ *= 0.7F;
		}
	}
}
