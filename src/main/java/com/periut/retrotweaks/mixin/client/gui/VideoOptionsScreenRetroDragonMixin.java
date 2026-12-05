package com.periut.retrotweaks.mixin.client.gui;

import com.periut.retrotweaks.client.gui.ExtraButton;
import com.periut.retrotweaks.compat.ApiBridge;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.option.VideoOptionsScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.option.Option;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Splits vanilla's "Advanced OpenGL" button into two live toggles - RGSS AA and Mipmaps - when
 * RetroDragon 0.1.5+ is installed ({@link ApiBridge#hasRetroDragonSettings()}); otherwise does
 * nothing.
 *
 * <p>RetroDragon reads {@code GameOptions.advancedOpengl} as a combined on/off for RGSS and
 * mipmaps (occlusion queries do not exist on its WebGPU backend). The two toggles' state lives in
 * RetroDragon's own {@code RetroSettings}, so they are not modelled as {@link Option}s.
 *
 * <p>Runs at TAIL so it operates on the real, already-placed widgets (vanilla's and
 * {@link VideoOptionsScreenMixin}'s), which keeps it correct whichever optional rows are enabled
 * and at any GUI scale.
 */
@Environment(EnvType.CLIENT)
@Mixin(VideoOptionsScreen.class)
public abstract class VideoOptionsScreenRetroDragonMixin extends Screen {

	/** One grid row on this screen. Matches vanilla's own {@code 24 * (i >> 1)} in {@code init()}. */
	@Unique
	private static final int ROW_HEIGHT = 24;

	/** Room a 20px button plus a margin needs at the bottom of the screen - the floor Done is held to. */
	@Unique
	private static final int BOTTOM_MARGIN = 26;

	@Inject(method = "init", at = @At("TAIL"))
	private void retrotweaks$splitAdvancedOpenGl(CallbackInfo ci) {
		if (!ApiBridge.hasRetroDragonSettings()) return;

		int advancedOpenGlId = Option.ADVANCED_OPENGL.getId();
		ButtonWidget advanced = null;
		for (ButtonWidget button : this.buttons) {
			if (button.id == advancedOpenGlId) {
				advanced = button;
				break;
			}
		}
		if (advanced == null) return; // defensive - VIDEO_OPTIONS always includes it today

		this.buttons.remove(advanced);
		int x = advanced.x;
		int y = advanced.y;

		// Two-column grid filled in index order: vanilla places option i at
		// (width/2 - 155 + i % 2 * 160, height/6 + 24 * (i >> 1)). The two new buttons stack
		// vertically (this cell and the one below), so later buttons advance by one CELL, not one
		// row - shifting whole rows would leave the cell beside the lower button empty.
		int gridIndex = retrotweaks$cellIndex(advanced);
		int stackedBelow = gridIndex + 2; // same column, next row - where the Mipmaps button goes

		List<ButtonWidget> trailing = new ArrayList<>();
		for (ButtonWidget button : this.buttons) {
			if (retrotweaks$isGridButton(button) && retrotweaks$cellIndex(button) > gridIndex) trailing.add(button);
		}
		trailing.sort(Comparator.comparingInt(this::retrotweaks$cellIndex));

		int oldRows = retrotweaks$rowsFor(gridIndex + 1 + trailing.size());
		int cell = gridIndex + 1;
		for (ButtonWidget button : trailing) {
			if (cell == stackedBelow) cell++; // reserved for the second new button
			button.x = retrotweaks$cellX(cell);
			button.y = retrotweaks$cellY(cell);
			cell++;
		}
		int newRows = retrotweaks$rowsFor(Math.max(cell, stackedBelow + 1));

		// Done sits outside the grid at height/6 + 168, so it only moves if the grid really grew a
		// row. Clamped: at the smallest scaledHeight (240) it has 12px of clearance, so a full 24px
		// shift would push it off the window. The grid's last row ends well above BOTTOM_MARGIN.
		if (newRows > oldRows) {
			int shift = (newRows - oldRows) * ROW_HEIGHT;
			int lowestY = this.height - BOTTOM_MARGIN;
			for (ButtonWidget button : this.buttons) {
				if (!retrotweaks$isGridButton(button) && button.y > y) {
					button.y = Math.min(button.y + shift, lowestY);
				}
			}
		}

		// RetroDragon still reads advancedOpengl as a master gate over both toggles. With its button
		// gone, force it on so a stale "false" cannot silently disable them while they read "ON".
		if (this.minecraft != null && this.minecraft.options != null) {
			this.minecraft.options.advancedOpengl = true;
		}

		this.buttons.add(new ExtraButton(x, y, 150, 20, retrotweaks$rgssLabel(), button -> {
			ApiBridge.setRgss(!ApiBridge.isRgss());
			button.text = retrotweaks$rgssLabel();
		}));
		this.buttons.add(new ExtraButton(x, y + ROW_HEIGHT, 150, 20, retrotweaks$mipmapLabel(), button -> {
			ApiBridge.setMipmap(!ApiBridge.isMipmap());
			button.text = retrotweaks$mipmapLabel();
		}));
	}

	// Grid geometry, mirroring vanilla VideoOptionsScreen.init()'s placement.

	@Unique
	private int retrotweaks$cellX(int index) {
		return this.width / 2 - 155 + index % 2 * 160;
	}

	@Unique
	private int retrotweaks$cellY(int index) {
		return this.height / 6 + ROW_HEIGHT * (index >> 1);
	}

	/** A button belongs to the grid when it sits on one of the two column x positions. */
	@Unique
	private boolean retrotweaks$isGridButton(ButtonWidget button) {
		return button.x == retrotweaks$cellX(0) || button.x == retrotweaks$cellX(1);
	}

	@Unique
	private int retrotweaks$cellIndex(ButtonWidget button) {
		int row = (button.y - this.height / 6) / ROW_HEIGHT;
		int column = button.x == retrotweaks$cellX(1) ? 1 : 0;
		return row * 2 + column;
	}

	/** Rows a grid of {@code cells} cells occupies, two per row. */
	@Unique
	private static int retrotweaks$rowsFor(int cells) {
		return (cells + 1) / 2;
	}

	@Unique
	private static String retrotweaks$rgssLabel() {
		return "RGSS AA: " + (ApiBridge.isRgss() ? "ON" : "OFF");
	}

	@Unique
	private static String retrotweaks$mipmapLabel() {
		return "Mipmaps: " + (ApiBridge.isMipmap() ? "ON" : "OFF");
	}
}
