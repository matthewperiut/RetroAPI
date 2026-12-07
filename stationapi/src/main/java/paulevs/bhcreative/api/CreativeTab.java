package paulevs.bhcreative.api;

import net.minecraft.item.ItemStack;
import net.modificationstation.stationapi.api.util.Identifier;

import java.util.ArrayList;
import java.util.List;

/**
 * BHCreative 0.4.9's tab, provided by RetroAPI so mods written for BHCreative work without it.
 *
 * <p>Same binary shape as the original. Each tab registered through {@code TabRegistryEvent} becomes a
 * RetroAPI creative tab (see {@code com.periut.retroapi.stationapi.BHCreativeCompat}) that reads
 * {@link #getItems()} every time the screen opens, so items added after registration still show.
 */
public abstract class CreativeTab implements Comparable<CreativeTab> {
	private final List<ItemStack> items = new ArrayList<>();
	private final String translationKey;
	private final Identifier id;

	public CreativeTab(Identifier id) {
		this.translationKey = "tab." + id.toString().replace(':', '.') + ".name";
		this.id = id;
	}

	public abstract ItemStack getIcon();

	public List<ItemStack> getItems() {
		return items;
	}

	public String getTranslationKey() {
		return translationKey;
	}

	public void addItem(ItemStack stack) {
		items.add(stack);
	}

	public Identifier getID() {
		return id;
	}

	@Override
	public int compareTo(CreativeTab other) {
		return getTranslationKey().compareTo(other.getTranslationKey());
	}

	@Override
	public String toString() {
		return String.format(java.util.Locale.ROOT, "[tab, %s, %s]", id, items.size());
	}
}
