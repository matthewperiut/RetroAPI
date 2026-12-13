package net.minecraft.client.gui.screen.ingame;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.inventory.Inventory;
import net.minecraft.screen.GenericContainerScreenHandler;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public class DoubleChestScreen extends HandledScreen {
	private Inventory playerInventory;
	private Inventory inventory;
	private int rows = 0;

	public DoubleChestScreen(Inventory playerInventory, Inventory inventory) {
		super(new GenericContainerScreenHandler(playerInventory, inventory));
		this.playerInventory = playerInventory;
		this.inventory = inventory;
		this.passEvents = false;
		int i = 222;
		int j = i - 108;
		this.rows = inventory.size() / 9;
		this.backgroundHeight = j + this.rows * 18;
	}

	@Override
	protected void drawForeground() {
		this.textRenderer.draw(this.inventory.getName(), 8, 6, 4210752);
		this.textRenderer.draw(this.playerInventory.getName(), 8, this.backgroundHeight - 96 + 2, 4210752);
	}

	@Override
	protected void drawBackground(float tickDelta) {
		int i = this.minecraft.textureManager.getTextureId("/gui/container.png");
		GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
		this.minecraft.textureManager.bindTexture(i);
		int j = (this.width - this.backgroundWidth) / 2;
		int k = (this.height - this.backgroundHeight) / 2;
		this.drawTexture(j, k, 0, 0, this.backgroundWidth, this.rows * 18 + 17);
		this.drawTexture(j, k + this.rows * 18 + 17, 0, 126, this.backgroundWidth, 96);
	}
}
