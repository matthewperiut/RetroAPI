package net.minecraft.client.particle;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.LiquidBlock;
import net.minecraft.block.material.Material;
import net.minecraft.client.render.Tessellator;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

@Environment(EnvType.CLIENT)
public class RainSplashParticle extends Particle {
	public RainSplashParticle(World world, double x, double y, double z) {
		super(world, x, y, z, 0.0, 0.0, 0.0);
		this.velocityX *= 0.3F;
		this.velocityY = (float)Math.random() * 0.2F + 0.1F;
		this.velocityZ *= 0.3F;
		this.red = 1.0F;
		this.green = 1.0F;
		this.blue = 1.0F;
		this.textureId = 19 + this.random.nextInt(4);
		this.setBoundingBoxSpacing(0.01F, 0.01F);
		this.gravityStrength = 0.06F;
		this.maxParticleAge = (int)(8.0 / (Math.random() * 0.8 + 0.2));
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
		this.velocityY = this.velocityY - this.gravityStrength;
		this.move(this.velocityX, this.velocityY, this.velocityZ);
		this.velocityX *= 0.98F;
		this.velocityY *= 0.98F;
		this.velocityZ *= 0.98F;
		if (this.maxParticleAge-- <= 0) {
			this.markDead();
		}

		if (this.onGround) {
			if (Math.random() < 0.5) {
				this.markDead();
			}

			this.velocityX *= 0.7F;
			this.velocityZ *= 0.7F;
		}

		Material material = this.world.getMaterial(MathHelper.floor(this.x), MathHelper.floor(this.y), MathHelper.floor(this.z));
		if (material.isFluid() || material.isSolid()) {
			double d = MathHelper.floor(this.y) + 1
				- LiquidBlock.getFluidHeightFromMeta(this.world.getBlockMeta(MathHelper.floor(this.x), MathHelper.floor(this.y), MathHelper.floor(this.z)));
			if (this.y < d) {
				this.markDead();
			}
		}
	}
}
