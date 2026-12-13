package net.minecraft.client.gui.widget;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.option.Option;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public class SliderWidget extends ButtonWidget {
	public float value = 1.0F;
	public boolean dragging = false;
	private Option option = null;

	public SliderWidget(int id, int x, int y, Option option, String message, float value) {
		super(id, x, y, 150, 20, message);
		this.option = option;
		this.value = value;
	}

	@Override
	protected int getYImage(boolean hovered) {
		return 0;
	}

	@Override
	protected void renderBackground(Minecraft minecraft, int mouseX, int mouseY) {
		if (this.visible) {
			if (this.dragging) {
				this.value = (float)(mouseX - (this.x + 4)) / (this.width - 8);
				if (this.value < 0.0F) {
					this.value = 0.0F;
				}

				if (this.value > 1.0F) {
					this.value = 1.0F;
				}

				minecraft.options.setFloat(this.option, this.value);
				this.text = minecraft.options.getString(this.option);
			}

			GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
			this.drawTexture(this.x + (int)(this.value * (this.width - 8)), this.y, 0, 66, 4, 20);
			this.drawTexture(this.x + (int)(this.value * (this.width - 8)) + 4, this.y, 196, 66, 4, 20);
		}
	}

	@Override
	public boolean isMouseOver(Minecraft minecraft, int mouseX, int mouseY) {
		if (super.isMouseOver(minecraft, mouseX, mouseY)) {
			this.value = (float)(mouseX - (this.x + 4)) / (this.width - 8);
			if (this.value < 0.0F) {
				this.value = 0.0F;
			}

			if (this.value > 1.0F) {
				this.value = 1.0F;
			}

			minecraft.options.setFloat(this.option, this.value);
			this.text = minecraft.options.getString(this.option);
			this.dragging = true;
			return true;
		} else {
			return false;
		}
	}

	@Override
	public void mouseReleased(int mouseX, int mouseY) {
		this.dragging = false;
	}
}
