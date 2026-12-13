package net.minecraft.client.gui.screen.ingame;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.entity.FurnaceBlockEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.FurnaceScreenHandler;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public class FurnaceScreen extends HandledScreen {
	private FurnaceBlockEntity furnaceBlockEntity;

	public FurnaceScreen(PlayerInventory inventory, FurnaceBlockEntity furnaceBlockEntity) {
		super(new FurnaceScreenHandler(inventory, furnaceBlockEntity));
		this.furnaceBlockEntity = furnaceBlockEntity;
	}

	@Override
	protected void drawForeground() {
		this.textRenderer.draw("Furnace", 60, 6, 4210752);
		this.textRenderer.draw("Inventory", 8, this.backgroundHeight - 96 + 2, 4210752);
	}

	@Override
	protected void drawBackground(float tickDelta) {
		int i = this.minecraft.textureManager.getTextureId("/gui/furnace.png");
		GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
		this.minecraft.textureManager.bindTexture(i);
		int j = (this.width - this.backgroundWidth) / 2;
		int k = (this.height - this.backgroundHeight) / 2;
		this.drawTexture(j, k, 0, 0, this.backgroundWidth, this.backgroundHeight);
		if (this.furnaceBlockEntity.isBurning()) {
			int l = this.furnaceBlockEntity.getFuelTimeDelta(12);
			this.drawTexture(j + 56, k + 36 + 12 - l, 176, 12 - l, 14, l + 2);
		}

		int m = this.furnaceBlockEntity.getCookTimeDelta(24);
		this.drawTexture(j + 79, k + 34, 176, 14, m + 1, 16);
	}
}
