package net.minecraft.client.particle;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.client.render.Tessellator;
import net.minecraft.world.World;

@Environment(EnvType.CLIENT)
public class BlockParticle extends Particle {
	private Block block;
	private int side = 0;

	public BlockParticle(World world, double x, double y, double z, double velocityX, double velocityY, double velocityZ, Block block, int side, int meta) {
		super(world, x, y, z, velocityX, velocityY, velocityZ);
		this.block = block;
		this.textureId = block.getTexture(0, meta);
		this.gravityStrength = block.particleFallSpeedModifier;
		this.red = this.green = this.blue = 0.6F;
		this.scale /= 2.0F;
		this.side = side;
	}

	public BlockParticle color(int x, int y, int z) {
		if (this.block == Block.GRASS_BLOCK) {
			return this;
		}

		int i = this.block.getColorMultiplier(this.world, x, y, z);
		this.red *= (i >> 16 & 0xFF) / 255.0F;
		this.green *= (i >> 8 & 0xFF) / 255.0F;
		this.blue *= (i & 0xFF) / 255.0F;
		return this;
	}

	@Override
	public int getGroup() {
		return 1;
	}

	@Override
	public void render(
		Tessellator tessellator, float partialTicks, float horizontalSize, float verticalSize, float depthSize, float widthOffset, float heightOffset
	) {
		float f = (this.textureId % 16 + this.prevU / 4.0F) / 16.0F;
		float g = f + 0.015609375F;
		float h = (this.textureId / 16 + this.prevV / 4.0F) / 16.0F;
		float i = h + 0.015609375F;
		float j = 0.1F * this.scale;
		float k = (float)(this.prevX + (this.x - this.prevX) * partialTicks - xOffset);
		float l = (float)(this.prevY + (this.y - this.prevY) * partialTicks - yOffset);
		float m = (float)(this.prevZ + (this.z - this.prevZ) * partialTicks - zOffset);
		float n = this.getBrightnessAtEyes(partialTicks);
		tessellator.color(n * this.red, n * this.green, n * this.blue);
		tessellator.vertex(k - horizontalSize * j - widthOffset * j, l - verticalSize * j, m - depthSize * j - heightOffset * j, f, i);
		tessellator.vertex(k - horizontalSize * j + widthOffset * j, l + verticalSize * j, m - depthSize * j + heightOffset * j, f, h);
		tessellator.vertex(k + horizontalSize * j + widthOffset * j, l + verticalSize * j, m + depthSize * j + heightOffset * j, g, h);
		tessellator.vertex(k + horizontalSize * j - widthOffset * j, l - verticalSize * j, m + depthSize * j - heightOffset * j, g, i);
	}
}
