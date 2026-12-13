package net.minecraft.client.particle;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.client.render.Tessellator;
import net.minecraft.item.Item;
import net.minecraft.world.World;

@Environment(EnvType.CLIENT)
public class ItemParticle extends Particle {
	public ItemParticle(World world, double x, double y, double z, Item item) {
		super(world, x, y, z, 0.0, 0.0, 0.0);
		this.textureId = item.getTextureId(0);
		this.red = this.green = this.blue = 1.0F;
		this.gravityStrength = Block.SNOW_BLOCK.particleFallSpeedModifier;
		this.scale /= 2.0F;
	}

	@Override
	public int getGroup() {
		return 2;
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
