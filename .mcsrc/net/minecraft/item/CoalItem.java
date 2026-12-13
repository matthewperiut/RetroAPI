package net.minecraft.item;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

public class CoalItem extends Item {
	public CoalItem(int i) {
		super(i);
		this.setHasSubtypes(true);
		this.setMaxDamage(0);
	}

	@Environment(EnvType.CLIENT)
	@Override
	public String getTranslationKey(ItemStack stack) {
		return stack.getDamage() == 1 ? "item.charcoal" : "item.coal";
	}
}
