package net.minecraft.inventory;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public interface InventoryListener {
	void onInventoryChanged(SimpleInventory inventory);
}
