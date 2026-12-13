package net.minecraft.client.render.entity;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.client.render.block.BlockRenderManager;
import net.minecraft.entity.FallingBlockEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public class FallingBlockEntityRenderer extends EntityRenderer<FallingBlockEntity> {
	private BlockRenderManager blockRenderManager = new BlockRenderManager();

	public FallingBlockEntityRenderer() {
		this.shadowRadius = 0.5F;
	}

	public void render(FallingBlockEntity fallingBlockEntity, double d, double e, double f, float g, float h) {
		GL11.glPushMatrix();
		GL11.glTranslatef((float)d, (float)e, (float)f);
		this.bindTexture("/terrain.png");
		Block block = Block.BLOCKS[fallingBlockEntity.blockId];
		World world = fallingBlockEntity.getWorld();
		GL11.glDisable(2896);
		this.blockRenderManager
			.renderFallingBlockEntity(
				block, world, MathHelper.floor(fallingBlockEntity.x), MathHelper.floor(fallingBlockEntity.y), MathHelper.floor(fallingBlockEntity.z)
			);
		GL11.glEnable(2896);
		GL11.glPopMatrix();
	}
}
