package net.minecraft.client.gui.screen.ingame;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.CraftingScreenHandler;
import net.minecraft.world.World;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public class CraftingScreen extends HandledScreen {
	public CraftingScreen(PlayerInventory inventory, World world, int x, int y, int z) {
		super(new CraftingScreenHandler(inventory, world, x, y, z));
	}

	@Override
	public void removed() {
		super.removed();
		this.handler.onClosed(this.minecraft.player);
	}

	@Override
	protected void drawForeground() {
		this.textRenderer.draw("Crafting", 28, 6, 4210752);
		this.textRenderer.draw("Inventory", 8, this.backgroundHeight - 96 + 2, 4210752);
	}

	@Override
	protected void drawBackground(float tickDelta) {
		int i = this.minecraft.textureManager.getTextureId("/gui/crafting.png");
		GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
		this.minecraft.textureManager.bindTexture(i);
		int j = (this.width - this.backgroundWidth) / 2;
		int k = (this.height - this.backgroundHeight) / 2;
		this.drawTexture(j, k, 0, 0, this.backgroundWidth, this.backgroundHeight);
	}
}
