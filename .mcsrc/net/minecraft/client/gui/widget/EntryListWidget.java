package net.minecraft.client.gui.widget;

import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.render.Tessellator;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public abstract class EntryListWidget {
	private final Minecraft minecraft;
	private final int width;
	private final int height;
	protected final int top;
	protected final int bottom;
	private final int right;
	private final int left;
	protected final int itemHeight;
	private int scrollUpButtonId;
	private int scrollDownButtonId;
	private float mostYStart = -2.0F;
	private float scrollSpeedMultiplier;
	private float scrollAmount;
	private int pos = -1;
	private long time = 0L;
	private boolean renderSelectionHighlight = true;
	private boolean renderHeader;
	private int headerHeight;

	public EntryListWidget(Minecraft minecraft, int width, int height, int top, int bottom, int itemHeight) {
		this.minecraft = minecraft;
		this.width = width;
		this.height = height;
		this.top = top;
		this.bottom = bottom;
		this.itemHeight = itemHeight;
		this.left = 0;
		this.right = width;
	}

	public void setRenderSelectionHighlight(boolean renderSelectionHighlight) {
		this.renderSelectionHighlight = (boolean)renderSelectionHighlight;
	}

	protected void setHeader(boolean renderHeader, int headerHeight) {
		this.renderHeader = (boolean)renderHeader;
		this.headerHeight = headerHeight;
		if (!renderHeader) {
			this.headerHeight = 0;
		}
	}

	protected abstract int getEntryCount();

	protected abstract void entryClicked(int index, boolean doubleClick);

	protected abstract boolean isSelectedEntry(int index);

	protected int getEntriesHeight() {
		return this.getEntryCount() * this.itemHeight + this.headerHeight;
	}

	protected abstract void renderBackground();

	protected abstract void renderEntry(int index, int x, int y, int i, Tessellator tessellator);

	protected void renderHeader(int x, int y, Tessellator tessellator) {
	}

	protected void headerClicked(int x, int y) {
	}

	protected void renderDecorations(int mouseX, int mouseY) {
	}

	public int getEntryAt(int x, int y) {
		int i = this.width / 2 - 110;
		int j = this.width / 2 + 110;
		int k = y - this.top - this.headerHeight + (int)this.scrollAmount - 4;
		int l = k / this.itemHeight;
		return x >= i && x <= j && l >= 0 && k >= 0 && l < this.getEntryCount() ? l : -1;
	}

	public void registerButtons(List<ButtonWidget> buttons, int scrollUp, int scrollDown) {
		this.scrollUpButtonId = scrollUp;
		this.scrollDownButtonId = scrollDown;
	}

	private void clampScrolling() {
		int i = this.getEntriesHeight() - (this.bottom - this.top - 4);
		if (i < 0) {
			i /= 2;
		}

		if (this.scrollAmount < 0.0F) {
			this.scrollAmount = 0.0F;
		}

		if (this.scrollAmount > i) {
			this.scrollAmount = i;
		}
	}

	public void buttonClicked(ButtonWidget button) {
		if (button.active) {
			if (button.id == this.scrollUpButtonId) {
				this.scrollAmount = this.scrollAmount - this.itemHeight * 2 / 3;
				this.mostYStart = -2.0F;
				this.clampScrolling();
			} else if (button.id == this.scrollDownButtonId) {
				this.scrollAmount = this.scrollAmount + this.itemHeight * 2 / 3;
				this.mostYStart = -2.0F;
				this.clampScrolling();
			}
		}
	}

	public void render(int mouseX, int mouseY, float f) {
		this.renderBackground();
		int i = this.getEntryCount();
		int j = this.width / 2 + 124;
		int k = j + 6;
		if (Mouse.isButtonDown(0)) {
			if (this.mostYStart == -1.0F) {
				int l = 1;
				if (mouseY >= this.top && mouseY <= this.bottom) {
					int m = this.width / 2 - 110;
					int n = this.width / 2 + 110;
					int p = mouseY - this.top - this.headerHeight + (int)this.scrollAmount - 4;
					int r = p / this.itemHeight;
					if (mouseX >= m && mouseX <= n && r >= 0 && p >= 0 && r < i) {
						int t = r == this.pos && System.currentTimeMillis() - this.time < 250L ? 1 : 0;
						this.entryClicked(r, (boolean)t);
						this.pos = r;
						this.time = System.currentTimeMillis();
					} else if (mouseX >= m && mouseX <= n && p < 0) {
						this.headerClicked(mouseX - m, mouseY - this.top + (int)this.scrollAmount - 4);
						l = 0;
					}

					if (mouseX >= j && mouseX <= k) {
						this.scrollSpeedMultiplier = -1.0F;
						int u = this.getEntriesHeight() - (this.bottom - this.top - 4);
						if (u < 1) {
							u = 1;
						}

						int x = (int)((float)((this.bottom - this.top) * (this.bottom - this.top)) / this.getEntriesHeight());
						if (x < 32) {
							x = 32;
						}

						if (x > this.bottom - this.top - 8) {
							x = this.bottom - this.top - 8;
						}

						this.scrollSpeedMultiplier = this.scrollSpeedMultiplier / ((float)(this.bottom - this.top - x) / u);
					} else {
						this.scrollSpeedMultiplier = 1.0F;
					}

					if (l != 0) {
						this.mostYStart = mouseY;
					} else {
						this.mostYStart = -2.0F;
					}
				} else {
					this.mostYStart = -2.0F;
				}
			} else if (this.mostYStart >= 0.0F) {
				this.scrollAmount = this.scrollAmount - (mouseY - this.mostYStart) * this.scrollSpeedMultiplier;
				this.mostYStart = mouseY;
			}
		} else {
			this.mostYStart = -1.0F;
		}

		this.clampScrolling();
		GL11.glDisable(2896);
		GL11.glDisable(2912);
		Tessellator tessellator = Tessellator.INSTANCE;
		GL11.glBindTexture(3553, this.minecraft.textureManager.getTextureId("/gui/background.png"));
		GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
		float f10 = 32.0F;
		tessellator.startQuads();
		tessellator.color(2105376);
		tessellator.vertex(this.left, this.bottom, 0.0, this.left / f10, (this.bottom + (int)this.scrollAmount) / f10);
		tessellator.vertex(this.right, this.bottom, 0.0, this.right / f10, (this.bottom + (int)this.scrollAmount) / f10);
		tessellator.vertex(this.right, this.top, 0.0, this.right / f10, (this.top + (int)this.scrollAmount) / f10);
		tessellator.vertex(this.left, this.top, 0.0, this.left / f10, (this.top + (int)this.scrollAmount) / f10);
		tessellator.draw();
		int o = this.width / 2 - 92 - 16;
		int q = this.top + 4 - (int)this.scrollAmount;
		if (this.renderHeader) {
			this.renderHeader(o, q, tessellator);
		}

		for (int s = 0; s < i; s++) {
			int v = q + s * this.itemHeight + this.headerHeight;
			int y = this.itemHeight - 4;
			if (v <= this.bottom && v + y >= this.top) {
				if (this.renderSelectionHighlight && this.isSelectedEntry(s)) {
					int a = this.width / 2 - 110;
					int c = this.width / 2 + 110;
					GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
					GL11.glDisable(3553);
					tessellator.startQuads();
					tessellator.color(8421504);
					tessellator.vertex(a, v + y + 2, 0.0, 0.0, 1.0);
					tessellator.vertex(c, v + y + 2, 0.0, 1.0, 1.0);
					tessellator.vertex(c, v - 2, 0.0, 1.0, 0.0);
					tessellator.vertex(a, v - 2, 0.0, 0.0, 0.0);
					tessellator.color(0);
					tessellator.vertex(a + 1, v + y + 1, 0.0, 0.0, 1.0);
					tessellator.vertex(c - 1, v + y + 1, 0.0, 1.0, 1.0);
					tessellator.vertex(c - 1, v - 1, 0.0, 1.0, 0.0);
					tessellator.vertex(a + 1, v - 1, 0.0, 0.0, 0.0);
					tessellator.draw();
					GL11.glEnable(3553);
				}

				this.renderEntry(s, o, v, y, tessellator);
			}
		}

		GL11.glDisable(2929);
		int var21 = 4;
		this.renderBackground(0, this.top, 255, 255);
		this.renderBackground(this.bottom, this.height, 255, 255);
		GL11.glEnable(3042);
		GL11.glBlendFunc(770, 771);
		GL11.glDisable(3008);
		GL11.glShadeModel(7425);
		GL11.glDisable(3553);
		tessellator.startQuads();
		tessellator.color(0, 0);
		tessellator.vertex(this.left, this.top + var21, 0.0, 0.0, 1.0);
		tessellator.vertex(this.right, this.top + var21, 0.0, 1.0, 1.0);
		tessellator.color(0, 255);
		tessellator.vertex(this.right, this.top, 0.0, 1.0, 0.0);
		tessellator.vertex(this.left, this.top, 0.0, 0.0, 0.0);
		tessellator.draw();
		tessellator.startQuads();
		tessellator.color(0, 255);
		tessellator.vertex(this.left, this.bottom, 0.0, 0.0, 1.0);
		tessellator.vertex(this.right, this.bottom, 0.0, 1.0, 1.0);
		tessellator.color(0, 0);
		tessellator.vertex(this.right, this.bottom - var21, 0.0, 1.0, 0.0);
		tessellator.vertex(this.left, this.bottom - var21, 0.0, 0.0, 0.0);
		tessellator.draw();
		int w = this.getEntriesHeight() - (this.bottom - this.top - 4);
		if (w > 0) {
			int z = (this.bottom - this.top) * (this.bottom - this.top) / this.getEntriesHeight();
			if (z < 32) {
				z = 32;
			}

			if (z > this.bottom - this.top - 8) {
				z = this.bottom - this.top - 8;
			}

			int b = (int)this.scrollAmount * (this.bottom - this.top - z) / w + this.top;
			if (b < this.top) {
				b = this.top;
			}

			tessellator.startQuads();
			tessellator.color(0, 255);
			tessellator.vertex(j, this.bottom, 0.0, 0.0, 1.0);
			tessellator.vertex(k, this.bottom, 0.0, 1.0, 1.0);
			tessellator.vertex(k, this.top, 0.0, 1.0, 0.0);
			tessellator.vertex(j, this.top, 0.0, 0.0, 0.0);
			tessellator.draw();
			tessellator.startQuads();
			tessellator.color(8421504, 255);
			tessellator.vertex(j, b + z, 0.0, 0.0, 1.0);
			tessellator.vertex(k, b + z, 0.0, 1.0, 1.0);
			tessellator.vertex(k, b, 0.0, 1.0, 0.0);
			tessellator.vertex(j, b, 0.0, 0.0, 0.0);
			tessellator.draw();
			tessellator.startQuads();
			tessellator.color(12632256, 255);
			tessellator.vertex(j, b + z - 1, 0.0, 0.0, 1.0);
			tessellator.vertex(k - 1, b + z - 1, 0.0, 1.0, 1.0);
			tessellator.vertex(k - 1, b, 0.0, 1.0, 0.0);
			tessellator.vertex(j, b, 0.0, 0.0, 0.0);
			tessellator.draw();
		}

		this.renderDecorations(mouseX, mouseY);
		GL11.glEnable(3553);
		GL11.glShadeModel(7424);
		GL11.glEnable(3008);
		GL11.glDisable(3042);
	}

	private void renderBackground(int i, int j, int k, int l) {
		Tessellator tessellator = Tessellator.INSTANCE;
		GL11.glBindTexture(3553, this.minecraft.textureManager.getTextureId("/gui/background.png"));
		GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
		float f = 32.0F;
		tessellator.startQuads();
		tessellator.color(4210752, l);
		tessellator.vertex(0.0, j, 0.0, 0.0, j / f);
		tessellator.vertex(this.width, j, 0.0, this.width / f, j / f);
		tessellator.color(4210752, k);
		tessellator.vertex(this.width, i, 0.0, this.width / f, i / f);
		tessellator.vertex(0.0, i, 0.0, 0.0, i / f);
		tessellator.draw();
	}
}
