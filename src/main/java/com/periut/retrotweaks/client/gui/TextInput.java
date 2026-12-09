package com.periut.retrotweaks.client.gui;

import com.periut.retroapi.client.gui.RetroKeys;
import com.periut.retroapi.client.gui.RetroTextField;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

/**
 * A single-line text field for the config screens, laid out and framed by {@link ListScreen}.
 *
 * <p>The editing itself is RetroAPI's {@link RetroTextField}, the same field behind chat, the creative
 * search and every vanilla {@code TextFieldWidget}: cursor and selection, shift and mouse selection,
 * double-click for a word, the clipboard chords (Ctrl, or Cmd on macOS), word and line movement. This
 * class only gives it a box, a position and the popup's mouse events.
 */
@Environment(EnvType.CLIENT)
public final class TextInput {

	private static final int TEXT_INSET = 4;

	private final RetroTextField field;
	private boolean dragging;

	private int x;
	private int y;
	private int width;
	private int height;

	public TextInput(String initial) {
		Minecraft minecraft = (Minecraft) FabricLoader.getInstance().getGameInstance();
		this.field = new RetroTextField(minecraft.textRenderer, 1);
		this.field.setMaxLength(4096);
		this.field.setTextColor(0xFFFFFF);
		setText(initial);
	}

	public void setBounds(int x, int y, int width, int height) {
		this.x = x;
		this.y = y;
		this.width = width;
		this.height = height;
		field.setWidth(Math.max(1, width - TEXT_INSET * 2 - 1));
	}

	public void setMaxLength(int maxLength) {
		field.setMaxLength(maxLength);
	}

	public String getText() {
		return field.getText();
	}

	/** Replaces the whole value and puts the caret at the end, as if it had just been typed. */
	public void setText(String value) {
		field.setText(value == null ? "" : value);
	}

	public void tick() {
		field.tick();
	}

	public void render(ListScreen screen) {
		screen.gFill(x, y, x + width, y + height, ListScreen.BOX_BG);
		screen.outline(x, y, width, height, ListScreen.BOX_BORDER);
		field.render(x + TEXT_INSET, y + (height - 8) / 2);
	}

	/** Puts the caret where the click landed and starts a drag-select. Clicks outside are ignored. */
	public void mouseClicked(ListScreen screen, int mouseX, int mouseY) {
		if (mouseX < x || mouseX >= x + width || mouseY < y || mouseY >= y + height) return;
		field.click(mouseX - (x + TEXT_INSET), RetroKeys.isShiftDown());
		dragging = true;
	}

	/**
	 * Extends the selection to the cursor while the button is held. b1.7.3 has no drag event of its own;
	 * plain mouse MOVEMENT arrives as a release with button -1, which is what {@code TextPopup} forwards
	 * here - see {@code ListScreen.mouseReleased}.
	 */
	public void mouseDragged(ListScreen screen, int mouseX) {
		if (!dragging) return;
		field.click(mouseX - (x + TEXT_INSET), true);
	}

	public void mouseReleased() {
		dragging = false;
	}

	/** @return true when the key was consumed; false leaves it for the caller (Enter, Escape, ...). */
	public boolean keyPressed(char character, int keyCode) {
		return field.keyPressed(character, keyCode);
	}
}
