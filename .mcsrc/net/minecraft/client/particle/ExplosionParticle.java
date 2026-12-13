package net.minecraft.client.particle;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.Tessellator;
import net.minecraft.world.World;

@Environment(EnvType.CLIENT)
public class ExplosionParticle extends Particle {
	public ExplosionParticle(World world, double d, double e, double f, double g, double h, double i) {
		super(world, d, e, f, g, h, i);
		this.velocityX = g + (float)(Math.random() * 2.0 - 1.0) * 0.05F;
		this.velocityY = h + (float)(Math.random() * 2.0 - 1.0) * 0.05F;
		this.velocityZ = i + (float)(Math.random() * 2.0 - 1.0) * 0.05F;
		this.red = this.green = this.blue = this.random.nextFloat() * 0.3F + 0.7F;
		this.scale = this.random.nextFloat() * this.random.nextFloat() * 6.0F + 1.0F;
		this.maxParticleAge = (int)(16.0 / (this.random.nextFloat() * 0.8 + 0.2)) + 2;
	}

	@Override
	public void render(
		Tessellator tessellator, float partialTicks, float horizontalSize, float verticalSize, float depthSize, float widthOffset, float heightOffset
	) {
		super.render(tessellator, partialTicks, horizontalSize, verticalSize, depthSize, widthOffset, heightOffset);
	}

	@Override
	public void tick() {
		this.prevX = this.x;
		this.prevY = this.y;
		this.prevZ = this.z;
		if (this.particleAge++ >= this.maxParticleAge) {
			this.markDead();
		}

		this.textureId = 7 - this.particleAge * 8 / this.maxParticleAge;
		this.velocityY += 0.004;
		this.move(this.velocityX, this.velocityY, this.velocityZ);
		this.velocityX *= 0.9F;
		this.velocityY *= 0.9F;
		this.velocityZ *= 0.9F;
		if (this.onGround) {
			this.velocityX *= 0.7F;
			this.velocityZ *= 0.7F;
		}
	}
}
