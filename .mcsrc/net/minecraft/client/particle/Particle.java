package net.minecraft.client.particle;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.Tessellator;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

@Environment(EnvType.CLIENT)
public class Particle extends Entity {
	public int textureId;
	protected float prevU;
	protected float prevV;
	public int particleAge = 0;
	public int maxParticleAge = 0;
	public float scale;
	public float gravityStrength;
	public float red;
	public float green;
	public float blue;
	public static double xOffset;
	public static double yOffset;
	public static double zOffset;

	public Particle(World world, double x, double y, double z, double velocityX, double velocityY, double velocityZ) {
		super(world);
		this.setBoundingBoxSpacing(0.2F, 0.2F);
		this.standingEyeHeight = this.height / 2.0F;
		this.setPosition(x, y, z);
		this.red = this.green = this.blue = 1.0F;
		this.velocityX = velocityX + (float)(Math.random() * 2.0 - 1.0) * 0.4F;
		this.velocityY = velocityY + (float)(Math.random() * 2.0 - 1.0) * 0.4F;
		this.velocityZ = velocityZ + (float)(Math.random() * 2.0 - 1.0) * 0.4F;
		float f = (float)(Math.random() + Math.random() + 1.0) * 0.15F;
		float g = MathHelper.sqrt(this.velocityX * this.velocityX + this.velocityY * this.velocityY + this.velocityZ * this.velocityZ);
		this.velocityX = this.velocityX / g * f * 0.4F;
		this.velocityY = this.velocityY / g * f * 0.4F + 0.1F;
		this.velocityZ = this.velocityZ / g * f * 0.4F;
		this.prevU = this.random.nextFloat() * 3.0F;
		this.prevV = this.random.nextFloat() * 3.0F;
		this.scale = (this.random.nextFloat() * 0.5F + 0.5F) * 2.0F;
		this.maxParticleAge = (int)(4.0F / (this.random.nextFloat() * 0.9F + 0.1F));
		this.particleAge = 0;
	}

	public Particle multiplyVelocity(float factor) {
		this.velocityX *= factor;
		this.velocityY = (this.velocityY - 0.1F) * factor + 0.1F;
		this.velocityZ *= factor;
		return this;
	}

	public Particle setScale(float scale) {
		this.setBoundingBoxSpacing(0.2F * scale, 0.2F * scale);
		this.scale *= scale;
		return this;
	}

	@Override
	protected boolean bypassesSteppingEffects() {
		return false;
	}

	@Override
	protected void initDataTracker() {
	}

	@Override
	public void tick() {
		this.prevX = this.x;
		this.prevY = this.y;
		this.prevZ = this.z;
		if (this.particleAge++ >= this.maxParticleAge) {
			this.markDead();
		}

		this.velocityY = this.velocityY - 0.04 * this.gravityStrength;
		this.move(this.velocityX, this.velocityY, this.velocityZ);
		this.velocityX *= 0.98F;
		this.velocityY *= 0.98F;
		this.velocityZ *= 0.98F;
		if (this.onGround) {
			this.velocityX *= 0.7F;
			this.velocityZ *= 0.7F;
		}
	}

	public void render(
		Tessellator tessellator, float partialTicks, float horizontalSize, float verticalSize, float depthSize, float widthOffset, float heightOffset
	) {
		float f = this.textureId % 16 / 16.0F;
		float g = f + 0.0624375F;
		float h = this.textureId / 16 / 16.0F;
		float i = h + 0.0624375F;
		float j = 0.1F * this.scale;
		float k = (float)(this.prevX + (this.x - this.prevX) * partialTicks - xOffset);
		float l = (float)(this.prevY + (this.y - this.prevY) * partialTicks - yOffset);
		float m = (float)(this.prevZ + (this.z - this.prevZ) * partialTicks - zOffset);
		float n = this.getBrightnessAtEyes(partialTicks);
		tessellator.color(this.red * n, this.green * n, this.blue * n);
		tessellator.vertex(k - horizontalSize * j - widthOffset * j, l - verticalSize * j, m - depthSize * j - heightOffset * j, g, i);
		tessellator.vertex(k - horizontalSize * j + widthOffset * j, l + verticalSize * j, m - depthSize * j + heightOffset * j, g, h);
		tessellator.vertex(k + horizontalSize * j + widthOffset * j, l + verticalSize * j, m + depthSize * j + heightOffset * j, f, h);
		tessellator.vertex(k + horizontalSize * j - widthOffset * j, l - verticalSize * j, m + depthSize * j - heightOffset * j, f, i);
	}

	public int getGroup() {
		return 0;
	}

	@Override
	public void writeNbt(NbtCompound nbt) {
	}

	@Override
	public void readNbt(NbtCompound nbt) {
	}
}
