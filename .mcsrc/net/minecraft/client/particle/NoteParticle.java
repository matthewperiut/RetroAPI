package net.minecraft.client.particle;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.Tessellator;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

@Environment(EnvType.CLIENT)
public class NoteParticle extends Particle {
	float startScale;

	public NoteParticle(World world, double d, double e, double f, double g, double h, double i) {
		this(world, d, e, f, g, h, i, 2.0F);
	}

	public NoteParticle(World world, double x, double y, double z, double noteColorModifier, double d, double e, float scale) {
		super(world, x, y, z, 0.0, 0.0, 0.0);
		this.velocityX *= 0.01F;
		this.velocityY *= 0.01F;
		this.velocityZ *= 0.01F;
		this.velocityY += 0.2;
		this.red = MathHelper.sin(((float)noteColorModifier + 0.0F) * (float) Math.PI * 2.0F) * 0.65F + 0.35F;
		this.green = MathHelper.sin(((float)noteColorModifier + 0.33333334F) * (float) Math.PI * 2.0F) * 0.65F + 0.35F;
		this.blue = MathHelper.sin(((float)noteColorModifier + 0.6666667F) * (float) Math.PI * 2.0F) * 0.65F + 0.35F;
		this.scale *= 0.75F;
		this.scale *= scale;
		this.startScale = this.scale;
		this.maxParticleAge = 6;
		this.noClip = false;
		this.textureId = 64;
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

		this.move(this.velocityX, this.velocityY, this.velocityZ);
		if (this.y == this.prevY) {
			this.velocityX *= 1.1;
			this.velocityZ *= 1.1;
		}

		this.velocityX *= 0.66F;
		this.velocityY *= 0.66F;
		this.velocityZ *= 0.66F;
		if (this.onGround) {
			this.velocityX *= 0.7F;
			this.velocityZ *= 0.7F;
		}
	}
}
