package net.minecraft.stat;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

public class ItemOrBlockStat extends Stat {
	private final int itemOrBlockId;

	public ItemOrBlockStat(int statId, String translationKey, int itemIdOrBlockId) {
		super(statId, translationKey);
		this.itemOrBlockId = itemIdOrBlockId;
	}

	@Environment(EnvType.CLIENT)
	public int getItemOrBlockId() {
		return this.itemOrBlockId;
	}
}
