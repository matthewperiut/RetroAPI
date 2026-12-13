package net.minecraft.client.render.block.entity;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.texture.TextureManager;
import net.minecraft.world.World;

@Environment(EnvType.CLIENT)
public abstract class BlockEntityRenderer<T extends BlockEntity> {
	protected BlockEntityRenderDispatcher dispatcher;

	public abstract void render(T blockEntity, double x, double y, double z, float tickDelta);

	protected void bindTexture(String path) {
		TextureManager textureManager = this.dispatcher.textureManager;
		textureManager.bindTexture(textureManager.getTextureId(path));
	}

	public void setDispatcher(BlockEntityRenderDispatcher dispatcher) {
		this.dispatcher = dispatcher;
	}

	public void setWorld(World world) {
	}

	public TextRenderer getTextRenderer() {
		return this.dispatcher.getTextRenderer();
	}
}
