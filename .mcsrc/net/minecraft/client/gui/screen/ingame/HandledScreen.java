package net.minecraft.client.gui.screen.ingame;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.client.render.platform.Lighting;
import net.minecraft.client.resource.language.TranslationStorage;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public abstract class HandledScreen extends Screen {
	private static ItemRenderer itemRenderer = new ItemRenderer();
	protected int backgroundWidth = 176;
	protected int backgroundHeight = 166;
	public ScreenHandler handler;

	public HandledScreen(ScreenHandler handler) {
		this.handler = handler;
	}

	@Override
	public void init() {
		super.init();
		this.minecraft.player.currentScreenHandler = this.handler;
	}

	@Override
	public void render(int mouseX, int mouseY, float delta) {
		this.renderBackground();
		int i = (this.width - this.backgroundWidth) / 2;
		int j = (this.height - this.backgroundHeight) / 2;
		this.drawBackground(delta);
		GL11.glPushMatrix();
		GL11.glRotatef(120.0F, 1.0F, 0.0F, 0.0F);
		Lighting.turnOn();
		GL11.glPopMatrix();
		GL11.glPushMatrix();
		GL11.glTranslatef(i, j, 0.0F);
		GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
		GL11.glEnable(32826);
		Object object = null;

		for (int k = 0; k < this.handler.slots.size(); k++) {
			Slot slot10 = this.handler.slots.get(k);
			this.drawSlot(slot10);
			if (this.isPointOverSlot(slot10, mouseX, mouseY)) {
				object = slot10;
				GL11.glDisable(2896);
				GL11.glDisable(2929);
				int l = slot10.x;
				int n = slot10.y;
				this.fillGradient(l, n, l + 16, n + 16, -2130706433, -2130706433);
				GL11.glEnable(2896);
				GL11.glEnable(2929);
			}
		}

		PlayerInventory playerInventory = this.minecraft.player.inventory;
		if (playerInventory.getCursorStack() != null) {
			GL11.glTranslatef(0.0F, 0.0F, 32.0F);
			itemRenderer.renderGuiItem(this.textRenderer, this.minecraft.textureManager, playerInventory.getCursorStack(), mouseX - i - 8, mouseY - j - 8);
			itemRenderer.renderGuiItemDecoration(this.textRenderer, this.minecraft.textureManager, playerInventory.getCursorStack(), mouseX - i - 8, mouseY - j - 8);
		}

		GL11.glDisable(32826);
		Lighting.turnOff();
		GL11.glDisable(2896);
		GL11.glDisable(2929);
		this.drawForeground();
		if (playerInventory.getCursorStack() == null && object != null && ((Slot)object).hasStack()) {
			String string = ("" + TranslationStorage.getInstance().getClientTranslation(((Slot)object).getStack().getTranslationKey())).trim();
			if (string.length() > 0) {
				int m = mouseX - i + 12;
				int o = mouseY - j - 12;
				int p = this.textRenderer.getWidth(string);
				this.fillGradient(m - 3, o - 3, m + p + 3, o + 8 + 3, -1073741824, -1073741824);
				this.textRenderer.drawWithShadow(string, m, o, -1);
			}
		}

		GL11.glPopMatrix();
		super.render(mouseX, mouseY, delta);
		GL11.glEnable(2896);
		GL11.glEnable(2929);
	}

	protected void drawForeground() {
	}

	protected abstract void drawBackground(float tickDelta);

	private void drawSlot(Slot slot) {
		int i = slot.x;
		int j = slot.y;
		ItemStack itemStack = slot.getStack();
		if (itemStack == null) {
			int k = slot.getBackgroundTextureId();
			if (k >= 0) {
				GL11.glDisable(2896);
				this.minecraft.textureManager.bindTexture(this.minecraft.textureManager.getTextureId("/gui/items.png"));
				this.drawTexture(i, j, k % 16 * 16, k / 16 * 16, 16, 16);
				GL11.glEnable(2896);
				return;
			}
		}

		itemRenderer.renderGuiItem(this.textRenderer, this.minecraft.textureManager, itemStack, i, j);
		itemRenderer.renderGuiItemDecoration(this.textRenderer, this.minecraft.textureManager, itemStack, i, j);
	}

	private Slot getSlotAt(int x, int y) {
		for (int i = 0; i < this.handler.slots.size(); i++) {
			Slot slot = this.handler.slots.get(i);
			if (this.isPointOverSlot(slot, x, y)) {
				return slot;
			}
		}

		return null;
	}

	private boolean isPointOverSlot(Slot slot, int x, int y) {
		int i = (this.width - this.backgroundWidth) / 2;
		int j = (this.height - this.backgroundHeight) / 2;
		x -= i;
		y -= j;
		return x >= slot.x - 1 && x < slot.x + 16 + 1 && y >= slot.y - 1 && y < slot.y + 16 + 1;
	}

	@Override
	protected void mouseClicked(int mouseX, int mouseY, int button) {
		super.mouseClicked(mouseX, mouseY, button);
		if (button == 0 || button == 1) {
			Slot slot = this.getSlotAt(mouseX, mouseY);
			int i = (this.width - this.backgroundWidth) / 2;
			int j = (this.height - this.backgroundHeight) / 2;
			int k = mouseX >= i && mouseY >= j && mouseX < i + this.backgroundWidth && mouseY < j + this.backgroundHeight ? 0 : 1;
			int l = -1;
			if (slot != null) {
				l = slot.id;
			}

			if (k != 0) {
				l = -999;
			}

			if (l != -1) {
				int m = l == -999 || !Keyboard.isKeyDown(42) && !Keyboard.isKeyDown(54) ? 0 : 1;
				this.minecraft.interactionManager.clickSlot(this.handler.syncId, l, button, (boolean)m, this.minecraft.player);
			}
		}
	}

	@Override
	protected void mouseReleased(int mouseX, int mouseY, int button) {
		if (button == 0) {
		}
	}

	@Override
	protected void keyPressed(char character, int keyCode) {
		if (keyCode == 1 || keyCode == this.minecraft.options.inventoryKey.code) {
			this.minecraft.player.closeHandledScreen();
		}
	}

	@Override
	public void removed() {
		if (this.minecraft.player != null) {
			this.minecraft.interactionManager.onScreenRemoved(this.handler.syncId, this.minecraft.player);
		}
	}

	@Override
	public boolean shouldPause() {
		return false;
	}

	@Override
	public void tick() {
		super.tick();
		if (!this.minecraft.player.isAlive() || this.minecraft.player.dead) {
			this.minecraft.player.closeHandledScreen();
		}
	}
}
