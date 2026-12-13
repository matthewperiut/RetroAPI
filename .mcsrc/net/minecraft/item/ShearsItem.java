package net.minecraft.item;

import net.minecraft.block.Block;
import net.minecraft.entity.LivingEntity;

public class ShearsItem extends Item {
	public ShearsItem(int i) {
		super(i);
		this.setMaxCount(1);
		this.setMaxDamage(238);
	}

	@Override
	public boolean postMine(ItemStack stack, int blockId, int x, int y, int z, LivingEntity miner) {
		if (blockId == Block.LEAVES.id || blockId == Block.COBWEB.id) {
			stack.damage(1, miner);
		}

		return super.postMine(stack, blockId, x, y, z, miner);
	}

	@Override
	public boolean isSuitableFor(Block block) {
		return block.id == Block.COBWEB.id;
	}

	@Override
	public float getMiningSpeedMultiplier(ItemStack stack, Block block) {
		if (block.id == Block.COBWEB.id || block.id == Block.LEAVES.id) {
			return 15.0F;
		} else {
			return block.id == Block.WOOL.id ? 5.0F : super.getMiningSpeedMultiplier(stack, block);
		}
	}
}
