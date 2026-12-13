package net.minecraft.screen;

import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.item.ItemStack;

public interface ScreenHandlerListener {
	@Environment(EnvType.SERVER)
	void onContentsUpdate(ScreenHandler handler, List<ItemStack> stacks);

	void onSlotUpdate(ScreenHandler handler, int slot, ItemStack stack);

	void onPropertyUpdate(ScreenHandler handler, int syncId, int trackedValue);
}
