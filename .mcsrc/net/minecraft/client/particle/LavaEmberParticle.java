package net.minecraft.client.particle;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.Tessellator;
import net.minecraft.world.World;

@Environment(EnvType.CLIENT)
public class LavaEmberParticle extends Particle {
	private float initialScale;

	public LavaEmberParticle(World world, double x, double y, double z) {
		super(world, x, y, z, 0.0, 0.0, 0.0);
		this.velocityX *= 0.8F;
		this.velocityY *= 0.8F;
		this.velocityZ *= 0.8F;
		this.velocityY = this.random.nextFloat() * 0.4F + 0.05F;
		this.red = this.green = this.blue = 1.0F;
		this.scale = this.scale * (this.random.nextFloat() * 2.0F + 0.2F);
		this.initialScale = this.scale;
		this.maxParticleAge = (int)(16.0 / (Math.random() * 0.8 + 0.2));
		this.noClip = false;
		this.textureId = 49;
	}

	@Override
	public float getBrightnessAtEyes(float tickDelta) {
		return 1.0F;
	}

	@Override
	public void render(
		Tessellator tessellator, float partialTicks, float horizontalSize, float verticalSize, float depthSize, float widthOffset, float heightOffset
	) {
		float f = (this.particleAge + partialTicks) / this.maxParticleAge;
		this.scale = this.initialScale * (1.0F - f * f);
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

		float f = (float)this.particleAge / this.maxParticleAge;
		if (this.random.nextFloat() > f) {
			this.world.addParticle("smoke", this.x, this.y, this.z, this.velocityX, this.velocityY, this.velocityZ);
		}

		this.velocityY -= 0.03;
		this.move(this.velocityX, this.velocityY, this.velocityZ);
		this.velocityX *= 0.999F;
		this.velocityY *= 0.999F;
		this.velocityZ *= 0.999F;
		if (this.onGround) {
			this.velocityX *= 0.7F;
			this.velocityZ *= 0.7F;
		}
	}
}
