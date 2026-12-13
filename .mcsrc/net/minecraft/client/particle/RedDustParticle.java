package net.minecraft.client.particle;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.Tessellator;
import net.minecraft.world.World;

@Environment(EnvType.CLIENT)
public class RedDustParticle extends Particle {
	float startScale;

	public RedDustParticle(World world, double x, double y, double z, float velocityX, float velocityY, float velocityZ) {
		this(world, x, y, z, 1.0F, velocityX, velocityY, velocityZ);
	}

	public RedDustParticle(World world, double x, double y, double z, float scale, float red, float green, float blue) {
		super(world, x, y, z, 0.0, 0.0, 0.0);
		this.velocityX *= 0.1F;
		this.velocityY *= 0.1F;
		this.velocityZ *= 0.1F;
		if (red == 0.0F) {
			red = 1.0F;
		}

		float f = (float)Math.random() * 0.4F + 0.6F;
		this.red = ((float)(Math.random() * 0.2F) + 0.8F) * red * f;
		this.green = ((float)(Math.random() * 0.2F) + 0.8F) * green * f;
		this.blue = ((float)(Math.random() * 0.2F) + 0.8F) * blue * f;
		this.scale *= 0.75F;
		this.scale *= scale;
		this.startScale = this.scale;
		this.maxParticleAge = (int)(8.0 / (Math.random() * 0.8 + 0.2));
		this.maxParticleAge = (int)(this.maxParticleAge * scale);
		this.noClip = false;
	}

	@Override
	public void render(
		Tessellator tessellator, float partialTicks, float horizontalSize, float verticalSize, float depthSize, float widthOffset, float heightOffset
	) {
		float f = (this.particleAge + partialTicks) / this.maxParticleAge * 32.0F;
		if (f < 0.0F) {
			f = 0.0F;
		}

		if (f > 1.0F) {
			f = 1.0F;
		}

		this.scale = this.startScale * f;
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
		this.move(this.velocityX, this.velocityY, this.velocityZ);
		if (this.y == this.prevY) {
			this.velocityX *= 1.1;
			this.velocityZ *= 1.1;
		}

		this.velocityX *= 0.96F;
		this.velocityY *= 0.96F;
		this.velocityZ *= 0.96F;
		if (this.onGround) {
			this.velocityX *= 0.7F;
			this.velocityZ *= 0.7F;
		}
	}
}
