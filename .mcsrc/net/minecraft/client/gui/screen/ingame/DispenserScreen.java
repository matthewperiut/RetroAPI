package net.minecraft.client.gui.screen.ingame;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.entity.DispenserBlockEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.DispenserScreenHandler;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public class DispenserScreen extends HandledScreen {
	public DispenserScreen(PlayerInventory inventory, DispenserBlockEntity blockEntity) {
		super(new DispenserScreenHandler(inventory, blockEntity));
	}

	@Override
	protected void drawForeground() {
		this.textRenderer.draw("Dispenser", 60, 6, 4210752);
		this.textRenderer.draw("Inventory", 8, this.backgroundHeight - 96 + 2, 4210752);
	}

	@Override
	protected void drawBackground(float tickDelta) {
		int i = this.minecraft.textureManager.getTextureId("/gui/trap.png");
		GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
		this.minecraft.textureManager.bindTexture(i);
		int j = (this.width - this.backgroundWidth) / 2;
		int k = (this.height - this.backgroundHeight) / 2;
		this.drawTexture(j, k, 0, 0, this.backgroundWidth, this.backgroundHeight);
	}
}
