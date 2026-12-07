package com.periut.retroapi.component;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The tooltip registry. Two ways to add tooltip lines to an item, mirroring how you can
 * either override a method on a custom item or register a callback for one you do not own:
 *
 * <ul>
 *   <li>have the Item class implement {@link RetroTooltipProvider}, or</li>
 *   <li>register a provider for any item (even vanilla) with {@link #register}.</li>
 * </ul>
 *
 * <p>The client-side tooltip mixin calls {@link #linesFor} for the hovered stack and draws
 * the lines under the name. Lines are plain strings; prefix with section signs for color.</p>
 */
public final class RetroTooltips {

	private static final Map<Item, RetroTooltipProvider> PROVIDERS = new HashMap<>();
	private static final List<RetroTooltipProvider> GLOBAL = new ArrayList<>();

	private RetroTooltips() {
	}

	/** Adds a tooltip provider for an item (works for vanilla items too). */
	public static void register(Item item, RetroTooltipProvider provider) {
		PROVIDERS.put(item, provider);
	}

	/**
	 * Adds a provider asked for EVERY stack (any item, including ones registered later), after the item's
	 * own and per-item providers. For lines that depend on a lookup over all items (e.g. EE2's EMC value).
	 * The provider must tolerate a stack whose item is null and add nothing when it has nothing to say.
	 */
	public static void registerGlobal(RetroTooltipProvider provider) {
		GLOBAL.add(provider);
	}

	/** All extra tooltip lines for a stack: the item's own provider plus any registered one. */
	public static List<String> linesFor(ItemStack stack) {
		List<String> lines = new ArrayList<>();
		if (stack == null) {
			return lines;
		}
		Item item = stack.getItem();
		if (item instanceof RetroTooltipProvider) {
			((RetroTooltipProvider) item).appendTooltip(stack, lines);
		}
		RetroTooltipProvider registered = PROVIDERS.get(item);
		if (registered != null) {
			registered.appendTooltip(stack, lines);
		}
		for (RetroTooltipProvider global : GLOBAL) {
			global.appendTooltip(stack, lines);
		}
		return lines;
	}
}
