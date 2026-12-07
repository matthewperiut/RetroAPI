package paulevs.bhcreative.registry;

import com.periut.retroapi.stationapi.BHCreativeCompat;
import net.modificationstation.stationapi.api.util.Identifier;
import paulevs.bhcreative.api.CreativeTab;

import java.util.ArrayList;
import java.util.List;

/** Every BHCreative-API tab, in registration order. Each is also a RetroAPI creative tab. Provided by RetroAPI. */
public class TabRegistry {
	private static final List<CreativeTab> ORDERED_TABS = new ArrayList<>();

	public static void register(Identifier id, CreativeTab tab) {
		ORDERED_TABS.add(tab);
		BHCreativeCompat.addTab(id, tab);
	}

	/** RetroAPI's tab strip keeps registration order; nothing to sort. */
	public static void sort() {
	}

	public static CreativeTab getTabByIndex(int index) {
		return ORDERED_TABS.get(index);
	}

	public static int getTabsCount() {
		return ORDERED_TABS.size();
	}
}
