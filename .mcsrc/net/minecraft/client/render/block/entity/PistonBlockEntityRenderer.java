package net.minecraft.client.render.block.entity;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.block.PistonBlock;
import net.minecraft.block.entity.PistonBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.block.BlockRenderManager;
import net.minecraft.client.render.platform.Lighting;
import net.minecraft.world.World;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public class PistonBlockEntityRenderer extends BlockEntityRenderer<PistonBlockEntity> {
	private BlockRenderManager blockRenderManager;

	public void render(PistonBlockEntity pistonBlockEntity, double d, double e, double f, float g) {
		Block block = Block.BLOCKS[pistonBlockEntity.getPushedBlockId()];
		if (block != null && pistonBlockEntity.getProgress(g) < 1.0F) {
			Tessellator tessellator = Tessellator.INSTANCE;
			this.bindTexture("/terrain.png");
			Lighting.turnOff();
			GL11.glBlendFunc(770, 771);
			GL11.glEnable(3042);
			GL11.glDisable(2884);
			if (Minecraft.isAmbientOcclusionEnabled()) {
				GL11.glShadeModel(7425);
			} else {
				GL11.glShadeModel(7424);
			}

			tessellator.startQuads();
			tessellator.setOffset(
				(float)d - pistonBlockEntity.x + pistonBlockEntity.getRenderOffsetX(g),
				(float)e - pistonBlockEntity.y + pistonBlockEntity.getRenderOffsetY(g),
				(float)f - pistonBlockEntity.z + pistonBlockEntity.getRenderOffsetZ(g)
			);
			tessellator.color(1, 1, 1);
			if (block == Block.PISTON_HEAD && pistonBlockEntity.getProgress(g) < 0.5F) {
				this.blockRenderManager.renderPistonHeadWithoutCulling(block, pistonBlockEntity.x, pistonBlockEntity.y, pistonBlockEntity.z, false);
			} else if (pistonBlockEntity.isSource() && !pistonBlockEntity.isExtending()) {
				Block.PISTON_HEAD.setSprite(((PistonBlock)block).getTopTexture());
				this.blockRenderManager
					.renderPistonHeadWithoutCulling(Block.PISTON_HEAD, pistonBlockEntity.x, pistonBlockEntity.y, pistonBlockEntity.z, pistonBlockEntity.getProgress(g) < 0.5F);
				Block.PISTON_HEAD.clearSprite();
				tessellator.setOffset((float)d - pistonBlockEntity.x, (float)e - pistonBlockEntity.y, (float)f - pistonBlockEntity.z);
				this.blockRenderManager.renderExtendedPiston(block, pistonBlockEntity.x, pistonBlockEntity.y, pistonBlockEntity.z);
			} else {
				this.blockRenderManager.renderWithoutCulling(block, pistonBlockEntity.x, pistonBlockEntity.y, pistonBlockEntity.z);
			}

			tessellator.setOffset(0.0, 0.0, 0.0);
			tessellator.draw();
			Lighting.turnOn();
		}
	}

	@Override
	public void setWorld(World world) {
		this.blockRenderManager = new BlockRenderManager(world);
	}
}
