package com.periut.retrotweaks.mixin.client.gui;

import com.periut.retrotweaks.config.Config;
import com.periut.retrotweaks.feature.fishing.Fishing;
import com.periut.retrotweaks.mixin.item.FoodItemHealAccessor;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.item.FoodItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Hover tooltips for food, showing how much it heals, and for fish, showing the size it was caught
 * at and, on a rare roll, a rarity label in place of the name. From FishinFoodTweaks.
 *
 * <p>Vanilla's {@link HandledScreen#render} already draws a one-line name tooltip: a
 * {@code fillGradient} box (the 2nd in {@code render}) then the name via
 * {@code TextRenderer.drawWithShadow}. This wraps those two calls and expands them in place rather
 * than drawing a second box, which would fight vanilla's for depth and leak GL state.
 */
@Mixin(HandledScreen.class)
public abstract class ItemTooltipMixin extends Screen {

	@Shadow
	protected abstract Slot getSlotAt(int x, int y);

	/** Replaces vanilla's own name line when non-null; null leaves vanilla's name draw untouched. */
	@Unique
	private String retrotweaks$nameOverride;

	/** Extra lines drawn below the name, recomputed each frame at render HEAD. */
	@Unique
	private List<String> retrotweaks$extraLines = Collections.emptyList();

	@Inject(method = "render", at = @At("HEAD"))
	private void retrotweaks$prepTooltip(int mouseX, int mouseY, float delta, CallbackInfo ci) {
		this.retrotweaks$nameOverride = null;
		this.retrotweaks$extraLines = Collections.emptyList();
		if (!Config.FISHING.foodHealingTooltips && !Config.FISHING.fishHealingTooltip && !Config.FISHING.randomFishSizes) return;
		// Vanilla draws no tooltip while a stack is held on the cursor.
		if (this.minecraft.player.inventory.getCursorStack() != null) return;

		Slot slot = getSlotAt(mouseX, mouseY);
		if (slot == null || !slot.hasStack()) return;
		retrotweaks$prepareLines(slot.getStack());
	}

	@Unique
	private void retrotweaks$prepareLines(ItemStack stack) {
		List<String> lines = new ArrayList<>();
		Item item = Item.ITEMS[stack.itemId];

		if (Fishing.isFish(stack)) {
			if (Config.FISHING.randomFishSizes) {
				// Damage is the size in tenths of a centimetre; an un-rolled stack (damage 0) counts
				// as a middling 25cm fish.
				int fishSize = stack.getDamage() != 0 ? stack.getDamage() : 250;
				this.retrotweaks$nameOverride = retrotweaks$fishRarityLabel(stack, fishSize);
				if (Config.FISHING.fishHealingTooltip) {
					// Displayed halved, as in FishinFoodTweaks; healingFor is the real amount healed.
					lines.add("§7Restores " + (Fishing.healingFor(stack) / 2.0) + " health");
				}
				lines.add("§7Size: " + (fishSize / 10.0) + "cm");
			} else if (Config.FISHING.fishHealingTooltip) {
				lines.add("§7Restores " + (Fishing.healingFor(stack) / 2.0) + " health");
			}
		} else if (Config.FISHING.foodHealingTooltips && item instanceof FoodItem) {
			lines.add("§7Restores " + (((FoodItemHealAccessor) item).retrotweaks$getHealthRestored() / 2.0) + " health");
		}
		this.retrotweaks$extraLines = lines;
	}

	/** Colour-coded rarity label for a fish crossing a size threshold, or null to keep vanilla's name. */
	@Unique
	private String retrotweaks$fishRarityLabel(ItemStack stack, int fishSize) {
		boolean raw = Fishing.isRawFish(stack);
		if (fishSize >= 990) {
			if (fishSize >= 1090) {
				return raw ? "§bLegendary Fish" : "§bCooked Legendary Fish";
			}
			return raw ? "§6Rare Fish" : "§6Cooked Rare Fish";
		}
		if (fishSize >= 690 && fishSize <= 700) {
			return raw ? "§eLucky Fish" : "§eCooked Lucky Fish";
		}
		return null;
	}

	/**
	 * Grows vanilla's tooltip box to fit the extra lines: taller per line, and wider if any line (or
	 * the rarity label) is longer than the name. Vanilla's box is [x1-3 .. x1+name+3] with text at
	 * x1+3, so the widest line plus the same 3px margin gives the new right edge.
	 */
	@WrapOperation(
		method = "render",
		at = @At(value = "INVOKE", ordinal = 1,
			target = "Lnet/minecraft/client/gui/screen/ingame/HandledScreen;fillGradient(IIIIII)V"))
	private void retrotweaks$expandBox(HandledScreen self, int x1, int y1, int x2, int y2, int top, int bottom,
			Operation<Void> original) {
		int textX = x1 + 3;
		int widest = x2 - textX - 3; // the name width vanilla already measured
		if (this.retrotweaks$nameOverride != null) {
			widest = Math.max(widest, this.textRenderer.getWidth(this.retrotweaks$nameOverride));
		}
		for (String line : this.retrotweaks$extraLines) {
			widest = Math.max(widest, this.textRenderer.getWidth(line));
		}
		int right = textX + widest + 3;
		original.call(self, x1, y1, right, y2 + this.retrotweaks$extraLines.size() * 10, top, bottom);
	}

	/** Draw the name (swapped for the rarity label if one applies), then the extra lines below it. */
	@WrapOperation(
		method = "render",
		at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/font/TextRenderer;drawWithShadow(Ljava/lang/String;III)V"))
	private void retrotweaks$drawLines(TextRenderer font, String name, int x, int y, int color,
			Operation<Void> original) {
		original.call(font, this.retrotweaks$nameOverride != null ? this.retrotweaks$nameOverride : name, x, y, color);
		int lineY = y;
		for (String line : this.retrotweaks$extraLines) {
			lineY += 10;
			original.call(font, line, x, lineY, 0xAAAAAA);
		}
	}
}
