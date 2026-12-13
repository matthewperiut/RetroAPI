package net.minecraft.block;

import java.util.Random;
import net.minecraft.block.material.Material;
import net.minecraft.item.Item;

public class OreBlock extends Block {
	public OreBlock(int id, int textureId) {
		super(id, textureId, Material.STONE);
	}

	@Override
	public int getDroppedItemId(int blockMeta, Random random) {
		if (this.id == Block.COAL_ORE.id) {
			return Item.COAL.id;
		} else if (this.id == Block.DIAMOND_ORE.id) {
			return Item.DIAMOND.id;
		} else {
			return this.id == Block.LAPIS_ORE.id ? Item.DYE.id : this.id;
		}
	}

	@Override
	public int getDroppedItemCount(Random random) {
		return this.id == Block.LAPIS_ORE.id ? 4 + random.nextInt(5) : 1;
	}

	@Override
	protected int getDroppedItemMeta(int blockMeta) {
		return this.id == Block.LAPIS_ORE.id ? 4 : 0;
	}
}
