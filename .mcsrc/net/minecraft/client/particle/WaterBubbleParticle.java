package net.minecraft.client.particle;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.material.Material;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

@Environment(EnvType.CLIENT)
public class WaterBubbleParticle extends Particle {
	public WaterBubbleParticle(World world, double d, double e, double f, double g, double h, double i) {
		super(world, d, e, f, g, h, i);
		this.red = 1.0F;
		this.green = 1.0F;
		this.blue = 1.0F;
		this.textureId = 32;
		this.setBoundingBoxSpacing(0.02F, 0.02F);
		this.scale = this.scale * (this.random.nextFloat() * 0.6F + 0.2F);
		this.velocityX = g * 0.2F + (float)(Math.random() * 2.0 - 1.0) * 0.02F;
		this.velocityY = h * 0.2F + (float)(Math.random() * 2.0 - 1.0) * 0.02F;
		this.velocityZ = i * 0.2F + (float)(Math.random() * 2.0 - 1.0) * 0.02F;
		this.maxParticleAge = (int)(8.0 / (Math.random() * 0.8 + 0.2));
	}

	@Override
	public void tick() {
		this.prevX = this.x;
		this.prevY = this.y;
		this.prevZ = this.z;
		this.velocityY += 0.002;
		this.move(this.velocityX, this.velocityY, this.velocityZ);
		this.velocityX *= 0.85F;
		this.velocityY *= 0.85F;
		this.velocityZ *= 0.85F;
		if (this.world.getMaterial(MathHelper.floor(this.x), MathHelper.floor(this.y), MathHelper.floor(this.z)) != Material.WATER) {
			this.markDead();
		}

		if (this.maxParticleAge-- <= 0) {
			this.markDead();
		}
	}
}
